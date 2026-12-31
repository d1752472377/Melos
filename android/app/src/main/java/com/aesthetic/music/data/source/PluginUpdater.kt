package com.aesthetic.music.data.source

import android.util.Log
import com.aesthetic.music.data.userapi.ScriptMetadata
import com.aesthetic.music.data.userapi.UserApiEngine
import com.aesthetic.music.data.userapi.UserApiStore
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * 插件更新检测与两步下载解析引擎。
 *
 * 支持三类更新机制：
 * 1. 星海音乐源特化更新：直连 `versionh2.php?ver=当前版本`（自带旧域名 `yy.zddyr.top` 自动迁移至 `yy.kxwa.top`），
 *    再两步解析 `vers.php` 下载页中的「LX 星海插件」正式版 `.js` 直链并自动下载安装；
 * 2. 通用 LX 协议 `EVENT_NAMES.updateAlert`：读取运行中捕获的更新告警，或通过隔离临时沙箱触发脚本自检，
 *    自动获取任意 LX 音源脚本的更新说明与更新地址；
 * 3. 远程脚本直链 / 下载页两步解析：对直链直接比对版本与内容；若返回 HTML 下载页，自动提取页面中的 LX `.js` 直链。
 */
class PluginUpdater(
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {

    sealed class CheckResult {
        data class UpdateAvailable(val notice: PluginUpdateNotice) : CheckResult()
        data class UpToDate(val plugin: SourcePlugin, val message: String) : CheckResult()
        data class NoUpdateSource(val plugin: SourcePlugin, val message: String) : CheckResult()
        data class Error(val plugin: SourcePlugin, val message: String) : CheckResult()
    }

    sealed class DownloadResult {
        data class ScriptReady(
            val content: String,
            val resolvedJsUrl: String,
            val pageUrl: String = "",
        ) : DownloadResult()

        data class OpenInBrowser(
            val pageUrl: String,
            val reason: String,
        ) : DownloadResult()

        data class Failed(val message: String) : DownloadResult()
    }

    suspend fun checkForUpdate(
        plugin: SourcePlugin,
        scriptContent: String?,
        cachedAlert: UserApiEngine.ScriptUpdateAlert? = null,
    ): CheckResult {
        val cleanVer = normalizeVersion(plugin.version)

        // 1. 星海音乐源特化通道：支持旧域名封禁兜底 + 精确版本/更新说明 + 下载页两步直链解析
        if (isXingHaiPlugin(plugin.name, scriptContent)) {
            return checkXingHaiUpdate(plugin, scriptContent)
        }

        // 2. 运行期已经捕获到的 LX updateAlert（排除纯网络异常提示）
        if (cachedAlert != null && !isNetworkFailureAlert(cachedAlert.log)) {
            val notice = noticeFromLxAlert(plugin, cachedAlert)
            if (!notice.hasVersionDiff || compareVersions(notice.latestVersion, plugin.version) > 0) {
                return CheckResult.UpdateAvailable(notice)
            }
        }

        // 3. 插件有直链 sourceUrl 或 homepage 为 .js
        val directUrl = resolveDirectJsUrl(plugin)
        if (directUrl != null) {
            val remoteCheck = checkRemoteUrl(plugin, directUrl, scriptContent)
            if (remoteCheck is CheckResult.UpdateAvailable) return remoteCheck

            // 若 sourceUrl 是带版本号的固定文件名（如 foo-v1.0.js），再补一次脚本自检避免漏掉新版
            if (!scriptContent.isNullOrBlank() && scriptHasBuiltInUpdateCheck(scriptContent)) {
                val probed = probeViaSandbox(plugin, scriptContent)
                if (probed != null && !isNetworkFailureAlert(probed.log)) {
                    return CheckResult.UpdateAvailable(noticeFromLxAlert(plugin, probed))
                }
            }
            return remoteCheck
        }

        // 4. 本地导入的通用 LX 插件：通过独立临时沙箱触发脚本自身 checkUpdate / updateAlert
        if (!scriptContent.isNullOrBlank() && scriptHasBuiltInUpdateCheck(scriptContent)) {
            val probed = probeViaSandbox(plugin, scriptContent)
            if (probed != null) {
                if (isNetworkFailureAlert(probed.log)) {
                    return CheckResult.Error(plugin, probed.log)
                }
                return CheckResult.UpdateAvailable(noticeFromLxAlert(plugin, probed))
            }
            return CheckResult.UpToDate(plugin, "「${plugin.name}」已是最新版本 (v$cleanVer)")
        }

        // 5. 若之前记录的是更新下载页链接（非 .js），尝试两步解析并比对
        val pageUrl = plugin.sourceUrl.trim().takeIf { isHttpUrl(it) }
        if (pageUrl != null) {
            return checkRemoteUrl(plugin, pageUrl, scriptContent)
        }

        return CheckResult.NoUpdateSource(
            plugin = plugin,
            message = "「${plugin.name}」未内置更新接口，可使用「通过链接更新」",
        )
    }

    /**
     * 两步下载并解析插件脚本：
     * - 若目标是 `.js` 源码，直接校验返回；
     * - 若目标是 HTML 下载页（例如星海 `vers.php`），自动提取其中的 LX `.js` 直链后二次下载并校验；
     * - 若 HTML 页中找不到可直接下载的脚本（如网盘页），返回 [DownloadResult.OpenInBrowser] 交给浏览器。
     */
    suspend fun resolveAndDownloadScript(
        url: String,
        pluginName: String = "",
        expectedVersion: String = "",
        onStage: (String) -> Unit = {},
    ): DownloadResult {
        val target = url.trim()
        if (!isHttpUrl(target)) {
            return DownloadResult.Failed("链接需要以 http:// 或 https:// 开头")
        }

        onStage("正在获取更新地址…")
        val firstBody = try {
            fetchText(target)
        } catch (e: Exception) {
            return DownloadResult.Failed("连接失败：${e.message ?: "网络异常"}")
        }

        if (!isHtmlDocument(firstBody)) {
            val problem = validateScriptContent(firstBody)
            return if (problem != null) {
                DownloadResult.Failed(problem)
            } else {
                DownloadResult.ScriptReady(content = firstBody, resolvedJsUrl = target)
            }
        }

        // 第二步：从下载页 HTML 提取真实 LX .js 直链
        onStage("正在从下载页提取插件直链…")
        val extractedJsUrl = extractJsUrlFromHtml(
            html = firstBody,
            pageUrl = target,
            pluginName = pluginName,
            expectedVersion = expectedVersion,
        ) ?: return DownloadResult.OpenInBrowser(
            pageUrl = target,
            reason = "该更新页无法自动提取脚本直链，请前往浏览器下载",
        )

        onStage("正在下载新版插件…")
        val scriptBody = try {
            fetchText(extractedJsUrl)
        } catch (e: Exception) {
            return DownloadResult.Failed("下载插件脚本失败：${e.message ?: "网络异常"}")
        }

        if (isHtmlDocument(scriptBody)) {
            return DownloadResult.OpenInBrowser(
                pageUrl = target,
                reason = "下载链接返回了网页，请前往浏览器手动获取",
            )
        }
        val problem = validateScriptContent(scriptBody)
        if (problem != null) {
            return DownloadResult.Failed(problem)
        }
        return DownloadResult.ScriptReady(
            content = scriptBody,
            resolvedJsUrl = extractedJsUrl,
            pageUrl = target,
        )
    }

    private suspend fun checkXingHaiUpdate(
        plugin: SourcePlugin,
        scriptContent: String?,
    ): CheckResult {
        val currentVersion = extractScriptVersion(scriptContent, plugin.version)
        val verParam = ensureVPrefix(currentVersion)
        val domains = extractXingHaiDomains(scriptContent)
        var lastError: String? = null

        for (domain in domains) {
            try {
                val response = fetchXingHaiVersionInfo(domain, verParam)
                val parsed = parseXingHaiVersionResponse(response)
                if (parsed.updateUrl.isNotBlank() &&
                    (parsed.version.isBlank() || compareVersions(parsed.version, currentVersion) > 0)
                ) {
                    val changelog = parsed.changelog
                        .ifBlank { parsed.message }
                        .ifBlank {
                            if (parsed.version.isNotBlank()) "发现新版本 ${ensureVPrefix(parsed.version)}"
                            else "发现新版本，建议更新以获取最新修复"
                        }
                    return CheckResult.UpdateAvailable(
                        PluginUpdateNotice(
                            pluginId = plugin.id,
                            pluginName = plugin.name,
                            currentVersion = verParam,
                            latestVersion = parsed.version.ifBlank { "" },
                            changelog = changelog,
                            updatePageUrl = parsed.updateUrl,
                            source = "xinghai",
                        )
                    )
                }
                return CheckResult.UpToDate(
                    plugin = plugin,
                    message = "「${plugin.name}」已是最新版本 ($verParam)",
                )
            } catch (e: Exception) {
                lastError = e.message ?: "网络异常"
                safeLogWarn("星海版本接口 [$domain] 请求失败: $lastError")
            }
        }

        return CheckResult.Error(
            plugin = plugin,
            message = "星海更新检测失败：${lastError ?: "无法连接更新服务器"}",
        )
    }

    private suspend fun fetchXingHaiVersionInfo(domain: String, verParam: String): String =
        withContext(Dispatchers.IO) {
            val deviceId = "lx-online-${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val clientHeader = "XingHaiMusicSource/$verParam (Android)"
            val token = runCatching {
                val tokenReq = Request.Builder()
                    .url("https://$domain/lx/api/token.php?device_id=${URLEncoder.encode(deviceId, "UTF-8")}")
                    .header("User-Agent", LX_UA)
                    .header("X-Client", clientHeader)
                    .build()
                httpClient.newCall(tokenReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    val raw = resp.body?.string().orEmpty()
                    val obj = JsonParser.parseString(raw).takeIf { it.isJsonObject }?.asJsonObject
                    obj?.getAsJsonObject("data")?.get("token")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                }
            }.getOrDefault("")

            val verUrl = "https://$domain/lx/versionh2.php?ver=${URLEncoder.encode(verParam, "UTF-8")}"
            val reqBuilder = Request.Builder()
                .url(verUrl)
                .header("User-Agent", LX_UA)
                .header("X-Client", clientHeader)
                .header("Cache-Control", "no-cache")
            if (token.isNotBlank()) {
                reqBuilder.header("X-Token", token)
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) throw Exception("HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
        }

    private suspend fun checkRemoteUrl(
        plugin: SourcePlugin,
        url: String,
        localContent: String?,
    ): CheckResult {
        val download = resolveAndDownloadScript(
            url = url,
            pluginName = plugin.name,
            expectedVersion = "",
        )
        return when (download) {
            is DownloadResult.Failed -> CheckResult.Error(plugin, download.message)
            is DownloadResult.OpenInBrowser -> CheckResult.NoUpdateSource(plugin, download.reason)
            is DownloadResult.ScriptReady -> {
                val meta = UserApiStore.parseScriptHeader(download.content)
                val sameContent = localContent != null && localContent.trim() == download.content.trim()
                val cmp = compareVersions(meta.version, plugin.version)
                if (sameContent || (cmp <= 0 && meta.version == plugin.version)) {
                    CheckResult.UpToDate(
                        plugin = plugin,
                        message = "「${plugin.name}」已是最新版本 (v${normalizeVersion(plugin.version)})",
                    )
                } else {
                    val changelog = meta.updateNote.ifBlank {
                        if (cmp > 0) "检测到新版本 ${ensureVPrefix(meta.version)}，点击立即更新。"
                        else "检测到远程脚本内容已更新，点击立即更新。"
                    }
                    CheckResult.UpdateAvailable(
                        PluginUpdateNotice(
                            pluginId = plugin.id,
                            pluginName = plugin.name,
                            currentVersion = ensureVPrefix(plugin.version),
                            latestVersion = ensureVPrefix(meta.version),
                            changelog = changelog,
                            directJsUrl = download.resolvedJsUrl,
                            updatePageUrl = download.pageUrl.ifBlank { download.resolvedJsUrl },
                            source = "remote_js",
                        )
                    )
                }
            }
        }
    }

    private suspend fun probeViaSandbox(
        plugin: SourcePlugin,
        scriptContent: String,
    ): UserApiEngine.ScriptUpdateAlert? {
        val meta = ScriptMetadata(
            id = plugin.id,
            name = plugin.name,
            version = plugin.version,
            description = plugin.description,
            author = plugin.author,
            homepage = plugin.homepage,
        )
        return UserApiEngine.probeUpdateAlert(
            scriptContent = scriptContent,
            meta = meta,
            pluginId = plugin.id,
        )
    }

    private suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Cache-Control", "no-cache")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw Exception("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }

    private fun safeLogWarn(msg: String) {
        runCatching { Log.w(TAG, msg) }
    }

    data class XingHaiVersionInfo(
        val version: String,
        val changelog: String,
        val message: String,
        val updateUrl: String,
    )

    companion object {
        private const val TAG = "PluginUpdater"
        private const val LX_UA = "lx-music"
        private const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0 Mobile Safari/537.36"
        private const val MAX_SCRIPT_CHARS = 2 * 1024 * 1024

        const val XINGHAI_ACTIVE_DOMAIN = "yy.kxwa.top"
        private val XINGHAI_RETIRED_DOMAINS = setOf("yy.zddyr.top", "zddyr.top")

        private val SCRIPT_VERSION_REGEX =
            Regex("""(?:const|let|var)\s+SCRIPT_VERSION\s*=\s*['"]([^'"]+)['"]""")
        private val PRIMARY_DOMAIN_REGEX =
            Regex("""primary\s*:\s*['"]([a-zA-Z0-9.-]+)['"]""")
        private val VERSION_TOKEN_REGEX =
            Regex("""(?i)\bv?(\d+(?:\.\d+){1,3})\b""")
        private val ANCHOR_JS_REGEX =
            Regex("""<a\b([^>]*?)href\s*=\s*["']([^"']+\.js(?:\?[^"']*)?)["']([^>]*)>""", RegexOption.IGNORE_CASE)
        private val COPY_ADDR_JS_REGEX =
            Regex("""copyAddress\(\s*['"]([^'"]+\.js(?:\?[^'"]*)?)['"]\s*\)""", RegexOption.IGNORE_CASE)
        private val RAW_JS_URL_REGEX =
            Regex("""https?://[^\s"'<>]+\.js(?:\?[^\s"'<>]*)?""", RegexOption.IGNORE_CASE)
        private val DETAILS_BLOCK_REGEX =
            Regex("""<details\b[\s\S]*?</details>""", RegexOption.IGNORE_CASE)
        private val EXCLUDED_JS_PATTERNS = listOf(
            "/musicfree/",
            "musicfree",
            "jquery",
            "bootstrap",
            "polyfill",
            "analytics",
            "gtag",
            "hm.js",
            "cloudflare",
            "chunk-",
            "vendor.",
        )

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        fun isHttpUrl(url: String): Boolean =
            url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

        fun isDirectJsUrl(url: String): Boolean =
            isHttpUrl(url) && url.substringBefore('?').substringBefore('#').endsWith(".js", ignoreCase = true)

        fun resolveDirectJsUrl(plugin: SourcePlugin): String? {
            val src = plugin.sourceUrl.trim()
            if (isDirectJsUrl(src)) return src
            val home = plugin.homepage.trim()
            if (isDirectJsUrl(home)) return home
            return null
        }

        fun isXingHaiPlugin(pluginName: String, scriptContent: String?): Boolean {
            if (pluginName.contains("星海")) return true
            if (scriptContent.isNullOrBlank()) return false
            return scriptContent.contains("XingHaiMusicSource") ||
                scriptContent.contains("/lx/versionh2.php") ||
                (scriptContent.contains("SCRIPT_VERSION") &&
                    (scriptContent.contains("kxwa.top") || scriptContent.contains("zddyr.top")))
        }

        fun extractScriptVersion(scriptContent: String?, fallbackVersion: String): String {
            if (!scriptContent.isNullOrBlank()) {
                val match = SCRIPT_VERSION_REGEX.find(scriptContent)
                val found = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (found.isNotBlank()) return found
            }
            return fallbackVersion.trim().ifBlank { "1.0.0" }
        }

        /**
         * 提取星海接口域名列表：
         * - 若脚本内仍是已封禁旧域名（`yy.zddyr.top`），优先切到 `yy.kxwa.top` 避免白等超时；
         * - 若脚本未来迁移到新域名，优先请求脚本里声明的新域名，并以 `yy.kxwa.top` 兜底。
         */
        fun extractXingHaiDomains(scriptContent: String?): List<String> {
            val declared = scriptContent?.let { PRIMARY_DOMAIN_REGEX.find(it)?.groupValues?.getOrNull(1)?.trim() }
                ?.lowercase()
                .orEmpty()
            return buildList {
                if (declared.isNotBlank() && declared !in XINGHAI_RETIRED_DOMAINS) {
                    add(declared)
                }
                if (XINGHAI_ACTIVE_DOMAIN !in this) {
                    add(XINGHAI_ACTIVE_DOMAIN)
                }
            }
        }

        fun parseXingHaiVersionResponse(rawJson: String): XingHaiVersionInfo {
            val root = JsonParser.parseString(rawJson).asJsonObject
            fun str(key: String): String {
                val el = if (root.has(key)) root.get(key) else null
                if (el == null || el.isJsonNull || !el.isJsonPrimitive) return ""
                return runCatching { el.asString }.getOrDefault("").trim()
            }
            return XingHaiVersionInfo(
                version = str("version"),
                changelog = str("changelog"),
                message = str("message"),
                updateUrl = str("update_url"),
            )
        }

        fun isHtmlDocument(body: String): Boolean {
            val head = body.trimStart().take(512).lowercase()
            return head.startsWith("<!doctype html") ||
                head.startsWith("<html") ||
                head.contains("<html") && head.contains("<body") ||
                head.contains("<head>") && head.contains("</head>")
        }

        fun validateScriptContent(content: String): String? {
            val text = content.trim()
            if (text.isEmpty()) return "内容为空，没有可导入的脚本"
            if (text.length > MAX_SCRIPT_CHARS) return "脚本过大（超过 2MB），请确认文件是否正确"
            if (isHtmlDocument(text)) {
                return "下载到的是网页而不是脚本文件"
            }
            return null
        }

        fun scriptHasBuiltInUpdateCheck(content: String): Boolean =
            content.contains("updateAlert") || content.contains("checkUpdate")

        fun isNetworkFailureAlert(log: String): Boolean {
            val text = log.trim()
            return text.contains("无法连接到服务器") || text.contains("检查更新失败")
        }

        fun noticeFromLxAlert(
            plugin: SourcePlugin,
            alert: UserApiEngine.ScriptUpdateAlert,
        ): PluginUpdateNotice {
            val url = alert.updateUrl.trim()
            val inferredVersion = extractVersionFromText(alert.log)
            return PluginUpdateNotice(
                pluginId = plugin.id,
                pluginName = plugin.name,
                currentVersion = ensureVPrefix(plugin.version),
                latestVersion = inferredVersion,
                changelog = alert.log.ifBlank { "发现新版本，建议更新。" },
                directJsUrl = if (isDirectJsUrl(url)) url else "",
                updatePageUrl = url,
                source = "lx_alert",
                detectedAt = alert.receivedAt,
            )
        }

        /**
         * 从下载页 HTML 中提取 LX 插件 `.js` 直链。
         * 对星海 `vers.php` 做区块级精准提取（只取「LX 星海插件」正式版，排除 App APK 与 MusicFree 插件），
         * 对其他常见插件发布页采用通用启发式提取。
         */
        fun extractJsUrlFromHtml(
            html: String,
            pageUrl: String,
            pluginName: String = "",
            expectedVersion: String = "",
        ): String? {
            val looksLikeXingHai = pluginName.contains("星海") ||
                html.contains("LX 星海插件") ||
                html.contains("Xinghai JS", ignoreCase = true) ||
                html.contains("xinghai-music-source", ignoreCase = true)

            if (looksLikeXingHai) {
                extractXingHaiJsUrl(html, pageUrl, expectedVersion)?.let { return it }
            }
            return extractGenericJsUrl(html, pageUrl, pluginName, expectedVersion)
        }

        fun extractXingHaiJsUrl(
            html: String,
            pageUrl: String,
            expectedVersion: String = "",
        ): String? {
            val lxSection = sliceXingHaiLxSection(html)
            val cleanedSection = DETAILS_BLOCK_REGEX.replace(lxSection, "")

            val candidates = collectJsCandidates(cleanedSection, pageUrl)
                .filter { cand -> !cand.url.contains("/musicfree/", ignoreCase = true) }

            if (candidates.isNotEmpty()) {
                val cleanExpected = normalizeVersion(expectedVersion)
                if (cleanExpected.isNotBlank()) {
                    candidates.firstOrNull { it.url.contains(cleanExpected, ignoreCase = true) }
                        ?.let { return it.url }
                }
                return candidates.sortedByDescending { it.score }.first().url
            }

            // 兜底：若页面改版不含 h2 区块，直接匹配 /lx/ 下星海脚本直链
            val cleanedAll = DETAILS_BLOCK_REGEX.replace(html, "")
            return collectJsCandidates(cleanedAll, pageUrl)
                .filter { cand ->
                    val lower = cand.url.lowercase()
                    !lower.contains("/musicfree/") &&
                        (lower.contains("/lx/") || lower.contains("xinghai-music-source"))
                }
                .maxByOrNull { cand ->
                    var s = cand.score
                    val cleanExpected = normalizeVersion(expectedVersion)
                    if (cleanExpected.isNotBlank() && cand.url.contains(cleanExpected, ignoreCase = true)) s += 20
                    s
                }?.url
        }

        private fun sliceXingHaiLxSection(html: String): String {
            val headingRegex = Regex("""<h2\b[^>]*>[\s\S]*?</h2>""", RegexOption.IGNORE_CASE)
            val headings = headingRegex.findAll(html).toList()
            val lxIdx = headings.indexOfFirst { m ->
                val text = m.value
                text.contains("LX", ignoreCase = true) && !text.contains("MusicFree", ignoreCase = true)
            }
            if (lxIdx < 0) return html
            val start = headings[lxIdx].range.first
            val end = headings.getOrNull(lxIdx + 1)?.range?.first ?: html.length
            return html.substring(start, end)
        }

        private data class JsCandidate(val url: String, val score: Int)

        private fun extractGenericJsUrl(
            html: String,
            pageUrl: String,
            pluginName: String,
            expectedVersion: String,
        ): String? {
            val cleaned = DETAILS_BLOCK_REGEX.replace(html, "")
            val cleanExpected = normalizeVersion(expectedVersion)
            val nameHint = pluginName.trim().lowercase()
            return collectJsCandidates(cleaned, pageUrl)
                .map { cand ->
                    val lower = cand.url.lowercase()
                    var score = cand.score
                    if (cleanExpected.isNotBlank() && lower.contains(cleanExpected.lowercase())) score += 12
                    if (lower.contains("/lx/") || lower.contains("lx-") || lower.contains("source")) score += 6
                    if (lower.contains("music")) score += 3
                    if (nameHint.isNotBlank() && lower.contains(nameHint)) score += 6
                    if (lower.endsWith(".min.js")) score -= 12
                    cand.copy(score = score)
                }
                .filter { it.score > 0 }
                .maxByOrNull { it.score }
                ?.url
        }

        private fun collectJsCandidates(html: String, pageUrl: String): List<JsCandidate> {
            val base = pageUrl.toHttpUrlOrNull()
            val bestByUrl = linkedMapOf<String, Int>()

            fun record(raw: String, score: Int) {
                val resolved = resolveUrl(raw.trim(), base) ?: return
                val lower = resolved.lowercase()
                if (EXCLUDED_JS_PATTERNS.any { lower.contains(it) }) return
                val prev = bestByUrl[resolved]
                if (prev == null || score > prev) {
                    bestByUrl[resolved] = score
                }
            }

            for (m in ANCHOR_JS_REGEX.findAll(html)) {
                val before = m.groupValues[1]
                val href = m.groupValues[2]
                val after = m.groupValues[3]
                val hasDownload = before.contains("download", ignoreCase = true) ||
                    after.contains("download", ignoreCase = true)
                record(href, if (hasDownload) 20 else 10)
            }

            for (m in COPY_ADDR_JS_REGEX.findAll(html)) {
                record(m.groupValues[1], 14)
            }

            if (bestByUrl.isEmpty()) {
                for (m in RAW_JS_URL_REGEX.findAll(html)) {
                    record(m.value, 5)
                }
            }

            return bestByUrl.entries.map { JsCandidate(it.key, it.value) }
        }

        private fun resolveUrl(raw: String, base: okhttp3.HttpUrl?): String? {
            if (raw.isBlank()) return null
            if (isHttpUrl(raw)) return raw
            return base?.resolve(raw)?.toString()
        }

        fun normalizeVersion(version: String): String =
            version.trim().removePrefix("v").removePrefix("V")

        fun ensureVPrefix(version: String): String {
            val clean = normalizeVersion(version)
            return if (clean.isBlank()) "" else "v$clean"
        }

        fun extractVersionFromText(text: String): String {
            val match = VERSION_TOKEN_REGEX.find(text) ?: return ""
            return "v${match.groupValues[1]}"
        }

        fun compareVersions(v1: String, v2: String): Int {
            val p1 = normalizeVersion(v1).split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            val p2 = normalizeVersion(v2).split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            val max = maxOf(p1.size, p2.size)
            for (i in 0 until max) {
                val a = p1.getOrElse(i) { 0 }
                val b = p2.getOrElse(i) { 0 }
                if (a != b) return a.compareTo(b)
            }
            return 0
        }
    }
}
