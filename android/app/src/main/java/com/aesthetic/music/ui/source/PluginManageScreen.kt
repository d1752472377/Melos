package com.aesthetic.music.ui.source

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aesthetic.music.R
import com.aesthetic.music.data.settings.UserPrefs
import com.aesthetic.music.data.source.PlatformQualityGroup
import com.aesthetic.music.data.source.PluginDetectState
import com.aesthetic.music.data.source.PluginUpdateNotice
import com.aesthetic.music.data.source.PluginUpdater
import com.aesthetic.music.data.source.ProbeStatus
import com.aesthetic.music.data.source.QualityProbe
import com.aesthetic.music.data.source.SourcePlatform
import com.aesthetic.music.data.source.SourcePlugin
import com.aesthetic.music.data.source.SourceProbe
import com.aesthetic.music.ui.components.AppBottomSheet
import com.aesthetic.music.ui.components.AppConfirmDialog
import com.aesthetic.music.ui.components.AppDropdownDivider
import com.aesthetic.music.ui.components.AppDropdownItem
import com.aesthetic.music.ui.components.AppDropdownMenu
import com.aesthetic.music.ui.components.AppSolidButton
import com.aesthetic.music.ui.home.HomeAmbientGlowBackground
import com.aesthetic.music.ui.home.iosGlassCard
import com.aesthetic.music.ui.theme.AccentAmber
import com.aesthetic.music.ui.theme.AccentCyan
import com.aesthetic.music.ui.theme.AccentMint
import com.aesthetic.music.ui.theme.AccentRose
import com.aesthetic.music.ui.theme.AppSpacing
import com.aesthetic.music.ui.theme.CardBorder
import com.aesthetic.music.ui.theme.PrimaryBrown
import com.aesthetic.music.ui.theme.Stone100
import com.aesthetic.music.ui.theme.Stone200
import com.aesthetic.music.ui.theme.Surface as SurfaceColor
import com.aesthetic.music.ui.theme.TextFaint
import com.aesthetic.music.ui.theme.TextMuted
import com.aesthetic.music.ui.theme.TextPrimary
import com.aesthetic.music.ui.theme.TextSoft
import java.util.Locale

