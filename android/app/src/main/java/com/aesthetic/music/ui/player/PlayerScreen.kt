package com.aesthetic.music.ui.player

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.data.settings.BackgroundBlurMode
import com.aesthetic.music.data.settings.LyricBlurMode
import com.aesthetic.music.data.settings.LyricFontSize
import com.aesthetic.music.data.settings.PlayerTheme
import com.aesthetic.music.data.settings.QualityLevel
import com.aesthetic.music.player.AudioRealtimeSpec
import com.aesthetic.music.player.LyricLine
import com.aesthetic.music.player.PlaybackProgress
import com.aesthetic.music.player.PlayerState
import com.aesthetic.music.player.currentLyricIndex
import com.aesthetic.music.ui.components.KeepScreenOn
import com.aesthetic.music.ui.components.rememberDominantColors
import com.aesthetic.music.ui.player.lyrics.MelosLyricsView
import com.aesthetic.music.ui.theme.Rose
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(
    state: PlayerState,
    progressFlow: StateFlow<PlaybackProgress>,
    isFavorite: (Song) -> Boolean,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekToLyric: (LyricLine) -> Unit,
    onTogglePlayMode: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (from: Int, to: Int) -> Unit,
    onClearQueue: () -> Unit,
    onEnsureLyrics: () -> Unit,
    onReloadLyrics: () -> Unit,
    currentQuality: QualityLevel,
    onQualityChange: (QualityLevel) -> Unit,
    currentPlayerTheme: PlayerTheme,
    onPlayerThemeChange: (PlayerTheme) -> Unit,
    currentLyricFontSize: LyricFontSize,
    onLyricFontSizeChange: (LyricFontSize) -> Unit,
    currentLyricBlurMode: LyricBlurMode,
    onLyricBlurModeChange: (LyricBlurMode) -> Unit,
    currentBgBlurMode: BackgroundBlurMode,
    onBgBlurModeChange: (BackgroundBlurMode) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onArtistClick: ((Song) -> Unit)? = null,
    onAlbumClick: ((albumName: String, artistName: String, platform: String) -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    hazeState: HazeState? = null,
) {
    val song = state.currentSong
    val scope = rememberCoroutineScope()
    val animatedPositionState = remember { mutableLongStateOf(0L) }

    LaunchedEffect(song?.platform, song?.id) {
        if (song != null) onEnsureLyrics()
    }

    LaunchedEffect(progressFlow, state.isPlaying, state.speed) {
        progressFlow.collectLatest { progress ->
            animatedPositionState.longValue = progress.positionMs
            if (state.isPlaying) {
                val baseWallTime = SystemClock.elapsedRealtime()
                val basePos = progress.positionMs
                val maxPos = progress.durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
                while (isActive) {
                    awaitFrame()
                    val elapsed = ((SystemClock.elapsedRealtime() - baseWallTime) * state.speed).toLong()
                    animatedPositionState.longValue = (basePos + elapsed).coerceAtMost(maxPos)
                }
            }
        }
    }

    // 动态提取当前歌曲封面主色调，平滑过渡，不再死黑
    val dominant = rememberDominantColors(
        url = song?.artwork,
        defaultAccent = Color(0xFF1D3B56),
    )
    val bgTop by animateColorAsState(
        targetValue = lerp(dominant.bgStart, Color(0xFF0E1B2B), 0.28f),
        animationSpec = tween(550),
        label = "playerBgTop",
    )
    val bgBottom by animateColorAsState(
        targetValue = lerp(dominant.bgEnd, Color(0xFF08101C), 0.45f),
        animationSpec = tween(550),
        label = "playerBgBottom",
    )
    val sheetBgColor by animateColorAsState(
        targetValue = lerp(dominant.bgEnd, Color(0xFF0B1626), 0.36f),
        animationSpec = tween(550),
        label = "playerSheetBg",
    )

    var showLyric by remember { mutableStateOf(true) }
    KeepScreenOn(enabled = true)

    var showQueueSheet by remember { mutableStateOf(false) }
    var showControlCenterSheet by remember { mutableStateOf(false) }
    var showAudioDetailSheet by remember { mutableStateOf(false) }
    var showCommentSheet by remember { mutableStateOf(false) }

    // 3 屏极简横滑：0 = 歌曲详情与技术规格，1 = 主播放页（默认），2 = 沉浸全屏歌词
    val pagerState = rememberPagerState(initialPage = 1) { 3 }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { page ->
            when (page) {
                0 -> PlayerAudioSpecPage(
                    song = song,
                    audioSpec = state.audioSpec,
                    modifier = Modifier.fillMaxSize(),
                )
                1 -> PlayerMainApplePage(
                    state = state,
                    song = song,
                    bgTop = bgTop,
                    bgBottom = bgBottom,
                    progressFlow = progressFlow,
                    animatedPositionState = animatedPositionState,
                    isFav = song != null && isFavorite(song),
                    lyricFontSizeSp = currentLyricFontSize.spSize,
                    onClose = onClose,
                    onToggle = onToggle,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onSeek = onSeek,
                    onReloadLyrics = onReloadLyrics,
                    onToggleFavorite = { song?.let(onToggleFavorite) },
                    onArtistClick = { song?.let { onArtistClick?.invoke(it) } },
                    onAlbumClick = {
                        if (song != null && song.album.isNotBlank()) {
                            onAlbumClick?.invoke(song.album, song.artist, song.platform)
                        }
                    },
                    onOpenControlCenter = { showControlCenterSheet = true },
                    onOpenQueue = { showQueueSheet = true },
                    onOpenAudioSpec = { scope.launch { pagerState.animateScrollToPage(0) } },
                    onOpenFullLyrics = { scope.launch { pagerState.animateScrollToPage(2) } },
                    onOpenComments = if (song != null && song.platform != "migu") {
                        { showCommentSheet = true }
                    } else null,
                )
                2 -> PlayerFullLyricsPage(
                    state = state,
                    song = song,
                    animatedPositionState = animatedPositionState,
                    lyricFontSizeSp = currentLyricFontSize.spSize,
                    onSeek = onSeek,
                    onReloadLyrics = onReloadLyrics,
                    onBackToMain = { scope.launch { pagerState.animateScrollToPage(1) } },
                )
            }
        }
    }

    if (song != null && showCommentSheet) {
        CommentSheet(
            songTitle = song.title,
            platform = song.platform,
            songId = song.id,
            onDismiss = { showCommentSheet = false },
        )
    }

    if (showQueueSheet) {
        PlayerQueueSheet(
            queue = state.queue,
            currentIndex = state.currentIndex,
            isFavorite = isFavorite,
            onDismiss = { showQueueSheet = false },
            onPlayIndex = { index ->
                onPlayQueueItem(index)
                showQueueSheet = false
            },
            onRemoveIndex = onRemoveFromQueue,
            onMove = onMoveQueueItem,
            onClear = {
                onClearQueue()
                showQueueSheet = false
            },
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = { s -> onAddToPlaylist?.invoke(s) },
            accentBgColor = sheetBgColor,
        )
    }

    if (showControlCenterSheet) {
        PlayerControlCenterSheet(
            onDismissRequest = { showControlCenterSheet = false },
            song = song,
            showLyric = showLyric,
            onToggleLyric = {
                showLyric = !showLyric
                scope.launch { pagerState.animateScrollToPage(if (pagerState.currentPage == 2) 1 else 2) }
            },
            currentSpeed = state.speed,
            onSpeedChange = onSpeedChange,
            sleepRemainingMs = state.sleepRemainingMs,
            onSleepTimer = onSleepTimer,
            onCancelSleepTimer = onCancelSleepTimer,
            currentTheme = currentPlayerTheme,
            onThemeSelect = onPlayerThemeChange,
            playMode = state.playMode,
            onTogglePlayMode = onTogglePlayMode,
            onDownload = {
                onDownload?.invoke()
                showControlCenterSheet = false
            },
            onAddToPlaylist = {
                song?.let { onAddToPlaylist?.invoke(it) }
                showControlCenterSheet = false
            },
            onOpenComments = if (song != null && song.platform != "migu") {
                { showCommentSheet = true }
            } else null,
            currentQuality = currentQuality,
            onQualityChange = onQualityChange,
            currentLyricFontSize = currentLyricFontSize,
            onLyricFontSizeChange = onLyricFontSizeChange,
            currentLyricBlurMode = currentLyricBlurMode,
            onLyricBlurModeChange = onLyricBlurModeChange,
            currentBgBlurMode = currentBgBlurMode,
            onBgBlurModeChange = onBgBlurModeChange,
            hazeState = hazeState,
            accentBgColor = sheetBgColor,
        )
    }

    if (showAudioDetailSheet) {
        SongAudioDetailSheet(
            onDismissRequest = { showAudioDetailSheet = false },
            song = song,
            audioSpec = state.audioSpec,
            lyricSpec = state.lyricSpec,
            hazeState = hazeState,
            accentBgColor = sheetBgColor,
        )
    }
}

