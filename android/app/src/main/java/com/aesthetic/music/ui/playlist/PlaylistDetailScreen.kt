package com.aesthetic.music.ui.playlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aesthetic.music.data.api.PlaylistItem
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.ui.components.AppBottomSheet
import com.aesthetic.music.ui.components.AppDialog
import com.aesthetic.music.ui.components.ErrorBox
import com.aesthetic.music.ui.components.LiquidGlassButton
import com.aesthetic.music.ui.components.LiquidGlassButtonStyle
import com.aesthetic.music.ui.components.LiquidGhostButton
import com.aesthetic.music.ui.components.PlatformTag
import com.aesthetic.music.ui.components.PlayingBars
import com.aesthetic.music.ui.components.PlaylistCoverImage
import com.aesthetic.music.ui.components.SongCover
import com.aesthetic.music.ui.components.formatPlayCountText
import com.aesthetic.music.ui.components.rememberDominantColors
import com.aesthetic.music.ui.components.BottomContentSpacer
import com.aesthetic.music.ui.theme.MiSans
import com.aesthetic.music.ui.theme.PrimaryBrown
import com.aesthetic.music.ui.theme.Rose
import com.aesthetic.music.ui.theme.Stone100
import com.aesthetic.music.ui.theme.Stone200
import com.aesthetic.music.ui.theme.Surface
import com.aesthetic.music.ui.theme.TextMuted
import com.aesthetic.music.ui.theme.TextPrimary
import com.aesthetic.music.ui.theme.TextSoft
import com.aesthetic.music.ui.theme.AppSpacing
import com.aesthetic.music.ui.theme.AppColors

enum class PlaylistSortOrder(val label: String) {
    DEFAULT("默认排序"),
    TITLE("按歌曲名 (A-Z)"),
    ARTIST("按歌手名 (A-Z)"),
}

