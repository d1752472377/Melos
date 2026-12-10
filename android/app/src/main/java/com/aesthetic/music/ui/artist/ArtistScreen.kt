package com.aesthetic.music.ui.artist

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aesthetic.music.data.model.Song
import com.aesthetic.music.ui.components.BottomContentSpacer
import com.aesthetic.music.ui.components.ErrorBox
import com.aesthetic.music.ui.components.ListSearchBar
import com.aesthetic.music.ui.components.LoadingBox
import com.aesthetic.music.ui.components.SongRow
import com.aesthetic.music.ui.theme.PrimaryBrown
import com.aesthetic.music.ui.theme.Stone200
import com.aesthetic.music.ui.theme.Surface
import com.aesthetic.music.ui.theme.TextMuted
import com.aesthetic.music.ui.theme.TextPrimary
import com.aesthetic.music.ui.theme.TextSoft

private const val ARTIST_PAGE_SIZE = 30

private data class ArtistAlbumSummary(
    val name: String,
    val coverUrl: String?,
    val songCount: Int,
)

@Composable
fun ArtistScreen(
    name: String,
    alias: String?,
    avatar: String?,
    songs: List<Song>,
    isLoading: Boolean,
    isLoadingMore: Boolean = false,
    platformLabel: String = "",
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    currentSong: Song?,
    onPlaySong: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onMoreSong: (Song) -> Unit,
    onAlbumClick: ((albumName: String) -> Unit)? = null,
    onOpenAllSongs: () -> Unit = {},
) {
    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    var pageLimit by remember(name) { mutableIntStateOf(ARTIST_PAGE_SIZE) }
    val listState = rememberLazyListState()

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) searchFocus.requestFocus()
    }

    val filteredSongs = remember(songs, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            songs
        } else {
            songs.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.album.contains(q, ignoreCase = true)
            }
        }
    }

    val relatedAlbums = remember(songs) {
        songs
            .filter { it.album.isNotBlank() }
            .groupBy { it.album.trim() }
            .map { (albumName, albumSongs) ->
                ArtistAlbumSummary(
                    name = albumName,
                    coverUrl = albumSongs.firstNotNullOfOrNull { it.artwork?.takeIf { u -> u.isNotBlank() } },
                    songCount = albumSongs.size,
                )
            }
            .sortedByDescending { it.songCount }
            .take(20)
    }

    val pagedSongs = remember(filteredSongs, pageLimit, searchQuery) {
        if (searchQuery.isNotBlank()) filteredSongs else filteredSongs.take(pageLimit)
    }

    val hasMoreLocal = searchQuery.isBlank() && pagedSongs.size < filteredSongs.size

    // 下拉接近列表底部时自动分页加载下一批曲目（无限顺延）
    val shouldLoadNext by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 6
        }
    }
    LaunchedEffect(shouldLoadNext, filteredSongs.size, hasMoreLocal) {
        if (shouldLoadNext && hasMoreLocal) {
            pageLimit = (pageLimit + ARTIST_PAGE_SIZE).coerceAtMost(filteredSongs.size)
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val heroCover = avatar?.takeIf { it.isNotBlank() } ?: songs.firstOrNull()?.artwork
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = BottomContentSpacer),
        ) {
            // 沉浸式全幅歌手头图（带底部渐变压暗 + 播放全部 / 随机按钮）
            item(key = "artist_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(Color(0xFF101622)),
                ) {
                    if (!heroCover.isNullOrBlank()) {
                        AsyncImage(
                            model = heroCover,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0x55090D16),
                                        0.38f to Color(0x26090D16),
                                        0.72f to Color(0xB80B101B),
                                        1.0f to Color(0xF00B101B),
                                    )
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
                            text = name,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(5.dp))
                        val metaLine = buildString {
                            if (platformLabel.isNotBlank()) append("• $platformLabel  ")
                            if (!alias.isNullOrBlank()) append("$alias · ")
                            append("${songs.size} 首歌曲")
                        }
                        Text(
                            text = metaLine,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable(enabled = songs.isNotEmpty(), onClick = onPlayAll),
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
                                    .clickable(enabled = songs.isNotEmpty(), onClick = onShuffle),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = "随机播放",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    // 底部圆角过渡帽，平滑衔接下方曲目区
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

            // 相关专辑横滑区（有专辑数据时自动展示，点击直达专辑详情）
            if (relatedAlbums.isNotEmpty() && onAlbumClick != null) {
                item(key = "artist_related_albums") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface)
                            .padding(bottom = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "相关专辑",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${relatedAlbums.size} 张",
                                color = TextSoft,
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(relatedAlbums, key = { it.name }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(102.dp)
                                        .clickable { onAlbumClick(album.name) },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(102.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TextPrimary.copy(alpha = 0.06f)),
                                    ) {
                                        if (!album.coverUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = album.coverUrl,
                                                contentDescription = album.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(5.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.56f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "${album.songCount} 首",
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = album.name,
                                        color = TextPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 热门歌曲标题栏 + 搜索
            item(key = "artist_songs_header") {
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
                            text = "热门歌曲",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${filteredSongs.size} 首",
                            color = TextSoft,
                            fontSize = 12.5.sp,
                        )
                        Spacer(Modifier.weight(1f))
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
                        Column(Modifier.padding(bottom = 12.dp)) {
                            ListSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "搜索该歌手的歌曲…",
                                focusRequester = searchFocus,
                            )
                        }
                    }
                }
            }

            if (isLoading && songs.isEmpty()) {
                item(key = "loading") {
                    LoadingBox(message = "加载歌曲中…", modifier = Modifier.fillMaxWidth().height(200.dp))
                }
            } else if (!isLoading && songs.isEmpty()) {
                item(key = "error") {
                    ErrorBox(
                        message = errorMessage ?: "暂无相关歌曲",
                        onRetry = if (errorMessage != null) onRetry else null,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    )
                }
            } else {
                itemsIndexed(
                    pagedSongs,
                    key = { i, s -> "a$i:${s.platform}:${s.id}" },
                ) { index, song ->
                    val playingNow = currentSong != null &&
                        song.id == currentSong.id && song.platform == currentSong.platform
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface)
                            .padding(horizontal = 8.dp),
                    ) {
                        SongRow(
                            song = song,
                            isPlaying = playingNow,
                            showPlatformTag = false,
                            onPlay = { onPlaySong(song) },
                            actions = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { onMoreSong(song) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.MoreHoriz,
                                        contentDescription = "更多操作",
                                        tint = TextMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        )
                        if (index != pagedSongs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = Stone200.copy(alpha = 0.55f),
                            )
                        }
                    }
                }

                item(key = "artist_pagination_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface)
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isLoadingMore || hasMoreLocal -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = PrimaryBrown,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("加载更多歌曲…", color = TextSoft, fontSize = 12.sp)
                                }
                            }
                            filteredSongs.isNotEmpty() -> {
                                Text("已显示全部 ${filteredSongs.size} 首", color = TextSoft, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 顶部悬浮返回圆钮
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .padding(top = statusBarTop + 10.dp, start = 18.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.34f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
