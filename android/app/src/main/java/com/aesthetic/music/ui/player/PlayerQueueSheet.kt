package com.aesthetic.music.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.ui.components.AppBottomSheet
import com.aesthetic.music.ui.components.SongCover
import com.aesthetic.music.ui.theme.Palette
import kotlin.math.roundToInt
import com.aesthetic.music.ui.theme.AppSpacing
import com.aesthetic.music.ui.theme.AppColors

@Composable
fun PlayerQueueSheet(
    queue: List<Song>,
    currentIndex: Int,
    isFavorite: (Song) -> Boolean,
    onDismiss: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onClear: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    accentBgColor: Color? = null,
) {
    val dark = Palette.isDark || accentBgColor != null
    val container = accentBgColor?.copy(alpha = 0.96f)
        ?: if (dark) AppColors.queueContainerDark else AppColors.queueContainerLight
    val titleColor = if (dark) Color.White else AppColors.ink
    val subColor = if (dark) Color.White.copy(alpha = 0.65f) else AppColors.graySoft
    val iconColor = if (dark) Color.White.copy(alpha = 0.72f) else AppColors.queueIconLight
    val chipBg = if (dark) Color.White.copy(alpha = 0.12f) else AppColors.queueChipLight
    val accent = if (accentBgColor != null) Color.White else AppColors.queueAccent
    val rowActiveBg = if (dark) Color.White.copy(alpha = 0.10f) else AppColors.queueActiveLight

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0),
    )

    AppBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = container,
        showDragHandle = false,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AppSpacing.lg, end = AppSpacing.xl, top = AppSpacing.xl, bottom = AppSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "返回",
                tint = titleColor,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(2.dp),
            )
            Spacer(Modifier.width(AppSpacing.xs))
            Text(
                text = "播放列表",
                color = titleColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(chipBg)
                    .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xxs),
            ) {
                Text(
                    text = "${queue.size}",
                    color = subColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.width(AppSpacing.md))
            Text(
                text = "清空",
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = queue.isNotEmpty(), onClick = onClear)
                    .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xxs),
            )
            Spacer(Modifier.width(AppSpacing.xxs))
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "关闭",
                tint = subColor,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(2.dp),
            )
        }

        Text(
            text = "长按拖动调整顺序",
            color = subColor,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = AppSpacing.page, bottom = AppSpacing.xs),
        )

        // key 必须「跟着歌走」而不是「跟着下标走」：如果 key 里带 index，
        val stableKeys = remember(queue) {
            val seen = HashMap<String, Int>()
            queue.map { s ->
                val base = "${s.platform}:${s.id}"
                val n = (seen[base] ?: 0) + 1
                seen[base] = n
                "$base#$n"
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
        ) {
            itemsIndexed(
                items = queue,
                key = { index, _ -> stableKeys.getOrElse(index) { "queue:$index" } },
            ) { index, song ->
                QueueRow(
                    song = song,
                    index = index,
                    count = queue.size,
                    isCurrent = index == currentIndex,
                    isFavorite = isFavorite(song),
                    dark = dark,
                    titleColor = titleColor,
                    subColor = subColor,
                    iconColor = iconColor,
                    accent = accent,
                    activeBg = rowActiveBg,
                    onPlay = { onPlayIndex(index) },
                    onRemove = { onRemoveIndex(index) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onMove = onMove,
                )
            }
            item(key = "queue_bottom_spacer") {
                Spacer(Modifier.height(AppSpacing.xxl))
            }
        }
    }
}

/** 行高固定 72dp：拖动排序按「跨过几行」换算位移，行高必须是常量 */
private val QueueRowHeight = 72.dp

@Composable
private fun QueueRow(
    song: Song,
    index: Int,
    count: Int,
    isCurrent: Boolean,
    isFavorite: Boolean,
    dark: Boolean,
    titleColor: Color,
    subColor: Color,
    iconColor: Color,
    accent: Color,
    activeBg: Color,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val rowHeightPx = with(density) { QueueRowHeight.toPx() }

    // 手势不能因为「交换后 index 变了」而重启（见文件头注释第 2 点）。
    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val dragging = dragFrom >= 0
    val currentIndexState by rememberUpdatedState(index)
    val countState by rememberUpdatedState(count)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(QueueRowHeight)
            .padding(horizontal = AppSpacing.sm)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) activeBg else Color.Transparent)
            .graphicsLayer {
                if (dragging) {
                    translationY = dragOffsetY
                    scaleX = 1.02f
                    scaleY = 1.02f
                    shadowElevation = 12f
                }
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        dragFrom = currentIndexState
                        dragOffsetY = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        val from = dragFrom
                        if (from < 0) return@detectDragGesturesAfterLongPress
                        dragOffsetY += amount.y
                        val steps = (dragOffsetY / rowHeightPx).roundToInt()
                        if (steps != 0) {
                            val target = (from + steps).coerceIn(0, countState - 1)
                            if (target != from) {
                                onMove(from, target)
                                dragFrom = target
                                dragOffsetY -= steps * rowHeightPx
                            }
                        }
                    },
                    onDragEnd = {
                        dragFrom = -1
                        dragOffsetY = 0f
                    },
                    onDragCancel = {
                        dragFrom = -1
                        dragOffsetY = 0f
                    },
                )
            }
            .clickable(onClick = onPlay)
            .padding(horizontal = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = (index + 1).toString().padStart(2, '0'),
            color = if (isCurrent) accent else subColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(26.dp),
        )

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.dp,
                    color = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(8.dp),
                ),
        ) {
            if (!song.artwork.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(song.artwork).crossfade(180).build(),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    contentScale = ContentScale.Crop,
                )
            } else {
                SongCover(url = null, modifier = Modifier.size(44.dp), corner = 8.dp)
            }
        }

        Spacer(Modifier.width(AppSpacing.lg))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title.ifBlank { "未知歌曲" },
                color = if (isCurrent) accent else titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = song.artist.ifBlank { "未知歌手" },
                color = subColor,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        QueueAction(
            icon = {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "取消收藏" else "收藏",
                    tint = if (isFavorite) accent else iconColor,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onToggleFavorite,
        )
        QueueAction(
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "加入歌单",
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onAddToPlaylist,
        )
        QueueAction(
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "从队列移除",
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onRemove,
        )
    }
}

@Composable
private fun QueueAction(
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}
