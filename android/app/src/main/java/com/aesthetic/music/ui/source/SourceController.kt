package com.aesthetic.music.ui.source

import android.content.Context
import android.net.Uri
import android.util.Log
import com.aesthetic.music.data.source.DetectTarget
import com.aesthetic.music.data.source.PlatformQualityGroup
import com.aesthetic.music.data.source.PluginDetectState
import com.aesthetic.music.data.source.PluginUpdateNotice
import com.aesthetic.music.data.source.PluginUpdater
import com.aesthetic.music.data.source.ProbeStatus
import com.aesthetic.music.data.source.SourceDetector
import com.aesthetic.music.data.source.SourceManager
import com.aesthetic.music.data.source.SourcePlatform
import com.aesthetic.music.data.source.SourcePlugin
import com.aesthetic.music.data.source.SourceProbe
import com.aesthetic.music.data.source.SourceRegistryStore
import com.aesthetic.music.data.source.SourceStatsStore
import com.aesthetic.music.data.userapi.UserApiEngine
import com.aesthetic.music.data.userapi.UserApiStore
import com.aesthetic.music.service.LogReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class SourceController(
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {

    private val _plugins = MutableStateFlow(SourceRegistryStore.list())
    val plugins: StateFlow<List<SourcePlugin>> = _plugins.asStateFlow()

    private val _probes = MutableStateFlow(SourceStatsStore.all())
    val probes: StateFlow<Map<String, SourceProbe>> = _probes.asStateFlow()

    private val _targets = MutableStateFlow(emptyList<DetectTarget>())
    val targets: StateFlow<List<DetectTarget>> = _targets.asStateFlow()

    private val _activeId = MutableStateFlow(SourceRegistryStore.activeId())
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    private val _detecting = MutableStateFlow(false)
    val detecting: StateFlow<Boolean> = _detecting.asStateFlow()

    private val _checkingUpdates = MutableStateFlow(false)
    val checkingUpdates: StateFlow<Boolean> = _checkingUpdates.asStateFlow()

    private val _availableUpdates = MutableStateFlow<Map<String, PluginUpdateNotice>>(emptyMap())
    val availableUpdates: StateFlow<Map<String, PluginUpdateNotice>> = _availableUpdates.asStateFlow()

    private val _showUpdatesListDialog = MutableStateFlow(false)
    val showUpdatesListDialog: StateFlow<Boolean> = _showUpdatesListDialog.asStateFlow()

    private val _activeUpdateNotice = MutableStateFlow<PluginUpdateNotice?>(null)
    val activeUpdateNotice: StateFlow<PluginUpdateNotice?> = _activeUpdateNotice.asStateFlow()

    private val _updatingPluginId = MutableStateFlow<String?>(null)
    val updatingPluginId: StateFlow<String?> = _updatingPluginId.asStateFlow()

    private val _updateProgressStage = MutableStateFlow("")
    val updateProgressStage: StateFlow<String> = _updateProgressStage.asStateFlow()

    private val _detectProgress = MutableStateFlow(0 to 0)
    val detectProgress: StateFlow<Pair<Int, Int>> = _detectProgress.asStateFlow()

    private val _lastDetectAt = MutableStateFlow(0L)
    val lastDetectAt: StateFlow<Long> = _lastDetectAt.asStateFlow()

    @Volatile
    private var lastSilentUpdateCheckAt: Long = 0L

    val loadedPluginId: StateFlow<String?> = UserApiEngine.loadedPluginId
    val engineReady: StateFlow<Boolean> = UserApiEngine.isEngineReady
    val engineError: StateFlow<String?> = UserApiEngine.engineError
    val declaredSources: StateFlow<List<String>> = UserApiEngine.declaredSources
    val declaredQualities: StateFlow<Map<String, List<String>>> = UserApiEngine.declaredQualities

    private val _pluginDetect = MutableStateFlow<PluginDetectState?>(null)
    val pluginDetect: StateFlow<PluginDetectState?> = _pluginDetect.asStateFlow()
    private var pluginDetectJob: kotlinx.coroutines.Job? = null

    private val detector = SourceDetector()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val updater: PluginUpdater by lazy { PluginUpdater(httpClient) }

    init {
        refresh()
        observeRuntimeUpdateAlerts()
    }

    private fun observeRuntimeUpdateAlerts() {
        scope.launch {
            UserApiEngine.updateAlerts.collect { alerts ->
                if (alerts.isEmpty()) return@collect
                val installed = SourceRegistryStore.list().associateBy { it.id }
                _availableUpdates.update { current ->
                    val next = current.toMutableMap()
                    alerts.forEach { (pluginId, alert) ->
                        val plugin = installed[pluginId] ?: return@forEach
                        if (PluginUpdater.isNetworkFailureAlert(alert.log)) return@forEach
                        val existing = next[pluginId]
                        if (existing == null || alert.receivedAt >= existing.detectedAt) {
                            val notice = PluginUpdater.noticeFromLxAlert(plugin, alert)
                            if (!notice.hasVersionDiff ||
                                PluginUpdater.compareVersions(notice.latestVersion, plugin.version) > 0
                            ) {
                                next[pluginId] = notice
                            }
                        }
                    }
                    next
                }
            }
        }
    }

    fun refresh() {
        val list = SourceRegistryStore.list()
        val ids = list.map { it.id }.toSet()
        _plugins.value = list
        _probes.value = SourceStatsStore.all()
        _targets.value = detector.buildTargets(list)
        _activeId.value = SourceRegistryStore.activeId()
        _availableUpdates.update { it.filterKeys { id -> id in ids } }
    }

    fun importFromContent(content: String, targetPlatform: String, sourceUrl: String = "") {
        val problem = validate(content)
        if (problem != null) {
            onToast(problem)
            return
        }
        val meta = UserApiStore.parseScriptHeader(content)
        val plugin = SourceRegistryStore.pluginFromMeta(meta, platformCode(targetPlatform), content, sourceUrl)
        refresh()
        scope.launch {
            val result = SourceManager.activate(plugin.id)
            refresh()
            onToast(
                if (result.isSuccess) {
                    "已导入并启用「${plugin.name}」" + declaredSummary()
                } else {
                    "已保存「${plugin.name}」，但加载失败：${result.exceptionOrNull()?.message ?: "未知错误"}"
                }
            )
        }
    }

    fun importFromUri(context: Context, uri: Uri, targetPlatform: String) {
        val text = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readBytes()
                if (bytes.size > 4 * 1024 * 1024) null else bytes.toString(Charsets.UTF_8)
            }
        } catch (e: Exception) {
            LogReporter.w("Source", "读取脚本文件失败", e)
            null
        }
        if (text.isNullOrBlank()) {
            LogReporter.w("Source", "导入脚本失败：文件为空或过大")
            onToast("读取文件失败，请换一个文件或用「从链接导入」")
            return
        }
        importFromContent(text, targetPlatform)
    }

    fun importFromUrl(url: String, targetPlatform: String, onFinished: (Boolean, String) -> Unit) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            onFinished(false, "请填写脚本链接")
            return
        }
        if (!PluginUpdater.isHttpUrl(trimmed)) {
            onFinished(false, "链接需要以 http:// 或 https:// 开头")
            return
        }
        scope.launch {
            when (val res = updater.resolveAndDownloadScript(trimmed)) {
                is PluginUpdater.DownloadResult.ScriptReady -> {
                    val problem = validate(res.content)
                    if (problem != null) {
                        LogReporter.w("Source", "脚本校验未通过：$problem")
                        onFinished(false, problem)
                        return@launch
                    }
                    // 若是从下载页解析出的脚本，保留下载页地址以便后续持续获取新版本
                    val savedSourceUrl = res.pageUrl.ifBlank { res.resolvedJsUrl }
                    importFromContent(res.content, targetPlatform, sourceUrl = savedSourceUrl)
                    onFinished(true, "导入成功")
                }

                is PluginUpdater.DownloadResult.OpenInBrowser -> {
                    onFinished(false, res.reason)
                }

                is PluginUpdater.DownloadResult.Failed -> {
                    Log.w(TAG, "下载脚本失败: ${res.message}")
                    LogReporter.w("Source", "下载脚本失败: ${res.message}")
                    onFinished(false, res.message)
                }
            }
        }
    }

    private suspend fun saveUpdatedScript(
        plugin: SourcePlugin,
        content: String,
        savedSourceUrl: String,
    ): Pair<Boolean, String> {
        val problem = validate(content)
        if (problem != null) return false to problem

        val oldContent = SourceRegistryStore.getContent(plugin.id)
        val meta = UserApiStore.parseScriptHeader(content)
        val sameContent = oldContent != null && oldContent.trim() == content.trim()
        val sameVersion = PluginUpdater.normalizeVersion(meta.version) ==
            PluginUpdater.normalizeVersion(plugin.version)
        if (sameContent && sameVersion && (savedSourceUrl.isBlank() || plugin.sourceUrl == savedSourceUrl)) {
            return false to "「${plugin.name}」已是最新版本 (v${PluginUpdater.normalizeVersion(plugin.version)})"
        }

        val updated = plugin.copy(
            name = meta.name.ifBlank { plugin.name },
            version = meta.version.ifBlank { plugin.version },
            author = meta.author.ifBlank { plugin.author },
            description = meta.description.ifBlank { plugin.description },
            homepage = meta.homepage.ifBlank { plugin.homepage },
            sourceUrl = savedSourceUrl.ifBlank { plugin.sourceUrl },
        )
        SourceRegistryStore.upsert(updated, content)
        UserApiEngine.clearUpdateAlert(plugin.id)
        _availableUpdates.update { it - plugin.id }
        refresh()
        if (SourceRegistryStore.activeId() == plugin.id || loadedPluginId.value == plugin.id) {
            SourceManager.activate(plugin.id)
            refresh()
        }
        val oldClean = PluginUpdater.normalizeVersion(plugin.version)
        val newClean = PluginUpdater.normalizeVersion(updated.version)
        val verNote = if (oldClean != newClean) " v$oldClean → v$newClean" else " (v$newClean)"
        return true to "已更新「${updated.name}」$verNote"
    }

    fun checkPluginUpdate(id: String) {
        if (_checkingUpdates.value) return
        val plugin = SourceRegistryStore.find(id) ?: return
        _checkingUpdates.value = true
        scope.launch {
            try {
                val content = SourceRegistryStore.getContent(plugin.id)
                val cachedAlert = UserApiEngine.updateAlerts.value[plugin.id]
                when (val result = updater.checkForUpdate(plugin, content, cachedAlert)) {
                    is PluginUpdater.CheckResult.UpdateAvailable -> {
                        _availableUpdates.update { it + (plugin.id to result.notice) }
                        _showUpdatesListDialog.value = false
                        _activeUpdateNotice.value = result.notice
                    }

                    is PluginUpdater.CheckResult.UpToDate -> {
                        _availableUpdates.update { it - plugin.id }
                        onToast(result.message)
                    }

                    is PluginUpdater.CheckResult.NoUpdateSource -> {
                        onToast(result.message)
                    }

                    is PluginUpdater.CheckResult.Error -> {
                        onToast(result.message)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "检查插件更新失败: ${e.message}")
                onToast("检查更新失败：${e.message ?: "网络异常"}")
            } finally {
                _checkingUpdates.value = false
            }
        }
    }

    fun checkAllUpdates(silentIfNone: Boolean = false) {
        if (_checkingUpdates.value) return
        val all = SourceRegistryStore.list()
        if (all.isEmpty()) {
            if (!silentIfNone) onToast("还没有安装插件")
            return
        }
        lastSilentUpdateCheckAt = System.currentTimeMillis()
        _checkingUpdates.value = true
        scope.launch {
            val found = mutableListOf<PluginUpdateNotice>()
            var upToDate = 0
            var noSource = 0
            var failed = 0
            try {
                val alerts = UserApiEngine.updateAlerts.value
                for (plugin in all) {
                    val content = SourceRegistryStore.getContent(plugin.id)
                    when (val res = updater.checkForUpdate(plugin, content, alerts[plugin.id])) {
                        is PluginUpdater.CheckResult.UpdateAvailable -> {
                            found += res.notice
                            _availableUpdates.update { it + (plugin.id to res.notice) }
                        }

                        is PluginUpdater.CheckResult.UpToDate -> {
                            upToDate++
                            _availableUpdates.update { it - plugin.id }
                        }

                        is PluginUpdater.CheckResult.NoUpdateSource -> noSource++
                        is PluginUpdater.CheckResult.Error -> failed++
                    }
                }

                if (!silentIfNone) {
                    when {
                        found.size >= 2 -> {
                            _activeUpdateNotice.value = null
                            _showUpdatesListDialog.value = true
                        }

                        found.size == 1 -> {
                            _showUpdatesListDialog.value = false
                            _activeUpdateNotice.value = found.first()
                        }

                        else -> {
                            onToast(
                                buildString {
                                    when {
                                        upToDate > 0 -> append("全部已是最新 ($upToDate)")
                                        failed > 0 -> append("检查更新失败 ($failed)")
                                        else -> append("暂无可自动检测更新的插件 ($noSource)")
                                    }
                                    if (upToDate > 0 && failed > 0) append("，失败 $failed 个")
                                }
                            )
                        }
                    }
                }
            } finally {
                _checkingUpdates.value = false
            }
        }
    }

    fun silentCheckUpdatesIfNeeded(minIntervalMs: Long = 10 * 60 * 1000L) {
        val now = System.currentTimeMillis()
        if (_checkingUpdates.value || SourceRegistryStore.list().isEmpty()) return
        if (now - lastSilentUpdateCheckAt < minIntervalMs) return
        checkAllUpdates(silentIfNone = true)
    }

    fun openUpdateCenter() {
        val notices = _availableUpdates.value.values.toList()
        when {
            notices.size >= 2 -> {
                _activeUpdateNotice.value = null
                _showUpdatesListDialog.value = true
            }

            notices.size == 1 -> {
                _showUpdatesListDialog.value = false
                _activeUpdateNotice.value = notices.first()
            }

            else -> checkAllUpdates(silentIfNone = false)
        }
    }

    fun openUpdateDetail(notice: PluginUpdateNotice) {
        _showUpdatesListDialog.value = false
        _activeUpdateNotice.value = notice
    }

    fun dismissUpdateDialogs() {
        if (_updatingPluginId.value != null) return
        _showUpdatesListDialog.value = false
        _activeUpdateNotice.value = null
    }

    fun performPluginUpdate(
        notice: PluginUpdateNotice,
        onOpenBrowser: (String) -> Unit,
    ) {
        if (_updatingPluginId.value != null) return
        val plugin = SourceRegistryStore.find(notice.pluginId) ?: run {
            onToast("插件不存在")
            return
        }
        val targetUrl = notice.targetUrl
        if (targetUrl.isBlank()) {
            onToast("该插件未提供可用更新地址")
            return
        }
        _updatingPluginId.value = plugin.id
        _updateProgressStage.value = "准备更新…"
        scope.launch {
            try {
                val result = updater.resolveAndDownloadScript(
                    url = targetUrl,
                    pluginName = plugin.name,
                    expectedVersion = notice.latestVersion,
                    onStage = { stage -> _updateProgressStage.value = stage },
                )
                when (result) {
                    is PluginUpdater.DownloadResult.ScriptReady -> {
                        _updateProgressStage.value = "正在应用更新…"
                        val savedUrl = if (notice.source == "xinghai") {
                            notice.updatePageUrl.ifBlank { result.pageUrl }
                        } else {
                            result.pageUrl.ifBlank { result.resolvedJsUrl }
                        }
                        val (ok, msg) = saveUpdatedScript(plugin, result.content, savedUrl)
                        onToast(msg)
                        if (ok) {
                            _activeUpdateNotice.value = null
                            if (_availableUpdates.value.isNotEmpty()) {
                                _showUpdatesListDialog.value = _availableUpdates.value.size >= 1
                            }
                        }
                    }

                    is PluginUpdater.DownloadResult.OpenInBrowser -> {
                        _activeUpdateNotice.value = null
                        onToast("该更新需前往下载页获取，已为你打开浏览器")
                        onOpenBrowser(result.pageUrl)
                    }

                    is PluginUpdater.DownloadResult.Failed -> {
                        onToast("更新失败：${result.message}")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "执行插件更新失败: ${e.message}")
                onToast("更新失败：${e.message ?: "网络异常"}")
            } finally {
                _updatingPluginId.value = null
                _updateProgressStage.value = ""
            }
        }
    }

    fun updatePluginFromUrl(id: String, url: String, onFinished: (Boolean, String) -> Unit) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            onFinished(false, "请填写脚本链接或下载页链接")
            return
        }
        if (!PluginUpdater.isHttpUrl(trimmed)) {
            onFinished(false, "链接需要以 http:// 或 https:// 开头")
            return
        }
        val plugin = SourceRegistryStore.find(id) ?: run {
            onFinished(false, "插件不存在")
            return
        }
        _checkingUpdates.value = true
        scope.launch {
            try {
                when (val res = updater.resolveAndDownloadScript(trimmed, pluginName = plugin.name)) {
                    is PluginUpdater.DownloadResult.ScriptReady -> {
                        val savedUrl = res.pageUrl.ifBlank { res.resolvedJsUrl }
                        val (_, msg) = saveUpdatedScript(plugin, res.content, savedUrl)
                        onToast(msg)
                        onFinished(true, msg)
                    }

                    is PluginUpdater.DownloadResult.OpenInBrowser -> {
                        onFinished(false, res.reason)
                    }

                    is PluginUpdater.DownloadResult.Failed -> {
                        onFinished(false, res.message)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "链接更新插件失败: ${e.message}")
                onFinished(false, "更新失败：${e.message ?: "网络异常"}")
            } finally {
                _checkingUpdates.value = false
            }
        }
    }

    private fun validate(content: String): String? {
        val problem = PluginUpdater.validateScriptContent(content)
        if (problem != null) return problem
        val text = content.trim()
        val head = text.take(512).lowercase()
        if (!head.contains("/*!") && !text.contains("musicUrl")) {
            onToast("提示：脚本里没有找到 musicUrl 声明，可能不是标准 LX 音源")
        }
        return null
    }

    private fun declaredSummary(): String {
        val declared = UserApiEngine.declaredSources.value
        if (declared.isEmpty()) return ""
        return "，脚本声明支持 " + declared.joinToString("/") { lxLabel(it) }
    }

    fun setEnable(id: String, enable: Boolean) {
        SourceRegistryStore.update(id) { it.copy(enable = enable) }
        val currentActive = SourceRegistryStore.activeId()
        val currentLoaded = loadedPluginId.value
        if (!enable && (currentActive == id || currentLoaded == id)) {
            val next = SourceRegistryStore.list().firstOrNull { it.id != id && it.enable }
            if (next != null) {
                activate(next.id)
            } else {
                SourceRegistryStore.setActiveId(null)
                unload()
            }
        } else {
            refresh()
        }
    }

    fun setTargetPlatform(id: String, platformCode: String) {
        SourceRegistryStore.update(id) { it.copy(targetPlatform = platformCode) }
        refresh()
    }

    fun moveUp(id: String) {
        if (SourceRegistryStore.moveUp(id)) refresh()
    }

    fun moveDown(id: String) {
        if (SourceRegistryStore.moveDown(id)) refresh()
    }

    fun activate(id: String) {
        scope.launch {
            val result = SourceManager.activate(id)
            refresh()
            onToast(
                result.fold(
                    onSuccess = { "已切换到「$it」" },
                    onFailure = { it.message ?: "切换失败" },
                )
            )
        }
    }

    fun reloadActive() {
        scope.launch {
            val ok = SourceManager.preloadActive()
            refresh()
            onToast(if (ok) "音源已重新加载" else "重新加载失败，请检查脚本或重新导入")
        }
    }

    fun unload() {
        SourceManager.unloadEngine()
        refresh()
        onToast("已停止使用音源脚本，将回落到内置直连")
    }

    fun remove(id: String) {
        val name = SourceRegistryStore.find(id)?.name ?: "该插件"
        SourceRegistryStore.remove(id)
        UserApiEngine.clearUpdateAlert(id)
        _availableUpdates.update { it - id }
        if (SourceManager.currentPluginIdOrNull() == id) SourceManager.unloadEngine()
        refresh()
        onToast("已删除「$name」")
    }

    fun detectAll() {
        if (_detecting.value) return
        val plugins = SourceRegistryStore.list()
        val targets = detector.buildTargets(plugins)
        if (targets.isEmpty()) {
            onToast("没有可检测的音源")
            return
        }
        _detecting.value = true
        _detectProgress.value = 0 to targets.size
        scope.launch {
            try {
                var done = 0
                val results = detector.detectAll(plugins) { probe ->
                    SourceStatsStore.save(listOf(probe))
                    _probes.value = SourceStatsStore.all()
                    done++
                    _detectProgress.value = done to targets.size
                }
                _lastDetectAt.value = System.currentTimeMillis()
                refresh()
                val ok = results.count { it.status == ProbeStatus.OK }
                val slow = results.count { it.status == ProbeStatus.SLOW }
                val fail = results.count { it.status == ProbeStatus.FAIL }
                val untestable = results.count { it.status == ProbeStatus.UNTESTABLE }
                onToast(
                    buildString {
                        append("检测完成：正常 $ok")
                        if (slow > 0) append(" / 偏慢 $slow")
                        if (fail > 0) append(" / 失败 $fail")
                        if (untestable > 0) append(" / 无法自动检测 $untestable")
                    }
                )
            } catch (e: Exception) {
                Log.w(TAG, "检测异常: ${e.message}")
                LogReporter.w("Source", "音源检测异常", e)
                onToast("检测中断：${e.message ?: "未知错误"}")
            } finally {
                _detecting.value = false
                refresh()
            }
        }
    }

    fun detectOne(targetId: String) {
        if (_detecting.value) return
        val target = _targets.value.firstOrNull { it.id == targetId } ?: return
        scope.launch {
            val probe = detector.detectOne(target)
            SourceStatsStore.save(listOf(probe))
            _lastDetectAt.value = System.currentTimeMillis()
            refresh()
            onToast("${target.label}：${probe.status.label}（${probe.latencyLabel}）")
        }
    }

    fun startPluginDetect(pluginId: String, quick: Boolean) {
        if (pluginDetectJob?.isActive == true) return
        val plugin = SourceRegistryStore.find(pluginId)
        if (plugin == null) {
            onToast("插件不存在")
            return
        }
        val platforms = plugin.declaredPlatforms
            .ifEmpty { SourcePlatform.builtins }
            .sortedBy { it.ordinal }
        _pluginDetect.value = PluginDetectState(
            plugin = plugin,
            quick = quick,
            running = true,
            total = 0,
            done = 0,
            groups = platforms.map { PlatformQualityGroup(it) },
        )

        pluginDetectJob = scope.launch {
            try {
                val loaded = SourceManager.withPlugin(plugin) {
                    val declared = UserApiEngine.declaredQualities.value
                    val plan = platforms.associateWith { platform ->
                        val all = declared[platform.lxCode].orEmpty().ifEmpty { listOf("128k") }
                        if (quick) all.takeLast(2) else all
                    }
                    val total = plan.values.sumOf { it.size }
                    var done = 0
                    _pluginDetect.update { it?.copy(total = total) }

                    fun record(platform: SourcePlatform, probe: com.aesthetic.music.data.source.QualityProbe) {
                        done++
                        _pluginDetect.update { state ->
                            state?.copy(
                                done = done,
                                groups = state.groups.map { group ->
                                    if (group.platform == platform) {
                                        group.copy(qualities = group.qualities + probe)
                                    } else {
                                        group
                                    }
                                },
                            )
                        }
                    }

                    for ((platform, qualities) in plan) {
                        val platformProbes = try {
                            detector.detectPluginQualities(plugin, platform, qualities) { probe ->
                                record(platform, probe)
                            }
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            qualities.map { quality ->
                                com.aesthetic.music.data.source.QualityProbe(
                                    quality = quality,
                                    status = ProbeStatus.FAIL,
                                    detail = e.message ?: "检测异常",
                                ).also { record(platform, it) }
                            }
                        }
                        persistPlatformSummary(plugin.id, platform, platformProbes)
                    }
                }
                _pluginDetect.update {
                    if (loaded == null) {
                        it?.copy(running = false, error = "脚本未能加载到沙箱")
                    } else {
                        it?.copy(running = false)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "插件检测中断: ${e.message}")
                LogReporter.w("Source", "插件检测中断", e)
                _pluginDetect.update { it?.copy(running = false, error = e.message ?: "检测中断") }
            } finally {
                withContext(kotlinx.coroutines.NonCancellable) {
                    runCatching { SourceManager.restoreActive() }
                }
                refresh()
            }
        }
    }

    private fun persistPlatformSummary(
        pluginId: String,
        platform: SourcePlatform,
        probes: List<com.aesthetic.music.data.source.QualityProbe>,
    ) {
        if (probes.isEmpty()) return
        val target = SourceProbe.pluginTarget(pluginId, platform)
        val now = System.currentTimeMillis()
        val passing = probes.filter { it.status == ProbeStatus.OK || it.status == ProbeStatus.SLOW }
        val summary = when {
            passing.isNotEmpty() -> {
                val bestMs = passing.mapNotNull { it.latencyMs.takeIf { ms -> ms >= 0 } }.minOrNull() ?: -1L
                SourceProbe(
                    target = target,
                    status = if (bestMs >= 0) SourceProbe.statusOf(bestMs, ok = true) else ProbeStatus.OK,
                    latencyMs = bestMs,
                    detail = "已通过 ${passing.size}/${probes.size} 档",
                    checkedAt = now,
                )
            }

            probes.all { it.status == ProbeStatus.UNTESTABLE } -> {
                SourceProbe(
                    target = target,
                    status = ProbeStatus.UNTESTABLE,
                    detail = "${platform.label}暂不支持自动检测",
                    checkedAt = now,
                )
            }

            else -> {
                SourceProbe(
                    target = target,
                    status = ProbeStatus.FAIL,
                    latencyMs = -1L,
                    detail = probes.firstOrNull { it.detail.isNotBlank() }?.detail ?: "样本检测未通过",
                    checkedAt = now,
                )
            }
        }
        SourceStatsStore.save(listOf(summary))
        _probes.value = SourceStatsStore.all()
    }

    fun clearPluginDetect() {
        if (pluginDetectJob?.isActive == true) {
            pluginDetectJob?.cancel()
        }
        pluginDetectJob = null
        _pluginDetect.value = null
    }

    companion object {
        private const val TAG = "SourceController"

        val platformOptions: List<Pair<String, String>> =
            listOf("" to "全平台通用") +
                SourcePlatform.builtins.map { it.code to it.label }

        fun platformCode(code: String): String = SourcePlatform.of(code)?.code ?: ""

        fun lxLabel(lx: String): String = SourcePlatform.labelOf(lx)
    }
}
