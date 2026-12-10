package com.aesthetic.music.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.FileProvider
import com.aesthetic.music.BuildConfig
import com.aesthetic.music.data.api.ApiClient
import com.aesthetic.music.data.settings.SyncServerStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import com.aesthetic.music.service.LogReporter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val fallbackApkUrl: String = "",
    /** GitHub Release 直链（可能带国内加速前缀），镜像失败时的第二个候选 */
    val githubApkUrl: String = "",
    val apkSize: Long,
    /** 旧字段，保留用于兼容历史 update.json；有 [sha256] 时不再使用 */
    val md5: String,
    val sha256: String,
    val forceUpdate: Boolean,
    val updateLog: String,
    val publishTime: String,
)

object UpdateService {

    private const val TAG = "UpdateService"

    /** 版本检查只认自建后端；后端返回即结束，不再等待海外 update.json 兜底。 */
    private const val CHECK_TIMEOUT_MS = 8_000L

    sealed class CheckResult {
        data class Available(val info: UpdateInfo) : CheckResult()
        object UpToDate : CheckResult()
        data class Failed(val reason: String? = null) : CheckResult()
    }

    suspend fun checkUpdate(): CheckResult = withContext(Dispatchers.IO) {
        val resp = try {
            withTimeout(CHECK_TIMEOUT_MS) { ApiClient.api.latestVersion() }
        } catch (e: TimeoutCancellationException) {
            LogReporter.w("Update", "检查更新超时")
            return@withContext CheckResult.Failed("检查更新超时")
        } catch (e: Exception) {
            LogReporter.w("Update", "检查更新失败", e)
            return@withContext CheckResult.Failed(e.message)
        }

        val data = resp.data
        if (resp.code != 200) {
            return@withContext CheckResult.Failed("HTTP ${resp.code}")
        }
        if (data == null) {
            return@withContext CheckResult.UpToDate
        }

        if (data.versionCode <= BuildConfig.VERSION_CODE) {
            return@withContext CheckResult.UpToDate
        }

        val serverBase = SyncServerStore.getServerUrl().trimEnd('/')
        val fullApkUrl = if (data.apkUrl.startsWith("http://") || data.apkUrl.startsWith("https://")) {
            data.apkUrl
        } else {
            "$serverBase/${data.apkUrl.trimStart('/')}"
        }
        val publishTime = data.createdAt
        val info = UpdateInfo(
            versionName = data.versionName,
            versionCode = data.versionCode.toInt(),
            apkUrl = fullApkUrl,
            fallbackApkUrl = data.apkUrlFallback,
            githubApkUrl = data.apkUrlGithub,
            apkSize = data.fileSize,
            md5 = "",
            sha256 = data.hashSha256,
            forceUpdate = data.forceUpdate,
            updateLog = data.changelog,
            publishTime = publishTime,
        )
        CheckResult.Available(info)
    }

    private val downloadMutex = Mutex()

    fun getApkFile(context: Context, info: UpdateInfo): File {
        val dir = File(context.getExternalFilesDir(null), "updates").apply { mkdirs() }
        val safeVersion = info.versionName.replace(Regex("[^A-Za-z0-9_.-]"), "_").ifBlank { "latest" }
        return File(dir, "aesthetic_music_${safeVersion}.apk")
    }

    fun isApkReady(context: Context, info: UpdateInfo): Boolean {
        val file = getApkFile(context, info)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return false

        if (info.apkSize > 0L && file.length() != info.apkSize) return false

        selectDigestSpec(sha256 = info.sha256, md5 = info.md5)?.let { spec ->
            val actual = computeFileDigest(file, spec.algorithm)
            if (!actual.equals(spec.expected, ignoreCase = true)) return false
        }

        if (!verifyApkSignature(context, file.absolutePath)) {
            LogReporter.w("Update", "安装包签名校验失败 path=${file.name}")
            return false
        }

        return true
    }

    private const val DOWNLOAD_MAX_ATTEMPTS = 8

    private const val DOWNLOAD_MAX_STALLS = 2

    private const val SEGMENT_THREADS = 4