data class SourceActions(
    val importFromContent: (content: String, targetPlatform: String) -> Unit,
    val importFromUri: (Context, android.net.Uri, targetPlatform: String) -> Unit,
    val importFromUrl: (url: String, targetPlatform: String, onFinished: (Boolean, String) -> Unit) -> Unit,
    val checkUpdate: (id: String) -> Unit = {},
    val checkAllUpdates: () -> Unit = {},
    val openUpdateCenter: () -> Unit = {},
    val openUpdateDetail: (PluginUpdateNotice) -> Unit = {},
    val dismissUpdateDialogs: () -> Unit = {},
    val performPluginUpdate: (PluginUpdateNotice) -> Unit = {},
    val openUrlInBrowser: (String) -> Unit = {},
    val updateFromUrl: (id: String, url: String, onFinished: (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
    val setEnable: (id: String, enable: Boolean) -> Unit,
    val setPlatform: (id: String, platformCode: String) -> Unit,
    val moveUp: (id: String) -> Unit = {},
    val moveDown: (id: String) -> Unit = {},
    val activate: (id: String) -> Unit,
    val reload: () -> Unit,
    val unload: () -> Unit,
    val remove: (id: String) -> Unit,
    val refresh: () -> Unit,
    val detectAll: () -> Unit,
    val detectOne: (targetId: String) -> Unit,
    val startPluginDetect: (pluginId: String, quick: Boolean) -> Unit,
    val clearPluginDetect: () -> Unit,
    val setSourceFailover: (Boolean) -> Unit,
    val setSourceSmartSwitch: (Boolean) -> Unit,
    val setSourceFastest: (Boolean) -> Unit,
)

private enum class SortMode(val label: String) {
    Manual("默认顺序"),
    Speed("速度优先"),
    Recent("最近使用"),
    Name("名称"),
}

@Composable
fun PluginManageScreen(
    plugins: List<SourcePlugin>,
    probes: Map<String, SourceProbe>,
    detecting: Boolean,
    checkingUpdates: Boolean = false,
    availableUpdates: Map<String, PluginUpdateNotice> = emptyMap(),
    showUpdatesListDialog: Boolean = false,
    activeUpdateNotice: PluginUpdateNotice? = null,
    updatingPluginId: String? = null,
    updateProgressStage: String = "",
    activeId: String?,
    loadedPluginId: String?,
    engineReady: Boolean,
    engineError: String?,
    pluginDetect: PluginDetectState?,
    userPrefs: UserPrefs,
    actions: SourceActions,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var importPlatform by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }
    var showUrlSheet by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }
    var importingUrl by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SourcePlugin?>(null) }
    var showUnloadConfirm by remember { mutableStateOf(false) }
    var platformSheetPlugin by remember { mutableStateOf<SourcePlugin?>(null) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var detectChoicePlugin by remember { mutableStateOf<SourcePlugin?>(null) }
    var updateUrlPlugin by remember { mutableStateOf<SourcePlugin?>(null) }
    var updateUrlInput by remember { mutableStateOf("") }
    var updatingByUrl by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(SortMode.Manual) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var overviewMenuExpanded by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        actions.importFromUri(context, uri, importPlatform)
        showAddSheet = false
    }

    val sortedPlugins = remember(plugins, probes, sortMode) {
        when (sortMode) {
            SortMode.Manual -> plugins
            SortMode.Recent -> plugins.sortedByDescending { it.lastUsedAt }
            SortMode.Name -> plugins.sortedBy { it.name.lowercase(Locale.getDefault()) }
            SortMode.Speed -> plugins.sortedBy { pluginSpeed(it, probes) }
        }
    }
    val enabledCount = plugins.count { it.enable }
    val running = engineReady && loadedPluginId != null
    val updatesList = remember(availableUpdates, sortedPlugins) {
        val order = sortedPlugins.mapIndexed { idx, p -> p.id to idx }.toMap()
        availableUpdates.values.sortedBy { order[it.pluginId] ?: Int.MAX_VALUE }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeAmbientGlowBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding(),
        ) {
            // ===== 顶部栏：返回 | 分段胶囊（扩展插件 / 插件设置） | 添加 =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.page, vertical = AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .iosGlassCard(shape = CircleShape, elevation = 0.dp)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                SegmentedTabBar(
                    tabs = listOf("扩展插件", "插件设置"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .iosGlassCard(shape = CircleShape, elevation = 0.dp)
                        .clickable { showAddSheet = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "添加插件",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (selectedTab == 0) {
                // ===== 概览卡片 =====
                PluginOverviewCard(
                    enabledCount = enabledCount,
                    totalCount = plugins.size,
                    running = running,
                    engineError = engineError,
                    checkingUpdates = checkingUpdates,
                    detecting = detecting,
                    updateCount = availableUpdates.size,
                    menuExpanded = overviewMenuExpanded,
                    onMenuExpandedChange = { overviewMenuExpanded = it },
                    onOpenStatus = { showStatusSheet = true },
                    onPrimaryAction = {
                        if (availableUpdates.isNotEmpty()) {
                            actions.openUpdateCenter()
                        } else {
                            actions.checkAllUpdates()
                        }
                    },
                    onDetectAll = actions.detectAll,
                    onReload = actions.reload,
                    onRefresh = actions.refresh,
                    onUnload = { showUnloadConfirm = true },
                )

                // ===== 列表标题栏 =====
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AppSpacing.page,
                            end = AppSpacing.page,
                            top = AppSpacing.section,
                            bottom = AppSpacing.md,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "音源插件",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = TextSoft,
                        modifier = Modifier.weight(1f),
                    )
                    if (plugins.size > 1) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { sortMenuExpanded = true }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "排序",
                                    tint = TextSoft,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(sortMode.label, fontSize = 12.sp, color = TextSoft)
                            }
                            AppDropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                SortMode.entries.forEach { mode ->
                                    AppDropdownItem(
                                        text = mode.label,
                                        selected = mode == sortMode,
                                        onClick = {
                                            sortMode = mode
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = "${plugins.size}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSoft,
                    )
                }

                // ===== 插件列表 =====
                if (plugins.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = AppSpacing.page)
                            .fillMaxWidth()
                            .iosGlassCard(shape = RoundedCornerShape(22.dp), elevation = 0.dp)
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PrimaryBrown.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = PrimaryBrown,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "还没有音源插件",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "支持从本地 .js 文件或在线链接导入 LX 音源脚本",
                            fontSize = 12.sp,
                            color = TextSoft,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        AppSolidButton(
                            text = "添加插件",
                            icon = Icons.Filled.Add,
                            onClick = { showAddSheet = true },
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpacing.page),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val canReorder = sortMode == SortMode.Manual && sortedPlugins.size > 1
                        sortedPlugins.forEachIndexed { index, plugin ->
                            val updateNotice = availableUpdates[plugin.id]
                            PluginCard(
                                plugin = plugin,
                                probes = probes,
                                isActive = plugin.id == activeId,
                                isRunning = plugin.id == loadedPluginId && engineReady,
                                detecting = detecting || pluginDetect?.running == true,
                                checkingUpdates = checkingUpdates,
                                updateNotice = updateNotice,
                                canReorder = canReorder,
                                canMoveUp = index > 0,
                                canMoveDown = index < sortedPlugins.lastIndex,
                                onActivate = { actions.activate(plugin.id) },
                                onToggleEnable = { actions.setEnable(plugin.id, it) },
                                onPickPlatform = { platformSheetPlugin = plugin },
                                onMoveUp = { actions.moveUp(plugin.id) },
                                onMoveDown = { actions.moveDown(plugin.id) },
                                onCheckUpdate = {
                                    if (updateNotice != null) {
                                        actions.openUpdateDetail(updateNotice)
                                    } else {
                                        actions.checkUpdate(plugin.id)
                                    }
                                },
                                onUpdateByUrl = {
                                    updateUrlInput = plugin.sourceUrl.ifBlank {
                                        if (PluginUpdater.isXingHaiPlugin(plugin.name, null)) {
                                            "https://${PluginUpdater.XINGHAI_ACTIVE_DOMAIN}/lx/vers.php"
                                        } else {
                                            ""
                                        }
                                    }
                                    updateUrlPlugin = plugin
                                },
                                onOpenUpdateNotice = { notice -> actions.openUpdateDetail(notice) },
                                onDetect = { detectChoicePlugin = plugin },
                                onDelete = { pendingDelete = plugin },
                            )
                        }
                    }
                }
            } else {
                // ===== Tab 1：插件设置 =====
                PluginSettingsTab(
                    plugins = plugins,
                    activeId = activeId,
                    enabledCount = enabledCount,
                    running = running,
                    engineError = engineError,
                    detecting = detecting,
                    checkingUpdates = checkingUpdates,
                    updateCount = availableUpdates.size,
                    userPrefs = userPrefs,
                    actions = actions,
                    onPickPlatform = { plugin -> platformSheetPlugin = plugin },
                    onUnload = { showUnloadConfirm = true },
                    onToast = onToast,
                )
            }

            Spacer(Modifier.height(104.dp))
        }
    }

    // ===== 批量更新列表弹窗（对应参考图 1） =====
    if (showUpdatesListDialog && updatesList.isNotEmpty() && activeUpdateNotice == null) {
        PluginUpdatesListDialog(
            updates = updatesList,
            onSelectNotice = { notice -> actions.openUpdateDetail(notice) },
            onDismiss = actions.dismissUpdateDialogs,
        )
    }

    // ===== 单个插件新版本详情弹窗（对应参考图 2） =====
    activeUpdateNotice?.let { notice ->
        PluginUpdateDetailDialog(
            notice = notice,
            isUpdating = updatingPluginId == notice.pluginId,
            progressStage = updateProgressStage,
            onUpdateNow = { actions.performPluginUpdate(notice) },
            onOpenBrowser = { url -> actions.openUrlInBrowser(url) },
            onDismiss = actions.dismissUpdateDialogs,
        )
    }

    if (showAddSheet) {
        AppBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(title = "添加插件", onClose = { showAddSheet = false })
                Spacer(Modifier.height(AppSpacing.xl))
                Text("适用平台", fontSize = 12.sp, color = TextSoft)
                Spacer(Modifier.height(AppSpacing.xs))
                PlatformPickerRow(selected = importPlatform, onSelect = { importPlatform = it })
                Spacer(Modifier.height(AppSpacing.xl))
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                    ImportTile(
                        title = "从文件导入",
                        subtitle = "选择 .js 文件",
                        icon = Icons.Filled.Description,
                        modifier = Modifier.weight(1f),
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                    )
                    ImportTile(
                        title = "从链接导入",
                        subtitle = "支持直链或下载页",
                        icon = Icons.Filled.Link,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showAddSheet = false
                            showUrlSheet = true
                        },
                    )
                }
                Spacer(Modifier.height(AppSpacing.page))
            }
        }
    }

    if (showUrlSheet) {
        AppBottomSheet(onDismissRequest = { if (!importingUrl) showUrlSheet = false }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(
                    title = "从链接导入",
                    subtitle = "支持 .js 脚本直链或插件下载页链接（自动提取直链）",
                    onClose = { if (!importingUrl) showUrlSheet = false },
                )
                Spacer(Modifier.height(AppSpacing.lg))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://example.com/source.js") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceColor,
                        unfocusedContainerColor = SurfaceColor,
                        focusedBorderColor = PrimaryBrown,
                        unfocusedBorderColor = CardBorder,
                    ),
                )
                Spacer(Modifier.height(AppSpacing.md))
                PlatformPickerRow(selected = importPlatform, onSelect = { importPlatform = it })
                Spacer(Modifier.height(AppSpacing.xl))
                AppSolidButton(
                    text = if (importingUrl) "解析并导入中…" else "导入",
                    enabled = !importingUrl && urlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    onClick = {
                        importingUrl = true
                        actions.importFromUrl(urlInput, importPlatform) { ok, message ->
                            importingUrl = false
                            if (ok) {
                                showUrlSheet = false
                                urlInput = ""
                            } else {
                                onToast(message)
                            }
                        }
                    },
                )
                Spacer(Modifier.height(AppSpacing.page))
            }
        }
    }

    if (showStatusSheet) {
        AppBottomSheet(onDismissRequest = { showStatusSheet = false }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(
                    title = "插件运行状态",
                    subtitle = when {
                        !engineError.isNullOrBlank() -> "运行异常"
                        running -> "运行正常"
                        enabledCount > 0 -> "已就绪，按需加载"
                        else -> "未加载"
                    },
                    onClose = { showStatusSheet = false },
                )
                Spacer(Modifier.height(AppSpacing.xl))
                Text("运行概览", fontSize = 12.sp, color = TextSoft)
                Spacer(Modifier.height(AppSpacing.xs))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceColor)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(AppSpacing.xl),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (engineError.isNullOrBlank()) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = if (engineError.isNullOrBlank()) AccentMint else AccentRose,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(AppSpacing.sm))
                        Text(
                            text = engineError ?: if (running) "沙箱引擎运行正常" else "已就绪，播放时自动按需加载",
                            fontSize = 12.5.sp,
                            color = if (engineError.isNullOrBlank()) TextPrimary else AccentRose,
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.xxl))
                    Row(Modifier.fillMaxWidth()) {
                        StatusStat("已启用", enabledCount, Modifier.weight(1f))
                        StatusStat("已加载", if (running) 1 else 0, Modifier.weight(1f))
                        StatusStat("暂时停用", plugins.count { !it.enable }, Modifier.weight(1f))
                        StatusStat("启动失败", if (engineError.isNullOrBlank()) 0 else 1, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(AppSpacing.xl))
                AppSolidButton(
                    text = "重新加载",
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    onClick = {
                        actions.reload()
                        showStatusSheet = false
                    },
                )
                Spacer(Modifier.height(AppSpacing.page))
            }
        }
    }

    detectChoicePlugin?.let { plugin ->
        AppBottomSheet(onDismissRequest = { detectChoicePlugin = null }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(
                    title = "检测可用性",
                    subtitle = plugin.name,
                    onClose = { detectChoicePlugin = null },
                )
                Spacer(Modifier.height(AppSpacing.lg))
                DetectChoiceRow(
                    title = "快速检测",
                    subtitle = "检测各平台声明的最高两档音质",
                    icon = Icons.Filled.Bolt,
                    accent = AccentCyan,
                ) {
                    detectChoicePlugin = null
                    actions.startPluginDetect(plugin.id, true)
                }
                Spacer(Modifier.height(AppSpacing.sm))
                DetectChoiceRow(
                    title = "全档检测",
                    subtitle = "检测全部声明音质并记录可用性",
                    icon = Icons.Filled.Tune,
                    accent = PrimaryBrown,
                ) {
                    detectChoicePlugin = null
                    actions.startPluginDetect(plugin.id, false)
                }
                Spacer(Modifier.height(AppSpacing.xxxl))
            }
        }
    }

    pluginDetect?.let { state ->
        AppBottomSheet(onDismissRequest = { actions.clearPluginDetect() }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(
                    title = state.title,
                    subtitle = state.plugin.name,
                    onClose = { actions.clearPluginDetect() },
                )
                Spacer(Modifier.height(AppSpacing.xl))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceColor)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(AppSpacing.xl),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when {
                                state.running -> "正在切换检测项"
                                state.error != null -> "检测中断"
                                else -> "检测完成"
                            },
                            fontSize = 12.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (state.total > 0) "已检测 ${state.done} / ${state.total} 档" else "准备中",
                            fontSize = 10.5.sp,
                            color = TextSoft,
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.md))
                    val progress = if (state.total > 0) (state.done.toFloat() / state.total).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryBrown,
                        trackColor = Stone100,
                    )
                }
                Spacer(Modifier.height(AppSpacing.lg))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "本次样本",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${state.groups.count { it.qualities.isNotEmpty() }} 个平台",
                        fontSize = 10.5.sp,
                        color = TextSoft,
                    )
                }
                Spacer(Modifier.height(AppSpacing.sm))
                val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.42f).dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    state.groups.filter { it.qualities.isNotEmpty() }.forEach { group ->
                        QualityGroupCard(group)
                        Spacer(Modifier.height(AppSpacing.sm))
                    }
                }
                Spacer(Modifier.height(AppSpacing.xs))
                AppSolidButton(
                    text = if (state.running) "取消检测" else "完成",
                    destructive = state.running,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    onClick = { actions.clearPluginDetect() },
                )
                Spacer(Modifier.height(AppSpacing.page))
            }
        }
    }

    platformSheetPlugin?.let { plugin ->
        AppBottomSheet(onDismissRequest = { platformSheetPlugin = null }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(
                    title = "指定平台 · ${plugin.name}",
                    onClose = { platformSheetPlugin = null },
                )
                Spacer(Modifier.height(AppSpacing.sm))
                PlatformOptionsList(
                    selected = plugin.targetPlatform,
                    onSelect = { code ->
                        actions.setPlatform(plugin.id, code)
                        platformSheetPlugin = null
                    },
                )
                Spacer(Modifier.height(AppSpacing.page))
            }
        }
    }

    updateUrlPlugin?.let { plugin ->
        AppBottomSheet(onDismissRequest = { if (!updatingByUrl) updateUrlPlugin = null }) {
            Column(Modifier.padding(horizontal = AppSpacing.page)) {
                SheetHeader(
                    title = "通过链接更新 · ${plugin.name}",
                    subtitle = "支持 .js 脚本直链或下载页链接（如星海 vers.php，自动两步解析）",
                    onClose = { if (!updatingByUrl) updateUrlPlugin = null },
                )
                Spacer(Modifier.height(AppSpacing.lg))
                OutlinedTextField(
                    value = updateUrlInput,
                    onValueChange = { updateUrlInput = it },
                    placeholder = { Text("https://example.com/source.js 或下载页链接") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceColor,
                        unfocusedContainerColor = SurfaceColor,
                        focusedBorderColor = PrimaryBrown,
                        unfocusedBorderColor = CardBorder,
                    ),
                )
                Spacer(Modifier.height(AppSpacing.xl))
                AppSolidButton(
                    text = if (updatingByUrl) "解析并更新中…" else "检查并更新",
                    enabled = !updatingByUrl && updateUrlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    onClick = {
                        updatingByUrl = true
                        actions.updateFromUrl(plugin.id, updateUrlInput) { ok, message ->
                            updatingByUrl = false
                            if (ok) {
                                updateUrlPlugin = null
                                updateUrlInput = ""
                            } else {
                                onToast(message)
                            }
                        }
                    },
                )
                Spacer(Modifier.height(AppSpacing.page))
            }
        }
    }

    pendingDelete?.let { plugin ->
        AppConfirmDialog(
            onDismissRequest = { pendingDelete = null },
            title = "移除插件",
            message = "将删除「${plugin.name}」的脚本与配置。",
            confirmText = "移除",
            onConfirm = {
                actions.remove(plugin.id)
                pendingDelete = null
            },
        )
    }

    if (showUnloadConfirm) {
        AppConfirmDialog(
            onDismissRequest = { showUnloadConfirm = false },
            title = "停止使用音源脚本",
            message = "播放将回落到内置直连，已安装的插件不会被删除。",
            confirmText = "停止使用",
            destructive = false,
            onConfirm = {
                actions.unload()
                showUnloadConfirm = false
            },
        )
    }
}