@Composable
private fun PlayerMainApplePage(
    state: PlayerState,
    song: Song?,
    bgTop: Color,
    bgBottom: Color,
    progressFlow: StateFlow<PlaybackProgress>,
    animatedPositionState: androidx.compose.runtime.MutableLongState,
    isFav: Boolean,
    lyricFontSizeSp: Int,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onReloadLyrics: () -> Unit,
    onToggleFavorite: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioSpec: () -> Unit,
    onOpenFullLyrics: () -> Unit,
    onOpenComments: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom))),
    ) {
        // 上半部：全幅沉浸封面，支持上下滑动切上一首/下一首，底部平滑融入封面主色调
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.47f)
                .pointerInput(song?.id) {
                    var totalDragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDragY = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            totalDragY += dragAmount
                        },
                        onDragEnd = {
                            if (totalDragY < -90f) {
                                onNext()
                            } else if (totalDragY > 90f) {
                                onPrevious()
                            }
                            totalDragY = 0f
                        },
                    )
                },
        ) {
            if (!song?.artwork.isNullOrBlank()) {
                AsyncImage(
                    model = song?.artwork,
                    contentDescription = song?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // 底部柔和融合过渡到封面主色调，彻底消除硬切线
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.24f),
                                0.42f to Color.Transparent,
                                0.76f to bgTop.copy(alpha = 0.72f),
                                1.0f to bgTop,
                            )
                        )
                    )
            )
            // 左上角轻透收起按钮
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.24f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "收起播放器",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // 下半部：歌名 + 极简 3 按钮 + 动态歌词 + 音质/评论微标 + 极简进度条
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.53f)
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "未在播放",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = song?.artist?.ifBlank { "未知歌手" } ?: "",
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable(enabled = song != null, onClick = onArtistClick),
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "收藏",
                            tint = if (isFav) Rose else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(enabled = song != null, onClick = onToggleFavorite),
                        )
                        if (!song?.album.isNullOrBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = song?.album.orEmpty(),
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clickable(onClick = onAlbumClick),
                            )
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                // 极简 3 图标：控制中心 / 播放列表 / 播放暂停
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "控制中心",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .size(24.dp)
                            .clickable(onClick = onOpenControlCenter),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "播放列表",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .size(24.dp)
                            .clickable(onClick = onOpenQueue),
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "暂停" else "播放",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 同步歌词预览区（支持点击跳转，点击空白可切全屏歌词）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                MelosLyricsView(
                    lyrics = state.lyrics,
                    activeIndexProvider = {
                        currentLyricIndex(state.lyrics, animatedPositionState.longValue)
                    },
                    currentTimeMsProvider = { animatedPositionState.longValue },
                    onSeek = onSeek,
                    fontSizeSp = (lyricFontSizeSp - 2).coerceAtLeast(18),
                    showTranslation = true,
                    isLoading = state.lyricsLoading,
                    onRetryLyric = onReloadLyrics,
                    onToggleLyricMode = onOpenFullLyrics,
                    onLineLongClick = onOpenAudioSpec,
                    credits = state.lyricCredits,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(6.dp))

            // 底部微标胶囊（音质规格 + 评论入口）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerTinyPill(
                    text = state.audioSpec.format.ifBlank { "HQ" },
                    onClick = onOpenAudioSpec,
                )
                if (onOpenComments != null) {
                    Spacer(Modifier.width(10.dp))
                    PlayerTinyPill(
                        text = "评论",
                        icon = Icons.Outlined.ChatBubbleOutline,
                        onClick = onOpenComments,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 极简细条进度拖杆
            MinimalPlayerScrubber(
                progressFlow = progressFlow,
                onSeek = onSeek,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun PlayerTinyPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun MinimalPlayerScrubber(
    progressFlow: StateFlow<PlaybackProgress>,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by progressFlow.collectAsState()
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var draggingFraction by remember { mutableStateOf<Float?>(null) }

    val duration = progress.durationMs.coerceAtLeast(1L)
    val fraction = draggingFraction ?: (progress.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(22.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(duration) {
                detectTapGestures { offset ->
                    val target = (offset.x / barWidthPx).coerceIn(0f, 1f)
                    onSeek((target * duration).toLong())
                }
            }
            .pointerInput(duration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        draggingFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        draggingFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        draggingFraction?.let { f -> onSeek((f * duration).toLong()) }
                        draggingFraction = null
                    },
                    onDragCancel = { draggingFraction = null },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.001f, 1f))
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.90f)),
        )
    }
}