    private const val SEGMENT_MIN_BYTES = 2L * 1024 * 1024

    private const val SEGMENT_CHUNK_RETRIES = 3

    private const val STREAM_BUFFER_SIZE = 256 * 1024

    private const val PROGRESS_EMIT_INTERVAL_MS = 120L

    private const val MIRROR_PROBE_TIMEOUT_MS = 3_500L

    private fun resolveDownloadUrl(apkUrl: String): String =
        if (apkUrl.startsWith("http://") || apkUrl.startsWith("https://")) {
            apkUrl
        } else {
            val serverBase = SyncServerStore.getServerUrl().trimEnd('/')
            "$serverBase/${apkUrl.trimStart('/')}"
        }

    suspend fun downloadApk(
        context: Context,
        info: UpdateInfo,
        onProgress: (Long, Long) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val file = getApkFile(context, info)
            val dir = file.parentFile ?: File(context.getExternalFilesDir(null), "updates").apply { mkdirs() }

            if (isApkReady(context, info)) {
                LogReporter.i(TAG, "安装包已下载且校验通过，跳过下载：${file.name}")
                if (info.apkSize > 0) onProgress(info.apkSize, info.apkSize)
                return@withLock file.absolutePath
            }

            val tmpFile = File(dir, "${file.name}.tmp")

            dir.listFiles()?.forEach {
                if (it.isFile && it != file && it != tmpFile &&
                    it.name.startsWith("aesthetic_music_") && !it.name.endsWith(".tmp")
                ) {
                    it.delete()
                }
            }
            if (file.exists()) file.delete()

            val rawUrls = buildList {
                // 顺序：镜像 → GitHub（可用加速前缀）→ 自有后端兜底
                add(resolveDownloadUrl(info.apkUrl))
                if (info.githubApkUrl.isNotBlank()) {
                    val gh = resolveDownloadUrl(info.githubApkUrl)
                    if (gh !in this) add(gh)
                }
                val fb = resolveDownloadUrl(info.fallbackApkUrl)
                if (info.fallbackApkUrl.isNotBlank() && fb !in this) add(fb)
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
                .dispatcher(Dispatcher().apply { maxRequestsPerHost = 8 })
                .build()

            val downloadUrls = pickFastestUrls(client, rawUrls)

            val startedAt = System.currentTimeMillis()
            val initialBytes = if (tmpFile.exists()) tmpFile.length() else 0L
            var lastUrl = downloadUrls.firstOrNull().orEmpty()
            var lastError: Exception? = null
            // 进度只在 0/25/50/75/100 这几个节点上报，避免每 64KB 一条把日志队列打满
            var lastBucket = -1
            val lastUiEmitAt = AtomicLong(0L)
            val progressBridge: (Long, Long) -> Unit = { done, total ->
                val now = SystemClock.elapsedRealtime()
                val isTerminal = total > 0 && done >= total
                val prev = lastUiEmitAt.get()
                if (isTerminal || now - prev >= PROGRESS_EMIT_INTERVAL_MS) {
                    if (isTerminal || lastUiEmitAt.compareAndSet(prev, now)) {
                        onProgress(done, total)
                    }
                }
                if (total > 0) {
                    val pct = ((done * 100) / total).toInt().coerceIn(0, 100)
                    val bucket = pct / 25 * 25
                    if (bucket != lastBucket) {
                        lastBucket = bucket
                        // 速度按本次会话实际传输的字节算，断点续传时不会被已存在的部分虚高
                        val elapsedSec = ((System.currentTimeMillis() - startedAt) / 1000).coerceAtLeast(1)
                        val speedKb = ((done - initialBytes).coerceAtLeast(0) / 1024) / elapsedSec
                        LogReporter.i(
                            TAG,
                            "安装包下载进度 $pct%（${done / 1024}KB / ${total / 1024}KB，" +
                                "${speedKb}KB/s，已用 ${elapsedSec}s）",
                        )
                        LogReporter.breadcrumb(TAG, "下载进度 $pct%")
                    }
                }
            }
            for (url in downloadUrls) {
                lastUrl = url
                try {
                    val scheme = if (url.startsWith("https://")) "HTTPS" else "HTTP"
                    val resumeNote = if (initialBytes > 0) "，续传自 ${initialBytes / 1024}KB" else ""
                    LogReporter.i(
                        TAG,
                        "开始下载安装包 v${info.versionName}（versionCode=${info.versionCode}，" +
                            "size=${info.apkSize}B，$scheme$resumeNote）",
                    )
                    LogReporter.breadcrumb(TAG, "开始下载 v${info.versionName}")
                    downloadWithResume(client, url, tmpFile, info.apkSize, progressBridge)
                    lastError = null
                    break
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    LogReporter.w(
                        TAG,
                        "安装包下载失败，尝试下一个地址：${e.message}",
                        e,
                        mapOf("url" to url, "received" to tmpFile.length().toString()),
                    )
                    if (tmpFile.exists()) tmpFile.delete()
                }
            }
            if (lastError != null) throw lastError

            val received = tmpFile.length()
            if (info.apkSize > 0 && received != info.apkSize) {
                tmpFile.delete()
                LogReporter.w(TAG, "安装包大小校验失败：收到 $received，期望 ${info.apkSize}")
                throw Exception("安装包大小校验失败（$received / ${info.apkSize}），请重新检查更新")
            }
            selectDigestSpec(sha256 = info.sha256, md5 = info.md5)?.let { spec ->
                val actual = computeFileDigest(tmpFile, spec.algorithm)
                if (!actual.equals(spec.expected, ignoreCase = true)) {
                    tmpFile.delete()
                    LogReporter.w(
                        TAG,
                        "安装包摘要校验失败（${spec.algorithm}）",
                        null,
                        mapOf("expected" to spec.expected, "actual" to actual),
                    )
                    throw Exception("安装包校验失败（${spec.algorithm}），请重新检查更新")
                }
            }
            if (!verifyApkSignature(context, tmpFile.absolutePath)) {
                LogReporter.w("Update", "新下载安装包签名不一致，已拦截")
                tmpFile.delete()
                throw Exception("安装包签名与当前应用不一致，已拦截，请通过官方渠道更新")
            }

            val finalFile = if (tmpFile.renameTo(file)) {
                file
            } else {
                tmpFile.copyTo(file, overwrite = true)
                tmpFile.delete()
                file
            }
            // 成功日志放到最后：只有整条链路（大小、摘要、签名）都过了才算"下载完成"
            LogReporter.i(
                TAG,
                "安装包下载完成 v${info.versionName}：${finalFile.length() / 1024}KB，" +
                    "耗时 ${(System.currentTimeMillis() - startedAt) / 1000}s，" +
                    "url=${lastUrl.substringAfter("://").substringBefore('/')}",
            )
            finalFile.absolutePath
        }
    }

