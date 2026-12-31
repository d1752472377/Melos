package com.aesthetic.music.ui.shell

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.aesthetic.music.ui.settings.SettingsController
import com.aesthetic.music.ui.source.PluginManageScreen
import com.aesthetic.music.ui.source.SourceActions
import com.aesthetic.music.ui.source.SourceController

@Composable
fun PluginManageDestination(
    sources: SourceController,
    settings: SettingsController,
    nav: ShellNav,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val plugins by sources.plugins.collectAsState()
    val probes by sources.probes.collectAsState()
    val detecting by sources.detecting.collectAsState()
    val checkingUpdates by sources.checkingUpdates.collectAsState()
    val availableUpdates by sources.availableUpdates.collectAsState()
    val showUpdatesListDialog by sources.showUpdatesListDialog.collectAsState()
    val activeUpdateNotice by sources.activeUpdateNotice.collectAsState()
    val updatingPluginId by sources.updatingPluginId.collectAsState()
    val updateProgressStage by sources.updateProgressStage.collectAsState()
    val activeId by sources.activeId.collectAsState()
    val loadedPluginId by sources.loadedPluginId.collectAsState()
    val engineReady by sources.engineReady.collectAsState()
    val engineError by sources.engineError.collectAsState()
    val pluginDetect by sources.pluginDetect.collectAsState()
    val userPrefs by settings.prefs.collectAsState()

    LaunchedEffect(Unit) {
        sources.refresh()
        sources.silentCheckUpdatesIfNeeded()
    }

    val openBrowser: (String) -> Unit = remember(context) {
        { url ->
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                onToast("无法打开浏览器，请手动访问：$url")
            }
        }
    }

    val actions = remember(sources, settings, openBrowser) {
        SourceActions(
            importFromContent = { content, platform -> sources.importFromContent(content, platform) },
            importFromUri = sources::importFromUri,
            importFromUrl = sources::importFromUrl,
            checkUpdate = sources::checkPluginUpdate,
            checkAllUpdates = { sources.checkAllUpdates(silentIfNone = false) },
            openUpdateCenter = sources::openUpdateCenter,
            openUpdateDetail = sources::openUpdateDetail,
            dismissUpdateDialogs = sources::dismissUpdateDialogs,
            performPluginUpdate = { notice -> sources.performPluginUpdate(notice, openBrowser) },
            openUrlInBrowser = openBrowser,
            updateFromUrl = sources::updatePluginFromUrl,
            setEnable = sources::setEnable,
            setPlatform = sources::setTargetPlatform,
            moveUp = sources::moveUp,
            moveDown = sources::moveDown,
            activate = sources::activate,
            reload = sources::reloadActive,
            unload = sources::unload,
            remove = sources::remove,
            refresh = sources::refresh,
            detectAll = sources::detectAll,
            detectOne = sources::detectOne,
            startPluginDetect = sources::startPluginDetect,
            clearPluginDetect = sources::clearPluginDetect,
            setSourceFailover = settings::setSourceFailover,
            setSourceSmartSwitch = settings::setSourceSmartSwitch,
            setSourceFastest = settings::setSourceFastest,
        )
    }

    PluginManageScreen(
        plugins = plugins,
        probes = probes,
        detecting = detecting,
        checkingUpdates = checkingUpdates,
        availableUpdates = availableUpdates,
        showUpdatesListDialog = showUpdatesListDialog,
        activeUpdateNotice = activeUpdateNotice,
        updatingPluginId = updatingPluginId,
        updateProgressStage = updateProgressStage,
        activeId = activeId,
        loadedPluginId = loadedPluginId,
        engineReady = engineReady,
        engineError = engineError,
        pluginDetect = pluginDetect,
        userPrefs = userPrefs,
        actions = actions,
        onToast = onToast,
        onBack = nav.popBack,
    )
}