@Composable
private fun SegmentedTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .iosGlassCard(shape = CircleShape, elevation = 0.dp)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { idx, title ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) SurfaceColor else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) TextPrimary else TextSoft,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PluginOverviewCard(
    enabledCount: Int,
    totalCount: Int,
    running: Boolean,
    engineError: String?,
    checkingUpdates: Boolean,
    detecting: Boolean,
    updateCount: Int,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onOpenStatus: () -> Unit,
    onPrimaryAction: () -> Unit,
    onDetectAll: () -> Unit,
    onReload: () -> Unit,
    onRefresh: () -> Unit,
    onUnload: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.page, vertical = AppSpacing.xs)
            .iosGlassCard(shape = RoundedCornerShape(22.dp), elevation = 0.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "$enabledCount",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    lineHeight = 28.sp,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "/$totalCount 已启用",
                    fontSize = 13.5.sp,
                    color = TextSoft,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stone100)
                    .clickable(onClick = onOpenStatus)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !engineError.isNullOrBlank() -> AccentRose
                                running -> AccentMint
                                enabledCount > 0 -> AccentMint
                                else -> AccentAmber
                            },
                        ),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        !engineError.isNullOrBlank() -> "运行异常"
                        running -> "运行正常"
                        enabledCount > 0 -> "已就绪，按需加载"
                        else -> "未启用插件"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val hasUpdates = updateCount > 0
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasUpdates) PrimaryBrown.copy(alpha = 0.12f) else SurfaceColor,
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (hasUpdates) PrimaryBrown.copy(alpha = 0.28f) else CardBorder,
                        shape = CircleShape,
                    )
                    .clickable(enabled = !checkingUpdates, onClick = onPrimaryAction)
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (checkingUpdates) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = PrimaryBrown,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "正在检测更新…",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSoft,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = if (hasUpdates) PrimaryBrown else TextPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (hasUpdates) "发现 $updateCount 个插件更新" else "检测插件更新",
                        fontSize = 13.5.sp,
                        fontWeight = if (hasUpdates) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (hasUpdates) PrimaryBrown else TextPrimary,
                    )
                }
            }

            Box {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceColor)
                        .border(0.8.dp, CardBorder, CircleShape)
                        .clickable { onMenuExpandedChange(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "更多操作",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                AppDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) },
                ) {
                    AppDropdownItem(
                        text = if (detecting) "正在检测可用性…" else "全部检测可用性",
                        enabled = !detecting,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = if (detecting) TextFaint else TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onDetectAll()
                        },
                    )
                    AppDropdownItem(
                        text = "重新加载引擎",
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onReload()
                        },
                    )
                    AppDropdownItem(
                        text = "刷新列表",
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onRefresh()
                        },
                    )
                    AppDropdownDivider()
                    AppDropdownItem(
                        text = "停止使用脚本",
                        danger = true,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = AccentRose,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onUnload()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginCard(
    plugin: SourcePlugin,
    probes: Map<String, SourceProbe>,
    isActive: Boolean,
    isRunning: Boolean,
    detecting: Boolean,
    checkingUpdates: Boolean,
    updateNotice: PluginUpdateNotice?,
    canReorder: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onActivate: () -> Unit,
    onToggleEnable: (Boolean) -> Unit,
    onPickPlatform: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCheckUpdate: () -> Unit,
    onUpdateByUrl: () -> Unit,
    onOpenUpdateNotice: (PluginUpdateNotice) -> Unit,
    onDetect: () -> Unit,
    onDelete: () -> Unit,
) {
    val platforms = remember(plugin.declaredSources) {
        plugin.declaredPlatforms
            .ifEmpty { SourcePlatform.builtins }
            .sortedBy { it.ordinal }
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val testedProbes = platforms.mapNotNull { probes[SourceProbe.pluginTarget(plugin.id, it)] }
        .filter { it.checkedAt > 0 || it.observedCount > 0 }
    val okCount = testedProbes.count { it.ok }
    val failCount = testedProbes.count { it.status == ProbeStatus.FAIL }
    val validLatencies = testedProbes.mapNotNull { probe ->
        when {
            probe.latencyMs > 0 -> probe.latencyMs
            probe.observedMs > 0 -> probe.observedMs
            else -> null
        }
    }
    val avgMs = validLatencies.takeIf { it.isNotEmpty() }?.average()
    val avgLabel = avgMs?.let { String.format(Locale.US, " · 平均 %.1fs", it / 1000.0) }.orEmpty()
    val cleanVer = plugin.version.trim().removePrefix("v").removePrefix("V")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .iosGlassCard(shape = RoundedCornerShape(22.dp), elevation = 0.dp)
            .padding(16.dp),
    ) {
        // ===== 卡片头部 =====
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(PrimaryBrown.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = PrimaryBrown,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = plugin.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (updateNotice != null) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AccentRose.copy(alpha = 0.12f))
                                .clickable { onOpenUpdateNotice(updateNotice) }
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "有更新",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentRose,
                            )
                        }
                    } else if (isRunning) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AccentMint),
                        )
                    } else if (isActive) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "优先",
                            fontSize = 10.sp,
                            color = PrimaryBrown,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                val targetNote = plugin.targetPlatform
                    .takeIf { it.isNotBlank() }
                    ?.let { SourcePlatform.of(it)?.let { p -> "仅 ${platformShortLabel(p)}" } }
                Text(
                    text = buildString {
                        append("LX 音源 · v$cleanVer")
                        if (plugin.author.isNotBlank()) {
                            append(" · ")
                            append(plugin.author)
                        }
                        if (!targetNote.isNullOrBlank()) {
                            append(" · ")
                            append(targetNote)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = TextSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(6.dp))

            // 头部检测按钮（紧凑圆形，对应参考图 3）
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PrimaryBrown.copy(alpha = 0.10f))
                    .clickable(enabled = !detecting, onClick = onDetect),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = "检测可用性",
                    tint = if (detecting) TextMuted else PrimaryBrown,
                    modifier = Modifier.size(17.dp),
                )
            }

            Spacer(Modifier.width(2.dp))

            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "更多",
                        tint = TextSoft,
                        modifier = Modifier.size(19.dp),
                    )
                }
                AppDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    AppDropdownItem(
                        text = "检测可用性",
                        enabled = !detecting,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = if (detecting) TextFaint else TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDetect()
                        },
                    )
                    AppDropdownItem(
                        text = when {
                            updateNotice != null -> "查看新版本"
                            checkingUpdates -> "检测更新中…"
                            else -> "检测更新"
                        },
                        selected = updateNotice != null,
                        enabled = !checkingUpdates || updateNotice != null,
                        leadingIcon = {
                            Icon(
                                if (updateNotice != null) Icons.Rounded.CloudDownload else Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = when {
                                    updateNotice != null -> PrimaryBrown
                                    checkingUpdates -> TextFaint
                                    else -> TextPrimary
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onCheckUpdate()
                        },
                    )
                    AppDropdownItem(
                        text = "通过链接更新",
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onUpdateByUrl()
                        },
                    )
                    AppDropdownItem(
                        text = "指定平台…",
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.FilterAlt,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onPickPlatform()
                        },
                    )
                    if (!isActive) {
                        AppDropdownItem(
                            text = "设为当前优先",
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onActivate()
                            },
                        )
                    }
                    if (canReorder) {
                        AppDropdownItem(
                            text = "上移",
                            enabled = canMoveUp,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = if (canMoveUp) TextPrimary else TextFaint,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onMoveUp()
                            },
                        )
                        AppDropdownItem(
                            text = "下移",
                            enabled = canMoveDown,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = if (canMoveDown) TextPrimary else TextFaint,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onMoveDown()
                            },
                        )
                    }
                    AppDropdownDivider()
                    AppDropdownItem(
                        text = "移除插件…",
                        danger = true,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = AccentRose,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }

            Spacer(Modifier.width(4.dp))
            Switch(
                checked = plugin.enable,
                onCheckedChange = onToggleEnable,
                colors = sourceSwitchColors(),
                modifier = Modifier.height(28.dp),
            )
        }

        // ===== 平台图标行（统一尺寸、无杂乱文字、不可用平台置灰） =====
        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            platforms.take(6).forEach { platform ->
                val probe = probes[SourceProbe.pluginTarget(plugin.id, platform)]
                val blockedByTarget = plugin.targetPlatform.isNotBlank() &&
                    plugin.targetPlatform != platform.code
                val failed = probe?.status == ProbeStatus.FAIL
                PlatformIconChip(
                    platform = platform,
                    dimmed = failed || blockedByTarget,
                    alpha = when {
                        blockedByTarget -> 0.28f
                        failed -> 0.48f
                        else -> 1f
                    },
                )
            }
        }

        // ===== 底部分隔线与状态摘要 =====
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(thickness = 0.6.dp, color = CardBorder.copy(alpha = 0.7f))
        Spacer(Modifier.height(11.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !detecting, onClick = onDetect),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (!plugin.enable) TextMuted else AccentMint),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (plugin.enable) "已启用" else "已停用",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
            )

            when {
                failCount > 0 -> {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = AccentRose,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$okCount 个可用，$failCount 个样本未通过$avgLabel",
                        fontSize = 12.sp,
                        color = TextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                okCount > 0 -> {
                    Text(
                        text = " · $okCount 个可用$avgLabel",
                        fontSize = 12.sp,
                        color = TextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                else -> {
                    Text(
                        text = " · ${platforms.size} 个平台",
                        fontSize = 12.sp,
                        color = TextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformIconChip(
    platform: SourcePlatform,
    dimmed: Boolean,
    alpha: Float = 1f,
) {
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    Image(
        painter = painterResource(id = platformIconRes(platform)),
        contentDescription = platform.label,
        modifier = Modifier
            .size(26.dp)
            .clip(if (platform == SourcePlatform.QQ) CircleShape else RoundedCornerShape(7.dp))
            .alpha(alpha),
        contentScale = ContentScale.Fit,
        colorFilter = if (dimmed) grayscaleFilter else null,
    )
}

@Composable
private fun PluginSettingsTab(
    plugins: List<SourcePlugin>,
    activeId: String?,
    enabledCount: Int,
    running: Boolean,
    engineError: String?,
    detecting: Boolean,
    checkingUpdates: Boolean,
    updateCount: Int,
    userPrefs: UserPrefs,
    actions: SourceActions,
    onPickPlatform: (SourcePlugin) -> Unit,
    onUnload: () -> Unit,
    onToast: (String) -> Unit,
) {
    val mode = when {
        userPrefs.sourceSmartSwitch -> "智能切换"
        userPrefs.sourceFailover -> "失败换源"
        else -> "仅当前源"
    }
    val modeDesc = when (mode) {
        "智能切换" -> "自动跳过检测失败或偏慢的音源，优先切到可用插件"
        "失败换源" -> "当前插件取链失败时，按顺序自动尝试其他已启用插件"
        else -> "仅使用当前优先插件，不自动尝试其他音源"
    }
    val activePlugin = plugins.firstOrNull { it.id == activeId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.page),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 运行状态卡片
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .iosGlassCard(shape = RoundedCornerShape(22.dp), elevation = 0.dp)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (engineError.isNullOrBlank()) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = if (engineError.isNullOrBlank()) AccentMint else AccentRose,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !engineError.isNullOrBlank() -> "沙箱运行异常"
                            running -> "沙箱引擎运行正常"
                            enabledCount > 0 -> "已就绪，播放时按需加载"
                            else -> "未加载音源脚本"
                        },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (engineError.isNullOrBlank()) TextPrimary else AccentRose,
                    )
                    if (!engineError.isNullOrBlank()) {
                        Text(engineError, fontSize = 11.5.sp, color = AccentRose, maxLines = 2)
                    } else if (activePlugin != null) {
                        Text("当前优先：${activePlugin.name}", fontSize = 11.5.sp, color = TextSoft)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth()) {
                StatusStat("已启用", enabledCount, Modifier.weight(1f))
                StatusStat("已加载", if (running) 1 else 0, Modifier.weight(1f))
                StatusStat("已停用", plugins.count { !it.enable }, Modifier.weight(1f))
                StatusStat("异常", if (engineError.isNullOrBlank()) 0 else 1, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(PrimaryBrown.copy(alpha = 0.10f))
                        .clickable { actions.reload() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("重新加载", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryBrown)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(AccentRose.copy(alpha = 0.10f))
                        .clickable(onClick = onUnload),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("停止脚本", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AccentRose)
                }
            }
        }

        // 音源取链策略卡片
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .iosGlassCard(shape = RoundedCornerShape(22.dp), elevation = 0.dp),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = PrimaryBrown, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("取链策略", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("仅当前源", "失败换源", "智能切换").forEach { option ->
                        ModeChip(
                            text = option,
                            selected = option == mode,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                actions.setSourceFailover(option != "仅当前源")
                                actions.setSourceSmartSwitch(option == "智能切换")
                            },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(modeDesc, fontSize = 11.5.sp, color = TextSoft, lineHeight = 16.sp)
            }
            HorizontalDivider(color = CardBorder.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { actions.setSourceFastest(!userPrefs.sourceFastest) }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = AccentMint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("速度优先调度", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("结合检测与实测耗时，优先选用更快的插件", fontSize = 11.5.sp, color = TextSoft)
                }
                Switch(
                    checked = userPrefs.sourceFastest,
                    onCheckedChange = { actions.setSourceFastest(it) },
                    colors = sourceSwitchColors(),
                )
            }
            HorizontalDivider(color = CardBorder.copy(alpha = 0.7f))
            SettingRow(
                icon = Icons.Filled.FilterAlt,
                title = "指定平台插件",
                value = activePlugin?.targetLabel ?: "自动选择",
                onClick = {
                    val plugin = activePlugin
                    if (plugin == null) {
                        onToast("请先在扩展插件页导入或启用插件")
                    } else {
                        onPickPlatform(plugin)
                    }
                },
            )
        }

        // 检测与维护卡片
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .iosGlassCard(shape = RoundedCornerShape(22.dp), elevation = 0.dp),
        ) {
            SettingRow(
                icon = Icons.Rounded.CloudDownload,
                title = "检测插件更新",
                value = when {
                    checkingUpdates -> "检测中…"
                    updateCount > 0 -> "$updateCount 个可更新"
                    else -> "立即检查"
                },
                onClick = {
                    if (updateCount > 0) actions.openUpdateCenter() else actions.checkAllUpdates()
                },
            )
            HorizontalDivider(color = CardBorder.copy(alpha = 0.7f))
            SettingRow(
                icon = Icons.Rounded.Tune,
                title = "全部可用性检测",
                value = if (detecting) "检测中…" else "开始检测",
                onClick = { if (!detecting) actions.detectAll() },
            )
        }
    }
}

/**
 * 多插件更新列表弹窗（参考图 1）：居中圆角浮层卡片 + 列表项点击进入更新说明。
 */
@Composable
private fun PluginUpdatesListDialog(
    updates: List<PluginUpdateNotice>,
    onSelectNotice: (PluginUpdateNotice) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(28.dp),
            color = SurfaceColor,
            shadowElevation = 18.dp,
            border = androidx.compose.foundation.BorderStroke(0.8.dp, CardBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${updates.size} 个插件有更新",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Stone100)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "关闭",
                            tint = TextMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    updates.forEach { notice ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectNotice(notice) }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Stone100),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = notice.pluginName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (notice.hasVersionDiff) {
                                        "v${notice.cleanCurrentVersion} → v${notice.cleanLatestVersion} · 查看更新说明"
                                    } else {
                                        "查看更新说明"
                                    },
                                    fontSize = 12.sp,
                                    color = TextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(PrimaryBrown)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "稍后再说",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * 单个插件新版本弹窗（参考图 2）：标题 + 插件名 + 版本变化 + 更新说明 + 双胶囊按钮。
 */
@Composable
private fun PluginUpdateDetailDialog(
    notice: PluginUpdateNotice,
    isUpdating: Boolean,
    progressStage: String,
    onUpdateNow: () -> Unit,
    onOpenBrowser: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isUpdating,
            dismissOnClickOutside = !isUpdating,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(28.dp),
            color = SurfaceColor,
            shadowElevation = 18.dp,
            border = androidx.compose.foundation.BorderStroke(0.8.dp, CardBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "发现插件新版本",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = notice.pluginName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )

                if (notice.hasVersionDiff) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PrimaryBrown.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "v${notice.cleanCurrentVersion}  →  v${notice.cleanLatestVersion}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBrown,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = notice.changelog.ifBlank { "发现可用更新，建议升级以获得最新修复与音源支持。" },
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = TextMuted,
                    )
                }

                Spacer(Modifier.height(22.dp))

                // 主操作胶囊按钮：立即更新
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (notice.hasActionableUrl) PrimaryBrown else Stone200,
                        )
                        .clickable(enabled = !isUpdating && notice.hasActionableUrl, onClick = onUpdateNow),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = progressStage.ifBlank { "正在更新…" },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    } else {
                        Text(
                            text = if (notice.hasActionableUrl) "立即更新" else "暂无下载地址",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (notice.hasActionableUrl) Color.White else TextMuted,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 次操作胶囊按钮：稍后再说
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(Stone100)
                        .border(0.8.dp, CardBorder, CircleShape)
                        .clickable(enabled = !isUpdating, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "稍后再说",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isUpdating) TextFaint else TextPrimary,
                    )
                }

                if (!isUpdating &&
                    notice.updatePageUrl.isNotBlank() &&
                    !PluginUpdater.isDirectJsUrl(notice.updatePageUrl)
                ) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "在浏览器中打开下载页",
                        fontSize = 12.sp,
                        color = TextSoft,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onOpenBrowser(notice.updatePageUrl) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private fun platformIconRes(platform: SourcePlatform): Int = when (platform) {
    SourcePlatform.NETEASE -> R.drawable.ic_netease_music
    SourcePlatform.QQ -> R.drawable.ic_qq_music
    SourcePlatform.KUGOU -> R.drawable.ic_kugou_music
    SourcePlatform.KUWO -> R.drawable.ic_kuwo_music
    SourcePlatform.MIGU -> R.drawable.ic_migu_music
}

