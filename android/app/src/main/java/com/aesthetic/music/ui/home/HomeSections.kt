package com.aesthetic.music.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aesthetic.music.data.api.PlaylistItem
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.ui.components.textHigh
import com.aesthetic.music.ui.components.textLow
import com.aesthetic.music.ui.components.textMedium
import com.aesthetic.music.ui.theme.AppSpacing

/**
 * 首页区块标题行：直接铺在通透画布上，不再套厚重白框。
 */
@Composable
private fun SectionHeader(
    title: String,
    onOpenMore: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.xxl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = textHigh(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 22.sp,
            modifier = Modifier.weight(1f),
        )
        if (onOpenMore != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenMore),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "查看全部",
                    tint = textMedium(),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/**
 * 猜你喜欢：非对称编辑风版式（左 1 大封面主打 + 右 3 首紧凑单曲行），无外层套框。
 */
@Composable
fun GuessLikeSection(
    songs: List<Song>,
    onOpenMore: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (songs.isEmpty()) return
    // 优先挑选不同封面和不同歌手的 4 首歌展示，避免同专辑连播导致 4 张图一模一样
    val displaySongs = androidx.compose.runtime.remember(songs) {
        val picked = ArrayList<Song>(4)
        val seenArtwork = HashSet<String>()
        val seenArtist = HashSet<String>()
        for (s in songs) {
            if (picked.size >= 4) break
            val art = s.artwork?.trim().orEmpty()
            val artist = s.artist.trim().lowercase()
            if ((art.isEmpty() || art !in seenArtwork) && (artist.isEmpty() || artist !in seenArtist)) {
                picked.add(s)
                if (art.isNotEmpty()) seenArtwork.add(art)
                if (artist.isNotEmpty()) seenArtist.add(artist)
            }
        }
        if (picked.size < 4) {
            for (s in songs) {
                if (picked.size >= 4) break
                if (picked.none { it.id == s.id && it.platform == s.platform }) {
                    val art = s.artwork?.trim().orEmpty()
                    if (art.isEmpty() || art !in seenArtwork) {
                        picked.add(s)
                        if (art.isNotEmpty()) seenArtwork.add(art)
                    }
                }
            }
        }
        if (picked.size < 4) {
            for (s in songs) {
                if (picked.size >= 4) break
                if (picked.none { it.id == s.id && it.platform == s.platform }) picked.add(s)
            }
        }
        picked
    }
    val featured = displaySongs.first()
    val sideSongs = displaySongs.drop(1)

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "猜你喜欢", onOpenMore = onOpenMore)
        Spacer(Modifier.height(AppSpacing.md))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.xxl),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 左侧主打大封面
            Box(
                modifier = Modifier
                    .width(146.dp)
                    .height(162.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(textHigh().copy(alpha = 0.08f))
                    .clickable { onPlaySong(featured, songs) },
            ) {
                AsyncImage(
                    model = featured.artwork,
                    contentDescription = featured.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to Color(0x18000000),
                                    0.78f to Color(0x990B1120),
                                    1.0f to Color(0xD9080C17),
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = featured.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = featured.artist,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "播放",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // 右侧 3 首紧凑单曲行
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(162.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                sideSongs.forEach { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPlaySong(song, songs) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverBox(
                            url = song.artwork,
                            size = 46.dp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = textHigh(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = song.artist,
                                color = textMedium(),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = textLow(),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 随机歌单：直接铺在通透背景上的横滑歌单列表，融入画布无外框。
 */
@Composable
fun RandomPlaylistSection(
    playlists: List<PlaylistItem>,
    onOpenMore: () -> Unit,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (playlists.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "随机歌单", onOpenMore = onOpenMore)
        Spacer(Modifier.height(AppSpacing.md))
        LazyRow(
            contentPadding = PaddingValues(horizontal = AppSpacing.xxl),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(playlists.take(10), key = { "${it.platform}:${it.id}" }) { playlist ->
                Column(
                    modifier = Modifier
                        .width(114.dp)
                        .clickable { onOpenPlaylist(playlist) },
                ) {
                    CoverBox(
                        url = playlist.coverUrl,
                        size = 114.dp,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.height(AppSpacing.sm))
                    Text(
                        text = playlist.name,
                        color = textHigh(),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        lineHeight = 16.5.sp,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverBox(url: String?, size: Dp, modifier: Modifier = Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .background(textHigh().copy(alpha = 0.06f)),
    )
}

