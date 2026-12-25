package com.xxxx.emby_tv.ui

import com.xxxx.emby_tv.ui.theme.glassDanger
import com.xxxx.emby_tv.ui.theme.glassFill
import com.xxxx.emby_tv.ui.theme.glassFocusText
import com.xxxx.emby_tv.ui.theme.glassFocusFill
import com.xxxx.emby_tv.ui.components.popupShape
import com.xxxx.emby_tv.ui.components.popupSize
import com.xxxx.emby_tv.ui.components.popupAlignment
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.data.download.OfflineDownloads
import com.xxxx.emby_tv.data.download.OfflineItem
import com.xxxx.emby_tv.ui.touch.Surface
import com.xxxx.emby_tv.ui.touch.blockTaps
import com.xxxx.emby_tv.ui.touch.dismissOnOutsideTap
import java.io.File

/** Fork: lets any screen (e.g. the long-press menu) open the downloads or the offline player. */
val LocalAppNavController = staticCompositionLocalOf<NavController?> { null }

private val Accent = Color(0xFF22D3EE)

private fun OfflineItem.isSeriesEpisode() = type == "Episode" && seriesId != null
private fun OfflineItem.watchedFraction(): Float {
    val dur = (runTimeTicks ?: 0L) / 10_000
    return if (dur > 0 && positionMs > 0) (positionMs.toFloat() / dur).coerceIn(0f, 1f) else 0f
}
private fun formatMs(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

/** Fork: offline library, laid out like the online library (posters, series → seasons → episodes). */
@Composable
fun DownloadsScreen(onPlay: (String) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { OfflineDownloads.ensureLoaded(context) }
    val all by OfflineDownloads.items.collectAsState()
    val items = remember(all) { OfflineDownloads.visibleItems(context, all) }

    var openSeries by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var selectedSeries by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = openSeries != null) { openSeries = null }

    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(items.isNotEmpty(), openSeries) { runCatching { firstFocus.requestFocus() } }

    val isTv = LocalIsTv.current
    val hPad = if (isTv) 48.dp else 16.dp
    val seriesItems = openSeries?.let { sid -> items.filter { it.seriesId == sid } }.orEmpty()

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = hPad, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (openSeries != null) {
                Surface(
                    onClick = { openSeries = null },
                    modifier = Modifier.size(44.dp),
                    shape = ClickableSurfaceDefaults.shape(CircleShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.1f),
                        contentColor = Color.White,
                        focusedContainerColor = glassFocusFill(Color.White),
                        focusedContentColor = glassFocusText(Color.Black)
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.align(Alignment.Center))
                }
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column {
                Text(
                    text = if (openSeries != null) (seriesItems.firstOrNull()?.seriesName ?: "") else stringResource(R.string.offline_downloads),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.offline_free_space, Formatter.formatFileSize(context, OfflineDownloads.freeBytes(context))),
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (items.isEmpty()) {
            Text(stringResource(R.string.offline_empty), fontSize = 18.sp, color = Color.White.copy(alpha = 0.8f))
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // Fork: same grid as the online library (6 posters per row on TV, halved in portrait)
                val cols = com.xxxx.emby_tv.ui.adaptiveColumns(6)
                val minCell = (maxWidth - 28.dp - 22.dp * (cols - 1)) / cols
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    // Fork: room around the cards so the focus zoom is not cut at the edges
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 40.dp)
                ) {
                    if (openSeries == null) {
                        // Continue watching (offline resume points)
                        val resume = items.filter { it.status == OfflineItem.STATUS_DONE && it.positionMs > 0 && !it.played }
                            .sortedByDescending { it.lastPlayedAt }
                        if (resume.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "resume_title") { SectionTitle(stringResource(R.string.offline_continue)) }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "resume_row") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
                                ) {
                                    itemsIndexed(resume, key = { i, it -> "r$i:${it.id}" }) { i, it ->
                                        PosterCard(
                                            item = it,
                                            title = it.seriesName ?: it.name,
                                            subtitle = episodeLabel(it) ?: formatMs(it.positionMs),
                                            modifier = Modifier.width(minCell).let { m -> if (i == 0) m.focusRequester(firstFocus) else m },
                                            onClick = { onPlay(it.id) },
                                            onLongClick = { selectedId = it.id }
                                        )
                                    }
                                }
                            }
                        }
                        val groups = items.groupBy { if (it.isSeriesEpisode()) "s:" + it.seriesId else "m:" + it.id }
                            .values.sortedBy { (it.first().seriesName ?: it.first().name).lowercase() }
                        item(span = { GridItemSpan(maxLineSpan) }, key = "all_title") { SectionTitle(stringResource(R.string.offline_all)) }
                        itemsIndexed(groups, key = { i, g -> "g$i:${g.first().seriesId ?: g.first().id}" }) { i, group ->
                            val first = group.first()
                            val focus = if (i == 0 && resume.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier
                            if (first.isSeriesEpisode()) {
                                PosterCard(
                                    item = first,
                                    title = first.seriesName ?: first.name,
                                    subtitle = stringResource(R.string.offline_episodes, group.size),
                                    modifier = focus,
                                    badge = group.count { !it.played }.takeIf { it > 0 }?.toString(),
                                    downloading = group.count { it.status != OfflineItem.STATUS_DONE },
                                    asSeries = true,
                                    onClick = { openSeries = first.seriesId },
                                    onLongClick = { selectedSeries = first.seriesId }
                                )
                            } else {
                                PosterCard(
                                    item = first,
                                    title = first.name,
                                    subtitle = first.year?.toString() ?: "",
                                    modifier = focus,
                                    onClick = { selectedId = first.id },
                                    onLongClick = { selectedId = first.id }
                                )
                            }
                        }
                    } else {
                        var firstSet = false
                        seriesItems.groupBy { it.seasonNumber ?: 0 }.toSortedMap().forEach { (season, eps) ->
                            item(span = { GridItemSpan(maxLineSpan) }, key = "season$season") {
                                SectionTitle(if (season > 0) stringResource(R.string.offline_season, season) else stringResource(R.string.offline_all))
                            }
                            val sorted = eps.sortedBy { it.episodeNumber ?: 0 }
                            val giveFocus = !firstSet
                            firstSet = true
                            itemsIndexed(sorted, key = { i, it -> "e$season:$i:${it.id}" }) { i, ep ->
                                PosterCard(
                                    item = ep,
                                    title = episodeLabel(ep) ?: ep.name,
                                    subtitle = ep.name,
                                    modifier = if (giveFocus && i == 0) Modifier.focusRequester(firstFocus) else Modifier,
                                    onClick = { selectedId = ep.id },
                                    onLongClick = { selectedId = ep.id }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val seriesGroup = selectedSeries?.let { sid -> items.filter { it.seriesId == sid } }.orEmpty()
    if (selectedSeries != null && seriesGroup.isNotEmpty()) {
        SeriesGroupDialog(
            episodes = seriesGroup,
            onDismiss = { selectedSeries = null },
            onOpen = { openSeries = selectedSeries; selectedSeries = null },
            onPlay = { id -> selectedSeries = null; onPlay(id) }
        )
    } else if (selectedSeries != null) {
        LaunchedEffect(Unit) { selectedSeries = null }
    }

    val selected = selectedId?.let { id -> all.firstOrNull { it.id == id } }
    if (selected != null) {
        OfflineItemDialog(
            item = selected,
            onDismiss = { selectedId = null },
            onPlay = { fromStart ->
                if (fromStart) OfflineDownloads.restart(context, selected.id)
                selectedId = null
                onPlay(selected.id)
            }
        )
    } else if (selectedId != null) {
        LaunchedEffect(Unit) { selectedId = null }
    }
}

private fun episodeLabel(it: OfflineItem): String? =
    if (it.type == "Episode" && it.episodeNumber != null) {
        (it.seasonNumber?.let { s -> "S$s:" } ?: "") + "E${it.episodeNumber}"
    } else null

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun PosterCard(
    item: OfflineItem,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    downloading: Int = 0,
    asSeries: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    // Fork: same card as the online library (BuildItem), fed with the local poster
    val base = if (asSeries) {
        com.xxxx.emby_tv.data.model.BaseItemDto(
            id = item.seriesId,
            name = item.seriesName ?: item.name,
            type = "Series",
            productionYear = item.year,
            userData = com.xxxx.emby_tv.data.model.UserDataDto(
                unplayedItemCount = badge?.toIntOrNull() ?: 0,
                played = badge == null
            )
        )
    } else OfflineDownloads.toBaseItem(item)
    val status = when {
        downloading > 0 -> "↓ $downloading"
        item.status == OfflineItem.STATUS_DOWNLOADING -> "↓ ${item.progressPercent}%"
        item.status == OfflineItem.STATUS_QUEUED -> stringResource(R.string.offline_queued)
        item.status == OfflineItem.STATUS_PAUSED -> stringResource(R.string.offline_paused) + " ${item.progressPercent}%"
        item.status == OfflineItem.STATUS_FAILED -> stringResource(R.string.offline_failed)
        else -> null
    }
    val poster = item.posterPath?.let { File(it) }?.takeIf { it.exists() }
    com.xxxx.emby_tv.ui.components.BuildItem(
        item = base,
        imgWidth = 200.dp,
        aspectRatio = 0.666f,
        modifier = modifier.fillMaxWidth(),
        isMyLibrary = false,
        serverUrl = "",
        accountName = status,
        onItemClick = onClick,
        onLongClick = onLongClick,
        imageOverride = poster ?: "about:blank",
        showOfflineBadge = false,
    )
}

/** Fork: offline item page/menu, like the online one: resume, play from start, download control, delete. */
@Composable
private fun OfflineItemDialog(item: OfflineItem, onDismiss: () -> Unit, onPlay: (fromStart: Boolean) -> Unit) {
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).dismissOnOutsideTap(onDismiss),
            contentAlignment = popupAlignment()
        ) {
            androidx.tv.material3.Surface(
                modifier = Modifier.popupSize(560.dp, tvMaxHeight = 560.dp).blockTaps(),
                shape = popupShape(20.dp),
                border = com.xxxx.emby_tv.ui.theme.glassStroke()?.let { androidx.tv.material3.Border(it) } ?: androidx.tv.material3.Border.None,
                colors = SurfaceDefaults.colors(containerColor = com.xxxx.emby_tv.ui.theme.panelColor(Color(0xFF1C1C1C)), contentColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Row {
                        Box(
                            modifier = Modifier.width(110.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)).background(glassFill(Color(0xFF2D2D2D), 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val poster = item.posterPath?.let { File(it) }?.takeIf { it.exists() }
                            if (poster != null) AsyncImage(model = poster, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Icon(Icons.Default.Movie, null, tint = Color.Gray)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            item.seriesName?.let { Text(it, fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 1) }
                            Text(
                                (episodeLabel(item)?.let { "$it · " } ?: "") + item.name,
                                fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis
                            )
                            val info = listOfNotNull(
                                item.year?.toString(),
                                item.runTimeTicks?.takeIf { it > 0 }?.let { formatMs(it / 10_000) },
                                item.totalBytes.takeIf { it > 0 }?.let { Formatter.formatFileSize(context, it) }
                            ).joinToString(" · ")
                            Text(info, fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
                            val frac = item.watchedFraction()
                            if (frac > 0f && !item.played) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(2.dp))) {
                                    Box(modifier = Modifier.fillMaxWidth(frac).fillMaxHeight().background(Accent, RoundedCornerShape(2.dp)))
                                }
                            }
                            if (item.status != OfflineItem.STATUS_DONE) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val st = when (item.status) {
                                    OfflineItem.STATUS_DOWNLOADING -> "${item.progressPercent}% · " + Formatter.formatFileSize(context, item.downloadedBytes)
                                    OfflineItem.STATUS_PAUSED -> stringResource(R.string.offline_paused) + " · ${item.progressPercent}%"
                                    OfflineItem.STATUS_FAILED -> stringResource(R.string.offline_failed) + (item.error?.let { " · $it" } ?: "")
                                    else -> stringResource(R.string.offline_queued)
                                }
                                Text(st, fontSize = 13.sp, color = if (item.status == OfflineItem.STATUS_FAILED) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.8f), maxLines = 3)
                            }
                        }
                    }
                    item.overview?.takeIf { it.isNotBlank() }?.let {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(it, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f), maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    val canResume = item.positionMs > 0 && !item.played
                    if (item.status == OfflineItem.STATUS_DONE) {
                        if (canResume) {
                            ActionButton(Icons.Default.PlayArrow, stringResource(R.string.offline_resume_at, formatMs(item.positionMs)), Modifier.focusRequester(focus)) { onPlay(false) }
                            ActionButton(Icons.Default.Replay, stringResource(R.string.offline_from_start)) { onPlay(true) }
                        } else {
                            ActionButton(Icons.Default.PlayArrow, stringResource(R.string.offline_play), Modifier.focusRequester(focus)) { onPlay(true) }
                        }
                    } else {
                        when (item.status) {
                            OfflineItem.STATUS_DOWNLOADING, OfflineItem.STATUS_QUEUED ->
                                ActionButton(Icons.Default.Pause, stringResource(R.string.offline_pause), Modifier.focusRequester(focus)) { OfflineDownloads.pause(context, item.id) }
                            OfflineItem.STATUS_PAUSED ->
                                ActionButton(Icons.Default.PlayArrow, stringResource(R.string.offline_resume), Modifier.focusRequester(focus)) { OfflineDownloads.resume(context, item.id) }
                            else ->
                                ActionButton(Icons.Default.Refresh, stringResource(R.string.offline_retry), Modifier.focusRequester(focus)) { OfflineDownloads.resume(context, item.id) }
                        }
                    }
                    if (item.status == OfflineItem.STATUS_DONE) {
                        ActionButton(Icons.Default.Refresh, stringResource(R.string.offline_redownload)) {
                            OfflineDownloads.redownload(context, item.id)
                            onDismiss()
                        }
                    }
                    ActionButton(Icons.Default.Delete, stringResource(R.string.offline_delete_short), danger = true) {
                        OfflineDownloads.remove(context, item.id)
                        onDismiss()
                    }
                }
            }
        }
    }
}

