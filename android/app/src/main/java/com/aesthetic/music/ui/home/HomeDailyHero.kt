package com.aesthetic.music.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aesthetic.music.R
import com.aesthetic.music.data.api.PlaylistItem
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.ui.components.DefaultCoverTone
import com.aesthetic.music.ui.theme.AppSpacing
import com.aesthetic.music.ui.theme.appIsDark

@Composable
fun HomeDailyHero(
    title: String,
    subtitle: String,
    pages: List<PlaylistItem>,
    previewSongs: List<Song>,
    tone: Color = DefaultCoverTone,
    isLoadingSongs: Boolean = false,
    isPlaying: Boolean = false,
    hasCustomCover: Boolean = !pages.firstOrNull()?.coverUrl.isNullOrBlank(),
    heroHeight: Dp = 204.dp,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    onOpenFm: () -> Unit = {},
    onOpenRanks: () -> Unit = {},
    onOpenNewSongs: () -> Unit = {},
    onOpenSheetSquare: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val heroLoading = isLoadingSongs && pages.isEmpty()
    val pagerState = rememberPagerState(
        initialPage = 0,
        initialPageOffsetFraction = 0f,
    ) { pages.size.coerceAtLeast(1) }

    val currentPlaylist = pages.getOrNull(pagerState.currentPage)
    val dark = appIsDark()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.xxl)
            .height(heroHeight),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 左侧：全幅封面纵向推荐卡
        Box(
            modifier = Modifier
                .weight(1.06f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(HeroCardCorner))
                .background(if (dark) Color(0xFF161C27) else Color(0xFFE2E8F0))
                .clickable(
                    enabled = currentPlaylist != null &&
                        !heroLoading &&
                        !pagerState.isScrollInProgress,
                ) { currentPlaylist?.let(onOpenPlaylist) },
        ) {
            if (pages.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    pageSpacing = 0.dp,
                    userScrollEnabled = pages.size > 1,
                ) { page ->
                    val item = pages.getOrNull(page)
                    HomeHeroPortraitPage(
                        item = item,
                        fallbackTitle = title,
                    )
                }
            }
            if (pages.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.32f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    HomeHeroIndicator(
                        currentPage = pagerState.currentPage,
                        pageCount = pages.size,
                    )
                }
            }
        }

        // 右侧：2x2 精致 3D 质感粉彩快捷入口
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BentoEntryTile(
                    title = "随心听",
                    artworkRes = R.drawable.bento_fm,
                    onClick = onOpenFm,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                BentoEntryTile(
                    title = "排行榜",
                    artworkRes = R.drawable.bento_ranks,
                    onClick = onOpenRanks,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BentoEntryTile(
                    title = "新歌",
                    artworkRes = R.drawable.bento_newsongs,
                    onClick = onOpenNewSongs,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                BentoEntryTile(
                    title = "歌单",
                    artworkRes = R.drawable.bento_sheets,
                    onClick = onOpenSheetSquare,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun HomeHeroPortraitPage(
    item: PlaylistItem?,
    fallbackTitle: String,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        if (!item?.coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item?.coverUrl)
                    .crossfade(200)
                    .build(),
                contentDescription = item?.name ?: fallbackTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // 仅在下半部分柔和压暗，保留上半部分封面的通透感
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.48f to Color(0x14000000),
                            0.78f to Color(0x8C0B1120),
                            1.0f to Color(0xCC090E1A),
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = item?.name?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "播放",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun BentoEntryTile(
    title: String,
    @DrawableRes artworkRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = appIsDark()
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.75f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .clipToBounds(),
    ) {
        Image(
            painter = painterResource(id = artworkRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (dark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x660B101B)),
            )
        }
        Text(
            text = title,
            color = if (dark) Color.White else Color(0xFF1E293B),
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 11.dp, top = 10.dp),
        )
    }
}

private val HeroCardCorner = 18.dp
private val HeroDotHeight = 4.dp
private val HeroDotSelectedWidth = 12.dp
private val HeroDotSpacing = 3.dp

@Composable
private fun HomeHeroIndicator(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    if (pageCount <= 1) return

    val dots: List<State<Float>> = List(pageCount) { index ->
        animateFloatAsState(
            targetValue = if (index == currentPage) 1f else 0f,
            animationSpec = tween(
                durationMillis = 200,
                delayMillis = 0,
                easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
            ),
            label = "heroDot$index",
        )
    }

    Canvas(
        modifier = modifier.size(
            width = HeroDotSpacing * (pageCount - 1) + HeroDotSelectedWidth + HeroDotHeight * (pageCount - 1),
            height = HeroDotHeight,
        ),
    ) {
        val spacingPx = HeroDotSpacing.toPx()
        val minWidthPx = HeroDotHeight.toPx()
        val maxWidthPx = HeroDotSelectedWidth.toPx()
        val radius = size.height / 2f
        var x = 0f

        for (index in 0 until pageCount) {
            val t = dots[index].value
            val dotWidth = minWidthPx + (maxWidthPx - minWidthPx) * t
            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f + 0.55f * t),
                topLeft = Offset(x, 0f),
                size = Size(dotWidth, size.height),
                cornerRadius = CornerRadius(radius, radius),
            )
            x += dotWidth + spacingPx
        }
    }
}