private fun forceDarkColor(color: Color, targetLightness: Float = 0.12f): Color {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)

    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)

    if (max - min < 0.01f) {
        val l = targetLightness
        return Color(l, l, l, 1f)
    }

    val d = max - min

    val h = when (max) {
        r -> ((g - b) / d + if (g < b) 6f else 0f) / 6f
        g -> ((b - r) / d + 2f) / 6f
        else -> ((r - g) / d + 4f) / 6f
    }

    val l_original = (max + min) / 2f
    val s_original = if (l_original > 0.5f) {
        d / (2f - max - min)
    } else if (l_original > 0f) {
        d / (max + min)
    } else {
        0f
    }

    val s = s_original.coerceIn(0f, 0.6f)
    val l = targetLightness

    fun hue2rgb(p: Float, q: Float, t: Float): Float {
        var tt = t
        if (tt < 0) tt += 1
        if (tt > 1) tt -= 1
        if (tt < 1f/6f) return p + (q - p) * 6f * tt
        if (tt < 1f/2f) return q
        if (tt < 2f/3f) return p + (q - p) * (2f/3f - tt) * 6f
        return p
    }

    val q = if (l < 0.5f) l * (1 + s) else l + s - l * s
    val p = 2 * l - q

    return Color(
        red = hue2rgb(p, q, h + 1f/3f).coerceIn(0f, 1f),
        green = hue2rgb(p, q, h).coerceIn(0f, 1f),
        blue = hue2rgb(p, q, h - 1f/3f).coerceIn(0f, 1f),
        alpha = 1f
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistItem,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    isFavorite: Boolean,
    currentSong: Song?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onToggleFavoritePlaylist: () -> Unit,
    onMoreSong: (Song) -> Unit,
    onBackgroundColorChange: (Color?, Boolean) -> Unit = { _, _ -> },
) {

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val dominantColors = rememberDominantColors(
        url = playlist.coverUrl ?: songs.firstOrNull()?.artwork,
        defaultAccent = PrimaryBrown
    )

    LaunchedEffect(dominantColors) {
        android.util.Log.d("PlaylistDetail", "bgStart original: ${dominantColors.bgStart}")
        android.util.Log.d("PlaylistDetail", "bgEnd original: ${dominantColors.bgEnd}")
        android.util.Log.d("PlaylistDetail", "buttonColor original: ${dominantColors.buttonColor}")
    }

    val baseDarkBg = remember(dominantColors.bgEnd) {
        forceDarkColor(dominantColors.bgEnd, targetLightness = 0.12f)
    }

    LaunchedEffect(baseDarkBg) {
        onBackgroundColorChange(baseDarkBg, true)
    }

    DisposableEffect(Unit) {
        onDispose {
            onBackgroundColorChange(null, false)
        }
    }

    val accentColor = remember(dominantColors.buttonColor) {
        forceDarkColor(dominantColors.buttonColor, targetLightness = 0.3f)
    }

    LaunchedEffect(baseDarkBg) {
        android.util.Log.d("PlaylistDetail", "baseDarkBg after darken: $baseDarkBg")
    }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(PlaylistSortOrder.DEFAULT) }
    var showSortDialog by remember { mutableStateOf(false) }

    val displaySongs = remember(songs, searchQuery, sortOrder) {
        var list = songs
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.title.lowercase().contains(q) ||
                        it.artist.lowercase().contains(q) ||
                        it.album.lowercase().contains(q)
            }
        }
        when (sortOrder) {
            PlaylistSortOrder.DEFAULT -> list
            PlaylistSortOrder.TITLE -> list.sortedBy { it.title.lowercase() }
            PlaylistSortOrder.ARTIST -> list.sortedBy { it.artist.lowercase() }
        }
    }

    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = BottomContentSpacer
            )
        ) {
            // 沉浸式全幅封面头图（参考图样式：无悬浮小方框，底部平滑渐变压暗 + 毛玻璃操作栏）
            item(key = "playlist_header_info") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(baseDarkBg),
                ) {
                    val coverUrl = playlist.coverUrl ?: songs.firstOrNull()?.artwork
                    if (!coverUrl.isNullOrBlank()) {
                        PlaylistCoverImage(
                            model = coverUrl,
                            modifier = Modifier.fillMaxSize(),
                            corner = 0.dp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.40f),
                                    0.38f to Color.Black.copy(alpha = 0.14f),
                                    0.72f to baseDarkBg.copy(alpha = 0.80f),
                                    1.0f to baseDarkBg.copy(alpha = 0.96f),
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
                    ) {
                        Text(
                            text = playlist.name.ifBlank { "精选歌单" },
                            style = TextStyle(
                                fontFamily = MiSans,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                lineHeight = 31.sp,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        val metaLine = buildString {
                            val plat = when (playlist.platform?.lowercase()) {
                                "netease", "wy" -> "网易云"
                                "qq", "tx" -> "QQ音乐"
                                "kugou", "kg" -> "酷狗"
                                "kuwo", "kw" -> "酷我"
                                "migu", "mg" -> "咪咕"
                                else -> playlist.platform.orEmpty()
                            }
                            if (plat.isNotBlank()) append("• $plat  ")
                            append("${playlist.trackCount ?: songs.size} 首")
                            if (playlist.playCount != null && playlist.playCount > 0) {
                                append(" · ${formatPlayCountText(playlist.playCount)} 播放")
                            }
                        }
                        Text(
                            text = metaLine,
                            style = TextStyle(
                                fontFamily = MiSans,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.78f),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable {
                                        if (displaySongs.isNotEmpty()) onPlayAll(displaySongs)
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "播放全部",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (displaySongs.isNotEmpty()) onPlayAll(displaySongs.shuffled())
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = "随机播放",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .clickable(onClick = onToggleFavoritePlaylist),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "收藏",
                                    tint = if (isFavorite) Rose else Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    // 底部圆角过渡帽，衔接下方干净的曲目列表
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(sheetShape)
                            .background(Surface),
                    )
                }
            }

            // 曲目列表工具栏（排序 + 搜索）
            item(key = "playlist_songs_toolbar") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Surface)
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "曲目",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${displaySongs.size} 首",
                            color = TextSoft,
                            fontSize = 12.5.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { showSortDialog = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapVert,
                                contentDescription = "排序",
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    isSearchExpanded = !isSearchExpanded
                                    if (!isSearchExpanded) searchQuery = ""
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "搜索",
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isSearchExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(modifier = Modifier.padding(bottom = 12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Stone100)
                                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(AppSpacing.sm))
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontFamily = MiSans, fontSize = 13.sp, color = TextPrimary),
                                    cursorBrush = SolidColor(PrimaryBrown),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "搜索歌单内歌曲、歌手…",
                                                style = TextStyle(fontFamily = MiSans, fontSize = 13.sp, color = TextSoft),
                                            )
                                        }
                                        inner()
                                    },
                                )
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "清空",
                                        tint = TextMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { searchQuery = "" },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading && songs.isEmpty()) {
                item(key = "loading_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "正在加载歌曲列表…",
                            style = TextStyle(fontFamily = MiSans, fontSize = 14.sp, color = TextMuted),
                        )
                    }
                }
            } else if (!error.isNullOrBlank() && songs.isEmpty()) {
                item(key = "error_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ErrorBox(message = error, onRetry = onRetry)
                    }
                }
            } else if (displaySongs.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 60.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) "未搜索到相关歌曲" else "暂无歌曲",
                            style = TextStyle(fontFamily = MiSans, fontSize = 14.sp, color = TextMuted),
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = displaySongs,
                    key = { i, s -> "$i:${s.platform}:${s.id}" },
                ) { index, song ->
                    val isCurrent = song.id == currentSong?.id && song.platform == currentSong?.platform
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface)
                            .padding(horizontal = 8.dp),
                    ) {
                        com.aesthetic.music.ui.components.SongRow(
                            song = song,
                            isPlaying = isCurrent,
                            showPlatformTag = true,
                            onPlay = { onPlaySong(song, displaySongs) },
                            actions = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { onMoreSong(song) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreHoriz,
                                        contentDescription = "更多操作",
                                        tint = TextMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        )
                        if (index != displaySongs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = Stone200.copy(alpha = 0.55f),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarPadding + AppSpacing.xs, start = AppSpacing.xxl, end = AppSpacing.xxl),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.30f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }

    if (showSortDialog) {
        AppDialog(
            onDismissRequest = { showSortDialog = false },
            title = "歌单排序",
            confirmText = null,
            cancelText = "取消",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)) {
                PlaylistSortOrder.entries.forEach { option ->
                    val selected = sortOrder == option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) PrimaryBrown.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable {
                                sortOrder = option
                                showSortDialog = false
                            }
                            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) PrimaryBrown else TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = PrimaryBrown,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun PlaylistSongRow(
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val activeTitleColor = AppColors.sky
    val titleColor = if (isCurrent) activeTitleColor else Color.White
    val rowBg = if (isCurrent) AppColors.activeRowBgDark else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = AppSpacing.page, vertical = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongCover(
            url = song.artwork,
            modifier = Modifier.size(48.dp),
            corner = 10.dp
        )

        Spacer(Modifier.width(AppSpacing.lg))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = TextStyle(fontFamily = MiSans, 
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!song.platform.isNullOrBlank()) {
                    PlatformTag(song.platform)
                    Spacer(Modifier.width(5.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppColors.crimson.copy(alpha = 0.25f))
                        .border(0.5.dp, AppColors.crimson.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = "SQ",
                        style = TextStyle(fontFamily = MiSans, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AppColors.coral)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = song.subtitleText,
                    style = TextStyle(fontFamily = MiSans, 
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isCurrent) {
            PlayingBars(
                isPlaying = true,
                color = activeTitleColor,
                modifier = Modifier.height(13.dp).padding(horizontal = AppSpacing.xs),
            )
        }

        Spacer(Modifier.width(AppSpacing.xxs))

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.MoreHoriz,
                contentDescription = "更多操作",
                tint = Color.White.copy(alpha = 0.70f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
