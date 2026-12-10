package com.aesthetic.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesthetic.music.data.settings.QualityLevel
import com.aesthetic.music.data.settings.ThemeMode
import com.aesthetic.music.data.settings.UserPrefs
import com.aesthetic.music.ui.theme.Stone200
import com.aesthetic.music.ui.theme.TextMuted
import com.aesthetic.music.ui.theme.TextPrimary
import com.aesthetic.music.ui.theme.TextSoft

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "跟随系统"
        ThemeMode.LIGHT -> "浅色"
        ThemeMode.DARK -> "深色"
    }

enum class SettingsPage {
    APPEARANCE, QUALITY, PLAYBACK, LYRICS, DOWNLOAD, CACHE, EQUALIZER
}

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    quality: QualityLevel,
    userPrefs: UserPrefs = UserPrefs(),
    onBack: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit = {},
    onCheckUpdate: (onResult: (String) -> Unit) -> Unit,
    isCheckingUpdate: Boolean = false,
) {
    var updateStatus by remember { mutableStateOf("检查新版本") }

    SettingsPageScaffold(title = "设置", onBack = onBack) {
        SettingsSection(title = "播放与声音") {
            SettingRow(
                icon = Icons.Filled.PlayCircle,
                iconTint = Color(0xFF2563EB),
                label = "播放设置",
                subtitle = buildString {
                    append(if (userPrefs.preloadNext) "预加载下一首" else "不预加载")
                    if (userPrefs.crossFade) append(" · 淡入淡出")
                    if (userPrefs.mixWithOthers) append(" · 混合播放")
                },
                onClick = { onOpenPage(SettingsPage.PLAYBACK) },
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Filled.MusicNote,
                iconTint = Color(0xFFF59E0B),
                label = "音质选择",
                subtitle = quality.label,
                onClick = { onOpenPage(SettingsPage.QUALITY) },
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Filled.GraphicEq,
                iconTint = Color(0xFF10B981),
                label = "均衡器",
                subtitle = "10 段均衡器与频响预设",
                onClick = { onOpenPage(SettingsPage.EQUALIZER) },
            )
        }

        SettingsGap()

        SettingsSection(title = "界面与歌词") {
            SettingRow(
                icon = Icons.Filled.Palette,
                iconTint = Color(0xFFF97316),
                label = "主题与外观",
                subtitle = "${themeMode.label} · 状态栏${userPrefs.statusBarMode.label}",
                onClick = { onOpenPage(SettingsPage.APPEARANCE) },
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Filled.Subtitles,
                iconTint = Color(0xFF10B981),
                label = "歌词显示",
                subtitle = buildString {
                    append(if (userPrefs.lyricTranslation) "翻译歌词" else "不显示翻译")
                    append(if (userPrefs.lyricOnline) " · 在线" else " · 离线")
                    if (userPrefs.lyricLocal) append(" · 本地优先")
                },
                onClick = { onOpenPage(SettingsPage.LYRICS) },
            )
        }

        SettingsGap()

        SettingsSection(title = "下载与存储") {
            SettingRow(
                icon = Icons.Filled.CloudDownload,
                iconTint = Color(0xFF0EA5E9),
                label = "下载设置",
                subtitle = buildString {
                    append(if (userPrefs.downloadWhilePlaying) "边听边下" else "不自动缓存")
                    if (userPrefs.downloadWifiOnly) append(" · 仅 WiFi")
                },
                onClick = { onOpenPage(SettingsPage.DOWNLOAD) },
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Filled.Storage,
                iconTint = Color(0xFF7C3AED),
                label = "缓存管理",
                subtitle = "音频、图片与临时文件",
                onClick = { onOpenPage(SettingsPage.CACHE) },
            )
        }

        SettingsGap()

        SettingsSection(title = "关于软件") {
            SettingRow(
                icon = Icons.Filled.SystemUpdate,
                iconTint = Color(0xFFE11D48),
                label = "检查更新",
                subtitle = if (isCheckingUpdate) "检查中…" else updateStatus,
                onClick = {
                    if (isCheckingUpdate) return@SettingRow
                    updateStatus = "检查中…"
                    onCheckUpdate { result -> updateStatus = result }
                },
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Filled.Info,
                iconTint = Color(0xFF64748B),
                label = "当前版本",
                subtitle = "v${com.aesthetic.music.BuildConfig.VERSION_NAME}",
                showArrow = false,
                onClick = {},
            )
            SettingDivider()
            SettingRow(
                icon = Icons.Filled.TextFields,
                iconTint = Color(0xFF64748B),
                label = "字体",
                subtitle = "MiSans",
                showArrow = false,
                onClick = {},
            )
        }
    }
}

@Composable
private fun SettingDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 56.dp, end = 18.dp)
            .height(0.5.dp)
            .background(Stone200.copy(alpha = 0.55f)),
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    subtitle: String? = null,
    showArrow: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = showArrow, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(15.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextMuted,
                )
            }
        }
        if (showArrow) {
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextSoft, modifier = Modifier.size(18.dp))
        }
    }
}
