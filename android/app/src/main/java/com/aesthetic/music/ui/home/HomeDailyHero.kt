package com.aesthetic.music.ui.home

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aesthetic.music.data.api.PlaylistItem
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.ui.components.DefaultCoverTone
import com.aesthetic.music.ui.components.coverPlaceholder
import com.aesthetic.music.ui.components.glassCard
import com.aesthetic.music.ui.components.glassToneCard
import com.aesthetic.music.ui.components.rememberCoverTone
import com.aesthetic.music.ui.components.textHigh
import com.aesthetic.music.ui.components.textMedium
import kotlin.math.max
import com.aesthetic.music.ui.theme.AppSpacing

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
    heroHeight: Dp = 216.dp,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroLoading = isLoadingSongs && pages.isEmpty()

    val pagerState = rememberPagerState(
        initialPage = 0,
        initialPageOffsetFraction = 0f,
    ) { pages.size }

    val currentPlaylist = pages.getOrNull(pagerState.currentPage)

    val cardTone = rememberCoverTone(currentPlaylist?.coverUrl, tone)

    Column(modifier = modifier.fillMaxWidth()) {

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.xxl)
        ) {
            val cardHeight = if (heroLoading) {
                maxOf(160.dp, heroHeight)
            } else {
                188.dp
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(HeroCardCorner),
                        ambientColor = Color(0x280F172A),
                        spotColor = Color(0x380F172A),
                    )
                    .clip(RoundedCornerShape(HeroCardCorner))
                    .background(Color(0xFF0F172A))
                    .clickable(
                        enabled = currentPlaylist != null &&
                            !heroLoading &&
                            !pagerState.isScrollInProgress,
                    ) { currentPlaylist?.let(onOpenPlaylist) }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    pageSpacing = 0.dp,
                    userScrollEnabled = pagerState.pageCount > 1,
                ) { page ->
                    val item = pages.getOrNull(page)
                    HomeHeroPage(
                        item = item,
                        badgeText = subtitle.ifBlank { title },
                        cardHeight = cardHeight,
                        contentDescription = title.ifBlank { null },
                    )
                }
                HomeHeroIndicator(
                    currentPage = pagerState.currentPage,
                    pageCount = pagerState.pageCount,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = HeroIndicatorBottomPadding),
                )
            }
        }

    }
}

@Composable
private fun HomeHeroCover(
    url: String?,
    hasCustomCover: Boolean,
    contentDescription: String?,
) {
    if (url.isNullOrBlank()) {
        // 参数顺序无法 100% 确定 → 见 TODO ②；此处保留卡片底色 coverPlaceholder()（3388 的真值）。
        return
    }
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(url)
            // 不是硬性解码约束。Coil 2 的 `.size(n)` 会强制按 n×n 方形解码，
            .crossfade(200)
            .build(),
        contentDescription = contentDescription,
        // TODO(未确定) ①：GZ 的 tf2.e 未显式传 contentScale（tf2.java:503-504 掩码默认 → null，
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = if (hasCustomCover) 1.0f else 1.16f
                scaleX = scale
                scaleY = scale
            }
            .graphicsLayer {
                if (!hasCustomCover) {
                    renderEffect = BlurEffect(26.dp.toPx(), 26.dp.toPx(), TileMode.Clamp)
                    shape = RectangleShape
                    clip = true
                }
            }
    )
}

private val HeroCardCorner = 22.dp
private val HeroCoverCorner = 14.dp
private val HeroTitleFontSize = 19.sp

@Composable
private fun HomeHeroPage(
    item: PlaylistItem?,
    badgeText: String,
    cardHeight: Dp,
    contentDescription: String?,
) {
    val coverSize = (cardHeight - 52.dp).coerceIn(104.dp, 124.dp)
    Box(modifier = Modifier.fillMaxSize()) {
        // 全幅模糊封面背景
        HomeHeroCover(
            url = item?.coverUrl,
            hasCustomCover = false,
            contentDescription = null,
        )
        // 电影感深色渐变压暗层，保证白字与指示点在任何封面下都具备高对比度
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xD90B1120),
                            0.55f to Color(0xAD0F172A),
                            1.0f to Color(0xCC0B1120),
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x1A000000),
                            0.72f to Color(0x40000000),
                            1.0f to Color(0xB8060912),
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(coverSize)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(HeroCoverCorner),
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f),
                    )
                    .clip(RoundedCornerShape(HeroCoverCorner))
                    .background(Color(0xFF1E293B))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(HeroCoverCorner)),
            ) {
                HomeHeroCover(
                    url = item?.coverUrl,
                    hasCustomCover = true,
                    contentDescription = contentDescription,
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            HomeHeroInfoPanel(
                item = item,
                badgeText = badgeText,
                modifier = Modifier
                    .weight(1f)
                    .height(coverSize),
            )
        }
    }
}

@Composable
private fun HomeHeroInfoPanel(
    item: PlaylistItem?,
    badgeText: String,
    modifier: Modifier = Modifier,
) {
    val metaText = item?.trackCount?.takeIf { it > 0 }?.let { "$it 首精选" }
        ?: item?.description?.takeIf { it.isNotBlank() }.orEmpty()

    Column(
        modifier = modifier.padding(vertical = 2.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (badgeText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badgeText,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = item?.name.orEmpty(),
            color = Color.White,
            fontSize = HeroTitleFontSize,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 24.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = metaText,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "播放",
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private val HeroIndicatorBottomPadding = 12.dp
private val HeroDotHeight = 6.dp
private val HeroDotSelectedWidth = 14.dp
private val HeroDotSpacing = 4.dp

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

    val dotSpacing = HeroDotSpacing
    Canvas(
        modifier = modifier.size(
            width = HeroDotSpacing * (pageCount - 1) + HeroDotSelectedWidth * pageCount,
            height = HeroDotHeight,
        ),
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val spacingPx = dotSpacing.toPx()
        val minWidthPx = HeroDotHeight.toPx()
        val maxWidthPx = HeroDotSelectedWidth.toPx()
        val radius = canvasHeight / 2f
        var right = canvasWidth

        for (index in pageCount - 1 downTo 0) {
            val t = dots[index].value
            val dotWidth = minWidthPx + (maxWidthPx - minWidthPx) * t
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f + 0.53f * t),
                topLeft = Offset(right - dotWidth, 0f),
                size = Size(dotWidth, canvasHeight),
                cornerRadius = CornerRadius(radius, radius),
            )
            right -= dotWidth + spacingPx
        }
    }
}