/** Fork: long press on a series in the downloads: actions for all its episodes. */
@Composable
private fun SeriesGroupDialog(
    episodes: List<OfflineItem>,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onPlay: (String) -> Unit
) {
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val first = episodes.first()
    val sorted = episodes.sortedWith(compareBy<OfflineItem>({ it.seasonNumber ?: 0 }, { it.episodeNumber ?: 0 }))
    val ready = sorted.filter { it.status == OfflineItem.STATUS_DONE }
    // next episode: one in progress, else the first not watched
    val next = ready.firstOrNull { it.positionMs > 0 && !it.played } ?: ready.firstOrNull { !it.played }
    val active = episodes.filter { it.status == OfflineItem.STATUS_DOWNLOADING || it.status == OfflineItem.STATUS_QUEUED }
    val stopped = episodes.filter { it.status == OfflineItem.STATUS_PAUSED || it.status == OfflineItem.STATUS_FAILED }
    var confirmDelete by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).dismissOnOutsideTap(onDismiss),
            contentAlignment = popupAlignment()
        ) {
            androidx.tv.material3.Surface(
                modifier = Modifier.popupSize(480.dp).blockTaps(),
                shape = popupShape(20.dp),
                border = com.xxxx.emby_tv.ui.theme.glassStroke()?.let { androidx.tv.material3.Border(it) } ?: androidx.tv.material3.Border.None,
                colors = SurfaceDefaults.colors(containerColor = com.xxxx.emby_tv.ui.theme.panelColor(Color(0xFF1C1C1C)), contentColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Text(first.seriesName ?: first.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    val total = episodes.sumOf { it.totalBytes }
                    Text(
                        stringResource(R.string.offline_episodes, episodes.size) +
                            (if (total > 0) " · " + Formatter.formatFileSize(context, total) else ""),
                        fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (next != null) {
                        val label = (episodeLabel(next)?.let { "$it · " } ?: "") +
                            if (next.positionMs > 0) stringResource(R.string.offline_resume_at, formatMs(next.positionMs))
                            else stringResource(R.string.offline_play)
                        ActionButton(Icons.Default.PlayArrow, label, Modifier.focusRequester(focus)) { onPlay(next.id) }
                    }
                    ActionButton(
                        Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.offline_open_series),
                        if (next == null) Modifier.focusRequester(focus) else Modifier
                    ) { onOpen() }
                    if (active.isNotEmpty()) {
                        ActionButton(Icons.Default.Pause, stringResource(R.string.offline_pause_all)) {
                            active.forEach { OfflineDownloads.pause(context, it.id) }
                        }
                    }
                    if (stopped.isNotEmpty()) {
                        ActionButton(Icons.Default.Refresh, stringResource(R.string.offline_resume_all)) {
                            stopped.forEach { OfflineDownloads.resume(context, it.id) }
                        }
                    }
                    ActionButton(
                        Icons.Default.Delete,
                        if (confirmDelete) stringResource(R.string.offline_delete_series_confirm) else stringResource(R.string.offline_delete_series),
                        danger = true
                    ) {
                        if (!confirmDelete) confirmDelete = true
                        else {
                            episodes.forEach { OfflineDownloads.remove(context, it.id) }
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp).height(50.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = if (com.xxxx.emby_tv.ui.theme.GlassMode.enabled) 0.14f else 0.08f),
            contentColor = if (danger) Color(0xFFFF8A80) else Color.White,
            focusedContainerColor = glassFocusFill(Color.White),
            focusedContentColor = if (danger) glassDanger(Color(0xFFD32F2F)) else glassFocusText(Color.Black)
        )
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
