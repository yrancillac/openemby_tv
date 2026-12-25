package com.xxxx.emby_tv.ui.components

import com.xxxx.emby_tv.ui.theme.glassFocusFill
import com.xxxx.emby_tv.ui.touch.blockTaps
import com.xxxx.emby_tv.ui.touch.dismissOnOutsideTap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import com.xxxx.emby_tv.ui.touch.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.data.model.BaseItemDto
import com.xxxx.emby_tv.data.repository.EmbyRepository
import kotlinx.coroutines.launch

private data class ItemAction(
    val icon: ImageVector,
    val label: String,
    val danger: Boolean = false,
    val run: () -> Unit,
)

/**
 * Fork: long-press menu on a media card, with the same actions as the official Emby app.
 *
 * @param onPlay play an item; second argument = start from the beginning
 * @param onOpen open the item's detail page (id)
 * @param onChanged called after an action that changes the item (refresh lists)
 */
@Composable
fun ItemActionsDialog(
    item: BaseItemDto,
    onDismiss: () -> Unit,
    onPlay: (BaseItemDto, Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val repository = remember { EmbyRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    val itemId = item.id ?: return

    // Fresh copy of the item (user data and delete permission may be stale in lists)
    var current by remember { mutableStateOf(item) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(itemId) {
        runCatching { repository.getMediaInfo(itemId) }.getOrNull()?.let {
            if (it.id != null) current = it
        }
    }

    val userData = current.userData ?: item.userData
    val isFavorite = userData?.isFavorite == true
    val isPlayed = userData?.played == true
    val resumeTicks = userData?.playbackPositionTicks ?: 0L
    val isFolderLike = current.isSeries || current.type == "Season" || current.type == "BoxSet"
    // Fork: always offer Delete; the server refuses it when the user lacks the permission
    val canDelete = true

    // The OK key that opened this menu with a long press is released while the menu is
    // already shown; that release must not trigger the focused action (it used to start playback).
    // Actions only run once a key has been pressed inside the menu.
    var keyPressedInMenu by remember { mutableStateOf(false) }

    val doneText = stringResource(R.string.item_action_done)
    val failedText = stringResource(R.string.item_action_failed)

    val deleteFailedText = stringResource(R.string.item_action_delete_failed)
    val addedFmt = stringResource(R.string.offline_added).replace("%1\$d", "%d")
    val alreadyText = stringResource(R.string.offline_already)
    val navController = com.xxxx.emby_tv.ui.LocalAppNavController.current
    LaunchedEffect(Unit) { com.xxxx.emby_tv.data.download.OfflineDownloads.ensureLoaded(context) }
    val offlineItems by com.xxxx.emby_tv.data.download.OfflineDownloads.items.collectAsState()

    fun runAsync(isDelete: Boolean = false, block: suspend () -> Boolean) {
        scope.launch {
            val ok = runCatching { block() }.getOrDefault(false)
            val msg = when {
                ok -> doneText
                isDelete -> deleteFailedText
                else -> failedText
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            if (ok) onChanged()
            onDismiss()
        }
    }

    fun playSmart(fromStart: Boolean) {
        if (current.isSeries || current.type == "Season") {
            val seriesId = current.seriesId ?: itemId
            scope.launch {
                val next = runCatching {
                    repository.getShowsNextUp(seriesId).ifEmpty { repository.getSeriesList(seriesId) }
                }.getOrDefault(emptyList()).firstOrNull()
                onDismiss()
                if (next != null) onPlay(next, fromStart) else onOpen(itemId)
            }
        } else {
            onDismiss()
            onPlay(current, fromStart)
        }
    }

    val actions = buildList {
        if (resumeTicks > 0 && !isFolderLike) {
            add(ItemAction(Icons.Default.PlayArrow, stringResource(R.string.item_action_resume)) { playSmart(false) })
            add(ItemAction(Icons.Default.Replay, stringResource(R.string.item_action_play_from_start)) { playSmart(true) })
        } else {
            add(ItemAction(Icons.Default.PlayArrow, stringResource(R.string.item_action_play)) { playSmart(false) })
        }
        add(ItemAction(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.item_action_open)) {
            onDismiss(); onOpen(itemId)
        })
        val seriesId = current.seriesId
        if (current.type == "Episode" && seriesId != null) {
            add(ItemAction(Icons.Default.Tv, stringResource(R.string.item_action_go_to_series)) {
                onDismiss(); onOpen(seriesId)
            })
        }
        if (isPlayed) {
            add(ItemAction(Icons.Default.CheckCircleOutline, stringResource(R.string.item_action_mark_unplayed)) {
                runAsync { repository.markUnplayed(itemId) }
            })
        } else {
            add(ItemAction(Icons.Default.CheckCircle, stringResource(R.string.item_action_mark_played)) {
                runAsync { repository.markPlayed(itemId) }
            })
        }
        if (isFavorite) {
            add(ItemAction(Icons.Default.Favorite, stringResource(R.string.item_action_remove_favorite)) {
                runAsync { repository.removeFromFavorites(itemId) }
            })
        } else {
            add(ItemAction(Icons.Default.FavoriteBorder, stringResource(R.string.item_action_add_favorite)) {
                runAsync { repository.addToFavorites(itemId) }
            })
        }
        if (resumeTicks > 0) {
            add(ItemAction(Icons.Default.VisibilityOff, stringResource(R.string.item_action_hide_resume)) {
                runAsync { repository.hideFromResume(itemId) }
            })
        }
        // Fork: offline downloads
        val offline = offlineItems.firstOrNull { it.id == itemId }
        val isDownloadable = current.type == "Movie" || current.type == "Episode" || current.type == "Video" ||
            current.type == "MusicVideo"
        if (offline != null && offline.status == com.xxxx.emby_tv.data.download.OfflineItem.STATUS_DONE) {
            add(ItemAction(Icons.Default.DownloadDone, stringResource(R.string.offline_watch_offline)) {
                onDismiss(); navController?.navigate("offline_player/$itemId")
            })
        }
        if (offline != null) {
            if (offline.status != com.xxxx.emby_tv.data.download.OfflineItem.STATUS_DONE) {
                add(ItemAction(Icons.Default.Downloading, stringResource(R.string.offline_in_downloads, offline.progressPercent)) {
                    onDismiss(); navController?.navigate("downloads")
                })
            }
            add(ItemAction(Icons.Default.DeleteOutline, stringResource(R.string.offline_remove)) {
                com.xxxx.emby_tv.data.download.OfflineDownloads.remove(context, itemId)
                onDismiss()
            })
        } else if (isDownloadable || isFolderLike && current.type != "BoxSet") {
            val label = if (isFolderLike) stringResource(R.string.offline_download_all) else stringResource(R.string.offline_download)
            add(ItemAction(Icons.Default.Download, label) {
                scope.launch {
                    val n = runCatching { com.xxxx.emby_tv.data.download.OfflineDownloads.enqueue(context, current) }
                        .getOrDefault(-1)
                    val msg = when {
                        n > 0 -> addedFmt.format(n)
                        n == 0 -> alreadyText
                        else -> failedText
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    onDismiss()
                }
            })
        }
        if (canDelete) {
            add(ItemAction(Icons.Default.Delete, stringResource(R.string.item_action_delete), danger = true) {
                confirmDelete = true
            })
        }
    }

    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(confirmDelete) { runCatching { firstFocus.requestFocus() } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .dismissOnOutsideTap { onDismiss() }
                .onPreviewKeyEvent { event ->
                    if (keyPressedInMenu) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                        // First fresh key press inside the menu: from now on keys work normally
                        keyPressedInMenu = true
                        false
                    } else {
                        // Auto-repeats and the release of the held OK key that opened the menu
                        // must not reach the focused action (it used to start playback)
                        true
                    }
                },
            contentAlignment = popupAlignment(tv = Alignment.CenterEnd)
        ) {
            Surface(
                modifier = Modifier
                    .then(if (com.xxxx.emby_tv.ui.LocalIsTv.current) Modifier.padding(24.dp) else Modifier)
                    .popupSize(420.dp)
                    .blockTaps(),
                shape = popupShape(16.dp),
                border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))),
                colors = SurfaceDefaults.colors(
                    containerColor = com.xxxx.emby_tv.ui.theme.panelColor(Color(0xFF1B1B22).copy(alpha = 0.97f)),
                    contentColor = Color.White
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = current.seriesName?.takeIf { current.type == "Episode" }?.let { "$it · ${current.name ?: ""}" }
                            ?: (current.name ?: ""),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (confirmDelete) {
                        Text(
                            text = stringResource(R.string.item_action_delete_confirm),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ActionRow(
                            ItemAction(Icons.Default.Delete, stringResource(R.string.item_action_delete), danger = true) {
                                runAsync(isDelete = true) { repository.deleteItem(itemId) }
                            },
                            Modifier.focusRequester(firstFocus)
                        )
                        ActionRow(
                            ItemAction(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.cancel)) {
                                confirmDelete = false
                            }
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemsIndexed(actions) { index, action ->
                                ActionRow(
                                    action,
                                    if (index == 0) Modifier.focusRequester(firstFocus) else Modifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(action: ItemAction, modifier: Modifier = Modifier) {
    Surface(
        onClick = action.run,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = if (action.danger) Color(0xFFFF6B6B) else Color.White,
            focusedContainerColor = glassFocusFill(Color.White),
            focusedContentColor = if (action.danger) com.xxxx.emby_tv.ui.theme.glassDanger(Color(0xFFD32F2F)) else com.xxxx.emby_tv.ui.theme.glassFocusText(Color.Black)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(action.icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Text(action.label, fontSize = 16.sp, maxLines = 1)
        }
    }
}