    /** 多候选源时并发测速（Range 0-0 探活），优先从响应最快的源下载 */
    private suspend fun pickFastestUrls(client: OkHttpClient, urls: List<String>): List<String> {
        if (urls.size <= 1) return urls
        val probeClient = client.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()
        return coroutineScope {
            urls.mapIndexed { idx, url ->
                async(Dispatchers.IO) {
                    val t0 = SystemClock.elapsedRealtime()
                    val latency = withTimeoutOrNull(MIRROR_PROBE_TIMEOUT_MS) {
                        runCatching {
                            val req = Request.Builder()
                                .url(url)
                                .header("Range", "bytes=0-0")
                                .header("Accept-Encoding", "identity")
                                .build()
                            probeClient.newCall(req).execute().use { resp ->
                                if (resp.isSuccessful || resp.code == 206) {
                                    SystemClock.elapsedRealtime() - t0
                                } else {
                                    Long.MAX_VALUE - urls.size + idx
                                }
                            }
                        }.getOrDefault(Long.MAX_VALUE - urls.size + idx)
                    } ?: (Long.MAX_VALUE - urls.size + idx)
                    Triple(url, latency, idx)
                }
            }.awaitAll()
                .sortedWith(compareBy<Triple<String, Long, Int>> { it.second }.thenBy { it.third })
                .map { it.first }
        }
    }

