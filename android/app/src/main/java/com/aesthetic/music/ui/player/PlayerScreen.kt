package com.aesthetic.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import dev.chrisbanes.haze.HazeState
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aesthetic.music.data.settings.PlayerTheme
import com.aesthetic.music.data.settings.LyricFontSize
import com.aesthetic.music.data.settings.LyricBlurMode
import com.aesthetic.music.data.settings.BackgroundBlurMode
import com.aesthetic.music.data.settings.QualityLevel
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.player.LyricLine
import com.aesthetic.music.player.PlayMode
import com.aesthetic.music.player.PlaybackProgress
import com.aesthetic.music.player.PlayerState
import com.aesthetic.music.player.currentLyricIndex
import com.aesthetic.music.ui.theme.AmberLight
import com.aesthetic.music.ui.theme.PlayerBg
import com.aesthetic.music.ui.theme.PlayerBgDark
import com.aesthetic.music.ui.components.KeepScreenOn
import com.aesthetic.music.ui.theme.Rose
import com.aesthetic.music.ui.player.lyrics.MelosLyricsView
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import com.aesthetic.music.ui.theme.AppSpacing
import com.aesthetic.music.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    state: PlayerState,
    progressFlow: StateFlow<PlaybackProgress>,
    /** 某首歌是否已收藏。传函数而不是布尔量：队列里每一行都要判断，不能只判断当前曲 */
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
    val animatedPositionState = remember { mutableLongStateOf(0L) }

    LaunchedEffect(song?.platform, song?.id) {
        if (song != null) onEnsureLyrics()
    }

    LaunchedEffect(progressFlow, state.isPlaying, state.speed) {
        progressFlow.collectLatest { progress ->
            animatedPositionState.longValue = progress.positionMs
            if (state.isPlaying) {
                val baseWallTime = android.os.SystemClock.elapsedRealtime()
                val basePos = progress.positionMs
                val maxPos = progress.durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
                while (isActive) {
                    awaitFrame()
                    val elapsed = ((android.os.SystemClock.elapsedRealtime() - baseWallTime) * state.speed).toLong()
                    animatedPositionState.longValue = (basePos + elapsed).coerceAtMost(maxPos)
                }
            }
        }
    }

    var showLyric by remember { mutableStateOf(true) }

    KeepScreenOn(enabled = showLyric)
    var showQueueSheet by remember { mutableStateOf(false) }
    var showControlCenterSheet by remember { mutableStateOf(false) }
    var showAudioDetailSheet by remember { mutableStateOf(false) }
    var showCommentSheet by remember { mutableStateOf(false) }

    val bgGradient: Brush = remember(currentPlayerTheme) {
        when (currentPlayerTheme) {
            PlayerTheme.CLASSIC -> Brush.verticalGradient(listOf(PlayerBg, PlayerBgDark))
            PlayerTheme.COVER -> Brush.verticalGradient(listOf(AppColors.coverBgTop, AppColors.coverBgBottom))
            PlayerTheme.APPLE -> Brush.verticalGradient(
                listOf(AppColors.neonBg1, AppColors.neonBg2, AppColors.neonBg3)
            )
            PlayerTheme.RECORD_SHELF -> Brush.verticalGradient(
                listOf(AppColors.slate800, AppColors.slate900, AppColors.slate950)
            )
            PlayerTheme.LUMINOUS_CD -> Brush.verticalGradient(
                listOf(AppColors.slate700, AppColors.slate800, AppColors.slate900)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        BackgroundImage(
            artworkUrl = song?.artwork,
            theme = currentPlayerTheme,
            bgBlurDp = currentBgBlurMode.blurDp,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgGradient, alpha = if (currentPlayerTheme == PlayerTheme.CLASSIC) 0.85f else 0.72f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* 空白点击，吞掉防透传 */ }
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppSpacing.section),
        ) {
            TopBar(
                onClose = onClose,
                onOpenControlCenter = { showControlCenterSheet = true },
                onOpenAudioDetail = { showAudioDetailSheet = true },
                audioFormatTag = state.audioSpec.format,
                speed = state.speed,
                sleepRemainingMs = state.sleepRemainingMs,
            )
            Spacer(Modifier.height(AppSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "未在播放",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(3.dp))
                    // 歌手和专辑是两个独立的点击目标：以前它们被同一个 Row 的 clickable 包住，
                    // 点专辑等于点歌手。现在拆开，各自带自己的下划线反馈区。
                    val artistDisplayName = song?.artist?.ifBlank { "未知歌手" } ?: "未知歌手"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        if (song != null && onArtistClick != null) {
                                            onArtistClick(song)
                                        }
                                    }
                                )
                                .padding(vertical = 2.dp),
                        ) {
                            Text(
                                text = artistDisplayName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = "查看歌手",
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp),
                            )
                        }

                        if (!song?.album.isNullOrBlank() && onAlbumClick != null) {
                            Text(
                                text = " · ",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = Color.White.copy(alpha = 0.5f),
                            )
                            Text(
                                text = song.album,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = Color.White.copy(alpha = 0.62f),
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onAlbumClick(song.album, song.artist, song.platform) },
                                    )
                                    .padding(vertical = 2.dp),
                            )
                        } else if (!song?.album.isNullOrBlank()) {
                            Text(
                                text = " · ${song.album}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = Color.White.copy(alpha = 0.5f),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { showLyric = !showLyric },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (showLyric) Icons.Filled.Album else Icons.Filled.Lyrics,
                            contentDescription = if (showLyric) "切换封面" else "切换歌词",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    FavoriteBurstButton(
                        isFavorite = song != null && isFavorite(song),
                        onToggle = { song?.let(onToggleFavorite) },
                        iconSize = 20.dp,
                        activeColor = Rose,
                        inactiveColor = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    )
                    // 评论只有四个内置平台有稳定接口；咪咕没有，别给一个点了必失败的入口
                    if (song != null && song.platform != "migu") {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { showCommentSheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "查看评论",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(AppSpacing.xxl))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (showLyric) {
                    MelosLyricsView(
                        lyrics = state.lyrics,
                        activeIndexProvider = {
                            currentLyricIndex(state.lyrics, animatedPositionState.longValue)
                        },
                        currentTimeMsProvider = { animatedPositionState.longValue },
                        onSeek = onSeek,
                        fontSizeSp = currentLyricFontSize.spSize,
                        showTranslation = true,
                        isLoading = state.lyricsLoading,
                        onRetryLyric = onReloadLyrics,
                        onToggleLyricMode = { showLyric = false },
                        onLineLongClick = { showAudioDetailSheet = true },
                        credits = state.lyricCredits,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AnimatedCoverBox(
                        artworkUrl = song?.artwork,
                        theme = currentPlayerTheme,
                        isPlaying = state.isPlaying,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onToggleLyricMode = { showLyric = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(Modifier.height(AppSpacing.lg))

            BottomControls(
                state = state,
                progressFlow = progressFlow,
                onToggle = onToggle,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onTogglePlayMode = onTogglePlayMode,
                onOpenQueue = { showQueueSheet = true },
            )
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
        )
    }

    if (showControlCenterSheet) {
        PlayerControlCenterSheet(
            onDismissRequest = { showControlCenterSheet = false },
            song = song,
            showLyric = showLyric,
            onToggleLyric = { showLyric = !showLyric },
            currentSpeed = state.speed,
            onSpeedChange = { speed -> onSpeedChange(speed) },
            sleepRemainingMs = state.sleepRemainingMs,
            onSleepTimer = { minutes -> onSleepTimer(minutes) },
            onCancelSleepTimer = { onCancelSleepTimer() },
            currentTheme = currentPlayerTheme,
            onThemeSelect = { theme -> onPlayerThemeChange(theme) },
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
            currentQuality = currentQuality,
            onQualityChange = onQualityChange,
            currentLyricFontSize = currentLyricFontSize,
            onLyricFontSizeChange = { onLyricFontSizeChange(it) },
            currentLyricBlurMode = currentLyricBlurMode,
            onLyricBlurModeChange = { onLyricBlurModeChange(it) },
            currentBgBlurMode = currentBgBlurMode,
            onBgBlurModeChange = { onBgBlurModeChange(it) },
            hazeState = hazeState,
        )
    }

    if (showAudioDetailSheet) {
        SongAudioDetailSheet(
            onDismissRequest = { showAudioDetailSheet = false },
            song = song,
            audioSpec = state.audioSpec,
            lyricSpec = state.lyricSpec,
            hazeState = hazeState,
        )
    }
}

@Composable
private fun AnimatedCoverBox(
    artworkUrl: String?,
    theme: PlayerTheme = PlayerTheme.CLASSIC,
    isPlaying: Boolean = false,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleLyricMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val swipeThreshold = with(LocalDensity.current) { 100.dp.toPx() }
    var containerWidthPx by remember { mutableFloatStateOf(1000f) }

    val vinylRotation = remember { Animatable(0f) }
    val needsDiscSpin = theme == PlayerTheme.COVER ||
        theme == PlayerTheme.RECORD_SHELF ||
        theme == PlayerTheme.LUMINOUS_CD
    LaunchedEffect(isPlaying, needsDiscSpin) {
        if (isPlaying && needsDiscSpin) {
            while (isActive) {
                vinylRotation.animateTo(
                    targetValue = vinylRotation.value + 360f,
                    animationSpec = tween(durationMillis = 24000, easing = LinearEasing)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(artworkUrl) {
                detectTapGestures(onTap = { onToggleLyricMode() })
            }
            .pointerInput(artworkUrl) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                    },
                    onDragEnd = {
                        scope.launch {
                            val currentX = offsetX.value
                            if (abs(currentX) >= swipeThreshold) {
                                val dir = if (currentX > 0) 1f else -1f
                                val flyOut = containerWidthPx
                                offsetX.animateTo(dir * flyOut, animationSpec = tween(180))
                                if (dir > 0) onPrevious() else onNext()
                                offsetX.snapTo(-dir * flyOut * 0.6f)
                                offsetX.animateTo(0f, animationSpec = spring(stiffness = 300f))
                            } else {
                                offsetX.animateTo(0f, animationSpec = spring(stiffness = 400f))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f) }
                    }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val x = offsetX.value
                    val progress = (abs(x) / swipeThreshold).coerceIn(0f, 1f)
                    translationX = x
                    rotationZ = (x / 25f).coerceIn(-12f, 12f)
                    alpha = 1f - progress * 0.25f
                },
            contentAlignment = Alignment.Center,
        ) {
            when (theme) {
                PlayerTheme.RECORD_SHELF -> {
                    RecordShelfCover(
                        artworkUrl = artworkUrl,
                        isPlaying = isPlaying,
                        vinylRotation = vinylRotation.value % 360f,
                    )
                }
                PlayerTheme.LUMINOUS_CD -> {
                    LuminousCdCover(
                        artworkUrl = artworkUrl,
                        isPlaying = isPlaying,
                        cdRotation = vinylRotation.value % 360f,
                    )
                }
                PlayerTheme.COVER -> {
                    Box(
                        modifier = Modifier
                            .size(285.dp)
                            .graphicsLayer { rotationZ = vinylRotation.value % 360f }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        AppColors.discAlt1,
                                        AppColors.discAlt2,
                                        AppColors.discAlt3,
                                        AppColors.discAlt4,
                                        AppColors.disc5,
                                        AppColors.discAlt6
                                    )
                                )
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val centerOffset = Offset(size.width / 2, size.height / 2)
                            val maxRadius = size.width / 2
                            val grooveRadii = listOf(0.92f, 0.84f, 0.76f, 0.68f)
                            grooveRadii.forEach { factor ->
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.045f),
                                    radius = maxRadius * factor,
                                    center = centerOffset,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }
                        }

                        if (!artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = artworkUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(175.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, AppColors.discBorder, CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(175.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.vinylLabel),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Melos", color = AmberLight.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(AppColors.goldDisc, AppColors.goldMid, AppColors.goldDark)
                                    )
                                )
                                .border(1.dp, AmberLight.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.deepest)
                            )
                        }
                    }
                }
                else -> {
                if (theme == PlayerTheme.APPLE && !artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(280.dp)
                            .blur(24.dp)
                            .graphicsLayer { alpha = 0.5f },
                        contentScale = ContentScale.Crop,
                    )
                }

                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(280.dp)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.25f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                ),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        Modifier
                            .size(280.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("暂无封面", color = Color.White.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomControls(
    state: PlayerState,
    progressFlow: StateFlow<PlaybackProgress>,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlayMode: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val progress by progressFlow.collectAsState()
    val positionMs = progress.positionMs
    val durationMs = progress.durationMs
    var isDragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }
    var pendingSeekMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(pendingSeekMs, positionMs) {
        val target = pendingSeekMs ?: return@LaunchedEffect
        if (abs(positionMs - target) < 900) pendingSeekMs = null
    }
    LaunchedEffect(state.currentSong?.platform, state.currentSong?.id) {
        pendingSeekMs = null
        isDragging = false
    }

    val currentPos = when {
        isDragging -> dragPositionMs.toLong()
        else -> pendingSeekMs ?: positionMs
    }

    val maxDuration = (durationMs.takeIf { it > 0 } ?: 1L).toFloat()
    val rawPos = when {
        isDragging -> dragPositionMs
        else -> (pendingSeekMs ?: positionMs).toFloat()
    }
    val safePos = if (rawPos.isNaN() || rawPos.isInfinite()) 0f else rawPos.coerceIn(0f, maxDuration)

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
        Slider(
            value = safePos,
            onValueChange = {
                if (!it.isNaN() && !it.isInfinite()) {
                    isDragging = true
                    dragPositionMs = it.coerceIn(0f, maxDuration)
                }
            },
            onValueChangeFinished = {
                val target = dragPositionMs.toLong()
                onSeek(target)
                pendingSeekMs = target
                isDragging = false
            },
            valueRange = 0f..maxDuration,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
            ),
            thumb = {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isDragging) 12.dp else 8.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(3.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                    ),
                    thumbTrackGapSize = 0.dp,
                    trackInsideCornerSize = 0.dp,
                )
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                formatTime(currentPos),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.4f)
            )
            Text(
                formatTime(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.4f)
            )
        }

        Spacer(Modifier.height(AppSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AppSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                when (state.playMode) {
                    PlayMode.SEQUENCE -> Icons.Filled.Repeat
                    PlayMode.REPEAT -> Icons.Filled.RepeatOne
                    PlayMode.SHUFFLE -> Icons.Filled.Shuffle
                },
                contentDescription = "播放模式",
                tint = if (state.playMode == PlayMode.SEQUENCE) Color.White.copy(alpha = 0.55f) else Color.White,
                modifier = Modifier.size(22.dp).clickable(onClick = onTogglePlayMode),
            )
            Icon(
                Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Color.White,
                modifier = Modifier.size(30.dp).clickable(onClick = onPrevious),
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp,
                        color = PlayerBg,
                    )
                } else {
                    Icon(
                        if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "暂停" else "播放",
                        tint = PlayerBg,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Icon(
                Icons.Filled.SkipNext, contentDescription = "下一首", tint = Color.White,
                modifier = Modifier.size(30.dp).clickable(onClick = onNext),
            )
            Icon(
                Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = "播放队列",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp).clickable(onClick = onOpenQueue),
            )
        }
    }
}