/** 左滑页（Page 0）：歌曲详情与实时音频规格，跟随当前封面主色调 */
@Composable
private fun PlayerAudioSpecPage(
    song: Song?,
    audioSpec: AudioRealtimeSpec,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 顶部歌曲卡片
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                if (!song?.artwork.isNullOrBlank()) {
                    AsyncImage(
                        model = song?.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song?.title ?: "未在播放",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        song?.artist?.takeIf { it.isNotBlank() },
                        song?.album?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 来源信息卡片
        SpecGlassCard(title = "来源") {
            val platformName = when (song?.platform?.lowercase()) {
                "netease" -> "网易云音乐"
                "qq" -> "QQ音乐"
                "kugou" -> "酷狗音乐"
                "kuwo" -> "酷我音乐"
                "migu" -> "咪咕音乐"
                else -> song?.platform ?: "—"
            }
            SpecKvRow("平台", platformName)
            SpecKvRow("歌曲 ID", song?.id?.ifBlank { "—" } ?: "—")
            SpecKvRow("音质请求", audioSpec.qualityRequested)
            SpecKvRow("音源插件", audioSpec.sourcePlugin)
        }

        // 实时技术规格 2 列卡片
        SpecGlassCard(title = "技术规格 · 实时") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecMetricBox("格式", audioSpec.format, Modifier.weight(1f))
                SpecMetricBox("采样率", audioSpec.sampleRateFormatted, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecMetricBox("位深", audioSpec.bitDepthFormatted, Modifier.weight(1f))
                SpecMetricBox("比特率", audioSpec.bitrateFormatted, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecMetricBox("声道", audioSpec.channelCountFormatted, Modifier.weight(1f))
                SpecMetricBox("时长", audioSpec.durationFormatted, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SpecGlassCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SpecKvRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        Text(
            text = value,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpecMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.60f), fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Text(text = value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** 右滑页（Page 2）：纯净全屏沉浸式歌词 */
@Composable
private fun PlayerFullLyricsPage(
    state: PlayerState,
    song: Song?,
    animatedPositionState: androidx.compose.runtime.MutableLongState,
    lyricFontSizeSp: Int,
    onSeek: (Long) -> Unit,
    onReloadLyrics: () -> Unit,
    onBackToMain: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onBackToMain)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                if (!song?.artwork.isNullOrBlank()) {
                    AsyncImage(
                        model = song?.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song?.title ?: "",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song?.artist ?: "",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            MelosLyricsView(
                lyrics = state.lyrics,
                activeIndexProvider = {
                    currentLyricIndex(state.lyrics, animatedPositionState.longValue)
                },
                currentTimeMsProvider = { animatedPositionState.longValue },
                onSeek = onSeek,
                fontSizeSp = lyricFontSizeSp,
                showTranslation = true,
                isLoading = state.lyricsLoading,
                onRetryLyric = onReloadLyrics,
                onToggleLyricMode = onBackToMain,
                credits = state.lyricCredits,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