private fun platformShortLabel(platform: SourcePlatform): String = when (platform) {
    SourcePlatform.NETEASE -> "网易云"
    SourcePlatform.QQ -> "QQ"
    SourcePlatform.KUGOU -> "酷狗"
    SourcePlatform.KUWO -> "酷我"
    SourcePlatform.MIGU -> "咪咕"
}

@Composable
private fun QualityGroupCard(group: PlatformQualityGroup) {
    val passed = group.qualities.count { it.status == ProbeStatus.OK || it.status == ProbeStatus.SLOW }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceColor)
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(AppSpacing.xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = platformIconRes(group.platform)),
                contentDescription = group.platform.label,
                modifier = Modifier
                    .size(20.dp)
                    .clip(if (group.platform == SourcePlatform.QQ) CircleShape else RoundedCornerShape(5.dp)),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = group.platform.label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text("已通过 $passed 档", fontSize = 10.5.sp, color = TextSoft)
        }
        Spacer(Modifier.height(AppSpacing.sm))
        group.qualities.forEach { quality ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(quality.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(quality.latencyLabel, fontSize = 10.sp, color = TextSoft)
                        if (quality.sizeLabel.isNotBlank()) {
                            Text(" · ", fontSize = 10.sp, color = TextMuted)
                            Text(quality.sizeLabel, fontSize = 10.sp, color = TextSoft)
                        }
                    }
                    if (quality.status != ProbeStatus.OK && quality.detail.isNotBlank()) {
                        Text(
                            text = quality.detail.take(36),
                            fontSize = 9.5.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                QualityStatusPill(quality.status)
            }
        }
    }
}