@Composable
private fun PlayerChip(
    icon: ImageVector,
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .border(1.dp, Color.White.copy(alpha = if (active) 0.35f else 0.15f), RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
        Spacer(Modifier.size(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = Color.White.copy(alpha = 0.9f)
        )
    }
}

private fun formatRemain(ms: Long): String {
    val totalSec = ms / 1000
    return String.format(Locale.US, "%d:%02d", totalSec / 60, totalSec % 60)
}

@Composable
private fun BackgroundImage(artworkUrl: String?, theme: PlayerTheme, bgBlurDp: Int = 40) {
    if (!artworkUrl.isNullOrBlank()) {
        val context = LocalContext.current
        Box(Modifier.fillMaxSize()) {
            when (theme) {
                PlayerTheme.APPLE -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(artworkUrl).size(240).build(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur((bgBlurDp * 1.2f).toInt().dp)
                            .graphicsLayer {
                                scaleX = 1.3f
                                scaleY = 1.3f
                            },
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(AppColors.coverGlow, Color.Transparent),
                                    center = Offset(120f, 320f),
                                    radius = 850f,
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(AppColors.neonGlow, Color.Transparent),
                                    center = Offset(900f, 1300f),
                                    radius = 950f,
                                )
                            )
                    )
                }
                PlayerTheme.COVER -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(artworkUrl).size(240).build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().blur(bgBlurDp.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        AppColors.coverScrim1,
                                        AppColors.coverScrim2,
                                        AppColors.coverScrim3
                                    ),
                                    radius = 1200f,
                                )
                            )
                    )
                }
                PlayerTheme.RECORD_SHELF -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(artworkUrl).size(240).build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().blur(bgBlurDp.dp).graphicsLayer { alpha = 0.5f },
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        AppColors.darkScrim1,
                                        AppColors.darkScrim2
                                    )
                                )
                            )
                    )
                }
                PlayerTheme.LUMINOUS_CD -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(artworkUrl).size(240).build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().blur(bgBlurDp.dp).graphicsLayer { alpha = 0.45f },
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        AppColors.grayScrim1,
                                        AppColors.grayScrim2
                                    ),
                                    radius = 1100f
                                )
                            )
                    )
                }
                PlayerTheme.CLASSIC -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(artworkUrl).size(200).build(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(bgBlurDp.dp)
                            .graphicsLayer { alpha = 0.35f },
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        AppColors.bottomScrim1,
                                        AppColors.bottomScrim2,
                                        Color.Black
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    onClose: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenAudioDetail: () -> Unit,
    audioFormatTag: String,
    speed: Float,
    sleepRemainingMs: Long,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = AppSpacing.md, bottom = AppSpacing.xxs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerCircleButton(Icons.Filled.KeyboardArrowDown, onClick = onClose)

        Text(
            "正在播放",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.5f),
            letterSpacing = 2.sp,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            val displayTag =
                if (audioFormatTag.isNotBlank() && audioFormatTag != "—") audioFormatTag else "规格"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenAudioDetail)
                    .padding(horizontal = 9.dp, vertical = AppSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = "音频技术规格",
                        tint = AmberLight,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(AppSpacing.xxs))
                    Text(
                        text = displayTag,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
            Spacer(Modifier.width(AppSpacing.xs))

            if (speed != 1f) {
                PlayerChip(
                    icon = Icons.Filled.Speed,
                    text = if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x",
                    active = true,
                    onClick = onOpenControlCenter,
                )
                Spacer(Modifier.width(AppSpacing.xs))
            }
            if (sleepRemainingMs > 0) {
                PlayerChip(
                    icon = Icons.Filled.Bedtime,
                    text = formatRemain(sleepRemainingMs),
                    active = true,
                    onClick = onOpenControlCenter,
                )
                Spacer(Modifier.width(AppSpacing.xs))
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenControlCenter)
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "打开中控台",
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "中控",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = Color.White.copy(alpha = 0.95f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerCircleButton(
    icon: ImageVector,
    onClick: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val hour = totalSec / 3600
    val min = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (hour > 0) String.format(Locale.US, "%d:%02d:%02d", hour, min, sec)
    else String.format(Locale.US, "%d:%02d", min, sec)
}
