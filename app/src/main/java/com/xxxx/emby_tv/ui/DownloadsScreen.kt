package com.xxxx.emby_tv.ui

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.data.download.OfflineDownloads
import com.xxxx.emby_tv.data.download.OfflineItem
import com.xxxx.emby_tv.ui.touch.Surface
import java.io.File

/** Fork: lets any screen (e.g. the long-press menu) open the downloads or the offline player. */
val LocalAppNavController = staticCompositionLocalOf<NavController?> { null }

/** Fork: list of offline downloads, usable without network. */
@Composable
fun DownloadsScreen(onPlay: (String) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { OfflineDownloads.ensureLoaded(context) }
    val all by OfflineDownloads.items.collectAsState()
    val items = remember(all) {
        OfflineDownloads.visibleItems(context, all).sortedWith(
            compareBy<OfflineItem>({ it.seriesName ?: it.name }, { it.seasonNumber ?: 0 }, { it.episodeNumber ?: 0 })
        )
    }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(items.isNotEmpty()) { runCatching { firstFocus.requestFocus() } }

    val hPad = if (LocalIsTv.current) 48.dp else 20.dp
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = hPad, vertical = 24.dp)) {
        Text(
            text = stringResource(R.string.offline_downloads),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = stringResource(
                R.string.offline_free_space,
                Formatter.formatFileSize(context, OfflineDownloads.freeBytes(context))
            ),
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(20.dp))
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.offline_empty),
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        } else {
            // Fork: episodes grouped by series, then season (like the library), films on their own
            val groups = remember(items) {
                items.groupBy { if (it.type == "Episode" && it.seriesId != null) "s:" + it.seriesId else "m:" + it.id }
                    .values
                    .sortedBy { (it.first().seriesName ?: it.first().name).lowercase() }
            }
            var expanded by remember { mutableStateOf(setOf<String>()) }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 40.dp)
            ) {
                groups.forEachIndexed { gi, group ->
                    val first = group.first()
                    val isSeries = first.type == "Episode" && first.seriesId != null
                    val focusMod = if (gi == 0) Modifier.focusRequester(firstFocus) else Modifier
                    if (!isSeries) {
                        item(key = first.id) {
                            DownloadRow(item = first, firstModifier = focusMod, onPlay = { onPlay(first.id) })
                        }
                    } else {
                        val key = first.seriesId!!
                        val isOpen = key in expanded
                        item(key = "series:$key") {
                            SeriesHeader(group, isOpen, focusMod) {
                                expanded = if (isOpen) expanded - key else expanded + key
                            }
                        }
                        if (isOpen) {
                            group.groupBy { it.seasonNumber ?: 0 }.toSortedMap().forEach { (season, eps) ->
                                item(key = "season:$key:$season") {
                                    Text(
                                        text = if (season > 0) stringResource(R.string.offline_season, season) else "",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(start = 24.dp, top = 4.dp)
                                    )
                                }
                                items(eps.sortedBy { it.episodeNumber ?: 0 }, key = { it.id }) { ep ->
                                    Box(modifier = Modifier.padding(start = 24.dp)) {
                                        DownloadRow(item = ep, firstModifier = Modifier, onPlay = { onPlay(ep.id) }, episodeTitle = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesHeader(group: List<OfflineItem>, isOpen: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    val context = LocalContext.current
    val first = group.first()
    val done = group.count { it.status == OfflineItem.STATUS_DONE }
    val active = group.count { it.status == OfflineItem.STATUS_DOWNLOADING || it.status == OfflineItem.STATUS_QUEUED }
    val total = group.sumOf { it.totalBytes }
    Surface(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.08f),
            contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.25f),
            focusedContentColor = Color.White
        )
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Poster(first)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = first.seriesName ?: first.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val parts = buildList {
                    add(stringResource(R.string.offline_episodes, group.size))
                    if (total > 0) add(Formatter.formatFileSize(context, total))
                    if (active > 0) add(stringResource(R.string.offline_downloading_count, active))
                    else if (done < group.size) add(stringResource(R.string.offline_failed))
                }
                Text(parts.joinToString(" · "), fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f))
            }
            Icon(
                if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun Poster(item: OfflineItem) {
    Box(
        modifier = Modifier
            .width(64.dp)
            .height(96.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2D2D2D)),
        contentAlignment = Alignment.Center
    ) {
        val poster = item.posterPath?.let { File(it) }?.takeIf { it.exists() }
        if (poster != null) {
            AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Default.Movie, contentDescription = null, tint = Color.Gray)
        }
    }
}

@Composable
private fun DownloadRow(item: OfflineItem, firstModifier: Modifier, onPlay: () -> Unit, episodeTitle: Boolean = false) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Poster(item)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (episodeTitle) {
                    val se = listOfNotNull(item.episodeNumber?.let { "E$it" }).joinToString("")
                    if (se.isNotEmpty()) "$se · ${item.name}" else item.name
                } else item.displayTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            val size = Formatter.formatFileSize(context, item.totalBytes)
            val status = when (item.status) {
                OfflineItem.STATUS_DONE -> stringResource(R.string.offline_done) + " · " + size
                OfflineItem.STATUS_DOWNLOADING -> "${item.progressPercent}% · " +
                    Formatter.formatFileSize(context, item.downloadedBytes) + " / " + size
                OfflineItem.STATUS_PAUSED -> stringResource(R.string.offline_paused) + " · ${item.progressPercent}%"
                OfflineItem.STATUS_FAILED -> stringResource(R.string.offline_failed)
                else -> stringResource(R.string.offline_queued)
            }
            Text(text = status, fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f))
            item.error?.takeIf { item.status != OfflineItem.STATUS_DONE }?.let {
                Text(text = it, fontSize = 12.sp, color = Color(0xFFFF8A80), maxLines = 2)
            }
            if (item.status == OfflineItem.STATUS_DOWNLOADING || item.status == OfflineItem.STATUS_PAUSED) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progressPercent / 100f)
                            .height(4.dp)
                            .background(Color(0xFF22D3EE), RoundedCornerShape(2.dp))
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (item.status) {
                    OfflineItem.STATUS_DONE ->
                        RowButton(Icons.Default.PlayArrow, stringResource(R.string.offline_play), firstModifier, onClick = onPlay)
                    OfflineItem.STATUS_DOWNLOADING, OfflineItem.STATUS_QUEUED ->
                        RowButton(Icons.Default.Pause, stringResource(R.string.offline_pause), firstModifier) {
                            OfflineDownloads.pause(context, item.id)
                        }
                    OfflineItem.STATUS_PAUSED ->
                        RowButton(Icons.Default.PlayArrow, stringResource(R.string.offline_resume), firstModifier) {
                            OfflineDownloads.resume(context, item.id)
                        }
                    else ->
                        RowButton(Icons.Default.Refresh, stringResource(R.string.offline_retry), firstModifier) {
                            OfflineDownloads.resume(context, item.id)
                        }
                }
                Spacer(modifier = Modifier.width(8.dp))
                RowButton(Icons.Default.Delete, stringResource(R.string.offline_delete_short), Modifier, danger = true) {
                    OfflineDownloads.remove(context, item.id)
                }
            }
        }
    }
}

@Composable
private fun RowButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.1f),
            contentColor = if (danger) Color(0xFFFF8A80) else Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = if (danger) Color(0xFFD32F2F) else Color.Black
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, fontSize = 15.sp, maxLines = 1)
        }
    }
}