@Composable
private fun QualityStatusPill(status: ProbeStatus) {
    val (label, color) = when (status) {
        ProbeStatus.OK -> "通过" to AccentMint
        ProbeStatus.SLOW -> "偏慢" to AccentAmber
        ProbeStatus.FAIL -> "未通过" to AccentRose
        ProbeStatus.UNTESTABLE -> "无法检测" to TextSoft
        ProbeStatus.UNKNOWN -> "未检测" to TextMuted
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (status == ProbeStatus.OK) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        } else {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        }
        Spacer(Modifier.width(AppSpacing.xxs))
        Text(label, fontSize = 10.5.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String? = null, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, fontSize = 11.5.sp, color = TextSoft, lineHeight = 16.sp)
            }
        }
        IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "关闭", tint = TextSoft, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ImportTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Stone100)
            .clickable(onClick = onClick)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PrimaryBrown.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryBrown, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(subtitle, fontSize = 10.sp, color = TextSoft)
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = TextSoft, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(value, fontSize = 12.sp, color = TextSoft)
        Spacer(Modifier.width(AppSpacing.xxs))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ModeChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) PrimaryBrown.copy(alpha = 0.12f) else Stone100)
            .border(
                width = 0.8.dp,
                color = if (selected) PrimaryBrown.copy(alpha = 0.30f) else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) PrimaryBrown else TextSoft,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetectChoiceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Stone100)
            .clickable(onClick = onClick)
            .padding(horizontal = AppSpacing.xl, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(subtitle, fontSize = 10.5.sp, color = TextSoft)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun StatusStat(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.5.sp, color = TextSoft)
    }
}

@Composable
private fun sourceSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = PrimaryBrown,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = Stone200,
    uncheckedBorderColor = Color.Transparent,
)

@Composable
private fun PlatformPickerRow(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Stone100)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SourceController.platformOptions.forEach { (code, label) ->
            val isSelected = code == selected
            val text = if (code.isEmpty()) "全平台" else label.replace("音乐", "").trim()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) SurfaceColor else Color.Transparent)
                    .clickable { onSelect(code) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = text,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) PrimaryBrown else TextSoft,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlatformOptionsList(selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        SourceController.platformOptions.forEach { (code, label) ->
            val isSelected = code == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Stone100 else Color.Transparent)
                    .clickable { onSelect(code) }
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) PrimaryBrown else TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Text("当前", fontSize = 10.sp, color = PrimaryBrown, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun pluginSpeed(plugin: SourcePlugin, probes: Map<String, SourceProbe>): Long {
    val values = plugin.declaredPlatforms.ifEmpty { SourcePlatform.builtins }
        .mapNotNull { probes[SourceProbe.pluginTarget(plugin.id, it)] }
        .map { it.speedScoreMs }
    return if (values.isEmpty()) SourceProbe.UNKNOWN_LATENCY_MS else values.average().toLong()
}