    /** 探测服务端是否支持 Range 分片及文件总长；返回 totalSize（<=0 表示不支持分片） */
    private fun probeRangeSupport(client: OkHttpClient, url: String, expectedSize: Long): Long {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .header("Accept-Encoding", "identity")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code != 206) return -1L
                val cr = resp.header("Content-Range") ?: return if (expectedSize > 0) expectedSize else -1L
                val parsed = cr.substringAfter('/', "").toLongOrNull() ?: -1L
                when {
                    parsed > 0 && expectedSize > 0 && parsed != expectedSize -> -1L
                    parsed > 0 -> parsed
                    expectedSize > 0 -> expectedSize
                    else -> -1L
                }
            }
        } catch (_: Exception) {
            -1L
        }
    }

    /** 多线程分片下载：突破单连接限速，写完后交由外层做大小 / SHA-256 / 签名校验 */
    private suspend fun tryDownloadSegmented(
        client: OkHttpClient,
        url: String,
        tmpFile: File,
        expectedSize: Long,
        onProgress: (Long, Long) -> Unit,
    ): Boolean {
        val totalSize = probeRangeSupport(client, url, expectedSize)
        if (totalSize < SEGMENT_MIN_BYTES) return false

        if (tmpFile.exists()) tmpFile.delete()
        RandomAccessFile(tmpFile, "rw").use { it.setLength(totalSize) }

        val chunkSize = (totalSize + SEGMENT_THREADS - 1) / SEGMENT_THREADS
        val downloaded = AtomicLong(0L)
        onProgress(0L, totalSize)

        return try {
            coroutineScope {
                (0 until SEGMENT_THREADS).mapNotNull { index ->
                    val rangeStart = index * chunkSize
                    if (rangeStart >= totalSize) return@mapNotNull null
                    val rangeEnd = minOf(rangeStart + chunkSize - 1, totalSize - 1)
                    async(Dispatchers.IO) {
                        downloadChunk(client, url, tmpFile, rangeStart, rangeEnd, downloaded, totalSize, onProgress)
                    }
                }.awaitAll()
            }
            onProgress(totalSize, totalSize)
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            tmpFile.delete()
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "分片下载回退单线程: ${e.message}")
            tmpFile.delete()
            false
        }
    }

    private suspend fun downloadChunk(
        client: OkHttpClient,
        url: String,
        tmpFile: File,
        rangeStart: Long,
        rangeEnd: Long,
        totalDownloaded: AtomicLong,
        totalSize: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        var cursor = rangeStart
        var lastErr: Exception? = null
        repeat(SEGMENT_CHUNK_RETRIES) { attempt ->
            if (cursor > rangeEnd) return
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("Range", "bytes=$cursor-$rangeEnd")
                    .header("Accept-Encoding", "identity")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.code != 206) throw Exception("分片响应异常: HTTP ${resp.code}")
                    val body = resp.body ?: throw Exception("分片空响应")
                    RandomAccessFile(tmpFile, "rw").use { raf ->
                        raf.seek(cursor)
                        body.byteStream().use { input ->
                            val buf = ByteArray(STREAM_BUFFER_SIZE)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                raf.write(buf, 0, n)
                                cursor += n
                                val done = totalDownloaded.addAndGet(n.toLong())
                                onProgress(done.coerceAtMost(totalSize), totalSize)
                            }
                        }
                    }
                }
                if (cursor > rangeEnd) return
                lastErr = Exception("分片未完整结束($cursor/$rangeEnd)")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErr = e
            }
            if (attempt < SEGMENT_CHUNK_RETRIES - 1) delay(600L * (attempt + 1))
        }
        throw lastErr ?: Exception("分片下载失败")
    }

    private suspend fun downloadWithResume(
        client: OkHttpClient,
        url: String,
        tmpFile: File,
        expectedSize: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val existingLen = if (tmpFile.exists()) tmpFile.length() else 0L
        if (existingLen == 0L && tryDownloadSegmented(client, url, tmpFile, expectedSize, onProgress)) {
            return
        }

        var stalls = 0
        var attempt = 0
        var lastError: Exception? = null

        while (attempt < DOWNLOAD_MAX_ATTEMPTS) {
            attempt++
            var start = if (tmpFile.exists()) tmpFile.length() else 0L
            if (expectedSize > 0 && start == expectedSize) return
            if (expectedSize > 0 && start > expectedSize) {
                tmpFile.delete()
                start = 0L
            }

            var receivedThisAttempt = 0L
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept-Encoding", "identity")
                    .apply { if (start > 0) header("Range", "bytes=$start-") }
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) throw Exception("下载失败: HTTP ${resp.code}")
                    val body = resp.body ?: throw Exception("下载失败: 空响应")
                    val resuming = resp.code == 206 && start > 0
                    if (!resuming) start = 0L
                    val total = when {
                        expectedSize > 0 -> expectedSize
                        else -> start + body.contentLength()
                    }
                    BufferedOutputStream(java.io.FileOutputStream(tmpFile, resuming), STREAM_BUFFER_SIZE).use { output ->
                        body.byteStream().use { input ->
                            val buf = ByteArray(STREAM_BUFFER_SIZE)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                output.write(buf, 0, n)
                                receivedThisAttempt += n
                                if (total > 0) onProgress(start + receivedThisAttempt, total)
                            }
                        }
                    }
                }
                val now = tmpFile.length()
                if (expectedSize <= 0 || now == expectedSize) return
                lastError = Exception("下载不完整（$now / $expectedSize）")
                if (receivedThisAttempt < 1024) stalls++ else stalls = 0
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (receivedThisAttempt < 1024) stalls++ else stalls = 0
                Log.w(TAG, "下载中断（第 $attempt 次，已收到 $receivedThisAttempt 字节）: ${e.message}")
            }

            if (stalls >= DOWNLOAD_MAX_STALLS) break
            delay(minOf(attempt, 5) * 1_000L)
        }
        throw lastError ?: Exception("下载失败，请检查网络后重试")
    }
    // API 28 以下没有 signingInfo，只能用已弃用的 signatures 字段；新系统走上面的分支
    @Suppress("DEPRECATION")
    private fun verifyApkSignature(context: Context, filePath: String): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val archive = pm.getPackageArchiveInfo(filePath, PackageManager.GET_SIGNING_CERTIFICATES) ?: return false
                val current = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES) ?: return false
                val a = archive.signingInfo?.apkContentsSigners?.firstOrNull()
                val c = current.signingInfo?.apkContentsSigners?.firstOrNull()
                if (a != null && c != null) {
                    return a.toByteArray().contentEquals(c.toByteArray())
                }
                @Suppress("DEPRECATION")
                val archiveLegacy = pm.getPackageArchiveInfo(filePath, PackageManager.GET_SIGNATURES) ?: return false
                @Suppress("DEPRECATION")
                val currentLegacy = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES) ?: return false
                val aLegacy = archiveLegacy.signatures?.firstOrNull() ?: return false
                val cLegacy = currentLegacy.signatures?.firstOrNull() ?: return false
                aLegacy.toByteArray().contentEquals(cLegacy.toByteArray())
            } else {
                @Suppress("DEPRECATION")
                val archive = pm.getPackageArchiveInfo(filePath, PackageManager.GET_SIGNATURES) ?: return false
                @Suppress("DEPRECATION")
                val current = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES) ?: return false
                val a = archive.signatures?.firstOrNull() ?: return false
                val c = current.signatures?.firstOrNull() ?: return false
                a.toByteArray().contentEquals(c.toByteArray())
            }
        } catch (_: Exception) {
            false
        }
    }

    /** 是否有"允许安装未知应用"权限（Android 8+）。
     *  此前未检查：无权限时跳系统安装页会直接失败，而 UI 永远停在"正在打开安装程序…"无引导 */
    fun canInstallPackage(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        try {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun installApk(context: Context, filePath: String): Boolean {
        if (!canInstallPackage(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        val file = File(filePath)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        return true
    }
}
