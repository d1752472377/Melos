package com.aesthetic.music.ui.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aesthetic.music.data.api.PlaylistItem
import com.aesthetic.music.ui.components.BottomContentSpacer
import com.aesthetic.music.ui.components.EmptyBox
import com.aesthetic.music.ui.components.ErrorBox
import com.aesthetic.music.ui.components.LoadingBox
import com.aesthetic.music.ui.components.formatPlayCountText
import com.aesthetic.music.ui.components.textHigh
import com.aesthetic.music.ui.home.HomeAmbientGlowBackground
import com.aesthetic.music.ui.home.iosGlassCard
import com.aesthetic.music.ui.theme.AppSpacing
import com.aesthetic.music.ui.theme.PrimaryBrown
import com.aesthetic.music.ui.theme.TextMuted
import com.aesthetic.music.ui.theme.TextPrimary

@Composable
fun PlaylistPage(
    sheetTags: List<String>,
    sheetCat: String,
    sheetOrder: String,
    playlists: List<PlaylistItem>,
    isLoading: Boolean,
    error: String?,
    onSelectCat: (String) -> Unit,
    onSelectOrder: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize()) {
        HomeAmbientGlowBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部栏：与设置页统一的圆形磨砂返回/刷新按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = AppSpacing.page, end = AppSpacing.page, top = statusBarTop + 12.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .iosGlassCard(shape = CircleShape, elevation = 0.dp)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = "歌单广场",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                // 排序胶囊内联到右上角，节省纵向空间
                Row(
                    modifier = Modifier
                        .iosGlassCard(shape = CircleShape, elevation = 0.dp)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    OrderPill(label = "最热", selected = sheetOrder == "hot") { onSelectOrder("hot") }
                    OrderPill(label = "最新", selected = sheetOrder == "new") { onSelectOrder("new") }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .iosGlassCard(shape = CircleShape, elevation = 0.dp)
                        .clickable(onClick = onRetry),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "刷新歌单",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 分类横滑标签
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = AppSpacing.page),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(sheetTags, key = { it }) { tag ->
                    CategoryPill(
                        label = tag,
                        selected = tag == sheetCat,
                        onClick = { onSelectCat(tag) },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            when {
                isLoading && playlists.isEmpty() -> {
                    LoadingBox(message = "正在加载歌单…", modifier = Modifier.weight(1f).fillMaxWidth())
                }
                error != null && playlists.isEmpty() -> {
                    ErrorBox(message = error, onRetry = onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
                }
                playlists.isEmpty() -> {
                    EmptyBox(message = "该分类下暂无歌单", modifier = Modifier.weight(1f).fillMaxWidth())
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = AppSpacing.page,
                            end = AppSpacing.page,
                            top = 2.dp,
                            bottom = BottomContentSpacer,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(playlists, key = { "${it.platform}:${it.id}" }) { playlist ->
                            PlaylistGridTile(
                                playlist = playlist,
                                onClick = { onOpenPlaylist(playlist) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .then(
                if (selected) {
                    Modifier
                        .clip(CircleShape)
                        .background(PrimaryBrown)
                } else {
                    Modifier.iosGlassCard(shape = CircleShape, elevation = 0.dp)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else TextMuted,
        )
    }
}

@Composable
private fun OrderPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) PrimaryBrown else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else TextMuted,
        )
    }
}

@Composable
private fun PlaylistGridTile(
    playlist: PlaylistItem,
    onClick: () -> Unit,
) {
    val playText = formatPlayCountText(playlist.playCount)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(textHigh().copy(alpha = 0.06f)),
        ) {
            AsyncImage(
                model = playlist.coverUrl,
                contentDescription = playlist.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (playText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x66000000), Color.Transparent)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = playText,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = playlist.name,
            color = textHigh(),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 16.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}