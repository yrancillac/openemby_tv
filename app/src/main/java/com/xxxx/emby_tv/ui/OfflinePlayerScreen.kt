package com.xxxx.emby_tv.ui

import com.xxxx.emby_tv.ui.theme.glassFocusText
import com.xxxx.emby_tv.ui.theme.glassFocusFill
import com.xxxx.emby_tv.ui.components.popupSize
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xxxx.emby_tv.ui.touch.touchClickable
import com.xxxx.emby_tv.ui.touch.dismissOnOutsideTap
import com.xxxx.emby_tv.ui.touch.blockTaps
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.ui.PlayerView
import com.xxxx.emby_tv.data.download.OfflineDownloads
import kotlinx.coroutines.delay
import java.io.File

/**
 * Fork: player for downloaded files. Works without any network. Uses Media3's standard
 * PlayerView, which supports both touch (tablet) and the D-pad (TV), with audio / subtitle
 * track selection in its settings button.
 */
@OptIn(UnstableApi::class)
@Composable
fun OfflinePlayerScreen(itemId: String, onExit: () -> Unit, onOpenItem: (String) -> Unit = {}) {
    ImmersivePlayback()
    val context = LocalContext.current
    LaunchedEffect(Unit) { OfflineDownloads.ensureLoaded(context) }
    val entry = remember(itemId) { OfflineDownloads.ensureLoaded(context); OfflineDownloads.get(itemId) }
    val file = entry?.filePath?.let { File(it) }?.takeIf { it.exists() }
    if (entry == null || file == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }

    var ffmpegAudioFirst by remember { mutableStateOf(false) }

    fun buildPlayer(preferFfmpegAudio: Boolean): ExoPlayer {
        val renderers = object : DefaultRenderersFactory(context) {
            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>
            ) {
                val mode = if (preferFfmpegAudio) EXTENSION_RENDERER_MODE_PREFER else extensionRendererMode
                super.buildAudioRenderers(
                    context, mode, mediaCodecSelector, enableDecoderFallback, audioSink, eventHandler, eventListener, out
                )
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)

        val subs = entry.subtitlePaths.filter { File(it.path).exists() }.map { s ->
            MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(File(s.path)))
                .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                .setLanguage(s.language)
                .setLabel(s.title ?: s.language)
                .build()
        }
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(file))
            .setSubtitleConfigurations(subs)
            .build()
        return ExoPlayer.Builder(context, renderers).build().apply {
            setMediaItem(mediaItem, OfflineDownloads.get(itemId)?.positionMs ?: 0L)
            prepare()
            playWhenReady = true
        }
    }

    var player by remember { mutableStateOf(buildPlayer(false)) }

    fun saveProgress(p: Player) {
        val dur = p.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
        if (p.currentPosition > 0) OfflineDownloads.savePosition(context, itemId, p.currentPosition, dur)
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val fmt = (error as? ExoPlaybackException)?.rendererFormat
                val audioFailed = fmt?.sampleMimeType?.startsWith("audio/") == true
                if (audioFailed && !ffmpegAudioFirst) {
                    // The device can't decode this audio track: retry with the built-in FFmpeg decoder
                    ffmpegAudioFirst = true
                    val pos = player.currentPosition
                    player.release()
                    player = buildPlayer(true).also { it.seekTo(pos) }
                } else {
                    // Fork: a parsing / IO error on a local file means the download was interrupted
                    val damaged = error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                        error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                        error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED
                    val msg = if (damaged) context.getString(com.xxxx.emby_tv.R.string.offline_damaged)
                              else "${error.errorCodeName}: ${error.cause?.message ?: ""}".take(200)
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    saveProgress(player)
                    onExit()
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
        }
    }

    // Save the position regularly and when leaving
    LaunchedEffect(player) {
        while (true) {
            delay(10_000)
            if (player.isPlaying) saveProgress(player)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            saveProgress(player)
            player.release()
        }
    }

    // ---- Fork: same controls as the online player (EmbyOsd), plus offline panels ----
    var osdVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableStateOf(0) }
    var panel by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var buffered by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var speed by remember { mutableStateOf(1f) }
    var resizeMode by remember { mutableStateOf(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    val playFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val rootFocus = remember { androidx.compose.ui.focus.FocusRequester() }

    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition
            duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: ((entry.runTimeTicks ?: 0L) / 10_000)
            buffered = player.bufferedPosition
            isPlaying = player.isPlaying
            delay(500)
        }
    }
    LaunchedEffect(osdVisible, interaction, isPlaying, panel) {
        if (osdVisible && isPlaying && panel == null) {
            delay(5_000)
            osdVisible = false
        }
    }
    LaunchedEffect(osdVisible) { if (!osdVisible) runCatching { rootFocus.requestFocus() } }
    androidx.activity.compose.BackHandler(enabled = osdVisible) { osdVisible = false }

    // Other downloaded episodes of the same series, for previous / next
    val siblings = remember(itemId) {
        val sid = entry.seriesId
        if (entry.type != "Episode" || sid == null) emptyList()
        else OfflineDownloads.items.value
            .filter { it.seriesId == sid && it.status == com.xxxx.emby_tv.data.download.OfflineItem.STATUS_DONE }
            .sortedWith(compareBy({ it.seasonNumber ?: 0 }, { it.episodeNumber ?: 0 }))
    }
    val idx = siblings.indexOfFirst { it.id == itemId }
    fun openSibling(delta: Int) {
        val target = siblings.getOrNull(idx + delta) ?: return
        saveProgress(player)
        onOpenItem(target.id)
    }

    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
                interaction++
                if (!osdVisible && panel == null) {
                    when (ev.key) {
                        androidx.compose.ui.input.key.Key.DirectionLeft -> { player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); true }
                        androidx.compose.ui.input.key.Key.DirectionRight -> { player.seekTo(player.currentPosition + 30_000); true }
                        androidx.compose.ui.input.key.Key.MediaPlayPause -> { if (player.isPlaying) player.pause() else player.play(); true }
                        androidx.compose.ui.input.key.Key.Back -> false
                        else -> { osdVisible = true; true }
                    }
                } else false
            }
            .touchClickable { interaction++; osdVisible = !osdVisible }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    this.player = player
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
                view.resizeMode = resizeMode
            }
        )
        if (osdVisible) {
            com.xxxx.emby_tv.ui.components.EmbyOsd(
                title = entry.seriesName ?: entry.name,
                subtitle = if (entry.type == "Episode" && entry.episodeNumber != null)
                    "S${entry.seasonNumber ?: 0}:E${entry.episodeNumber} ${entry.name}" else entry.year?.toString(),
                position = position,
                duration = duration,
                buffered = buffered,
                isPlaying = isPlaying,
                isSeries = siblings.size > 1,
                isFavorite = false,
                playbackSpeed = speed,
                playFocusRequester = playFocus,
                onPlayPause = { interaction++; if (player.isPlaying) player.pause() else player.play() },
                onSeekBy = { d -> interaction++; player.seekTo((player.currentPosition + d).coerceIn(0L, maxOf(0L, player.duration))) },
                onPrevious = { openSibling(-1) },
                onNext = { openSibling(1) },
                onOpenPanel = { tab -> panel = if (tab == "Correction") "Settings" else tab },
                onToggleFavorite = {},
                onShowStats = { panel = "Info" },
                onStop = { onExit() },
            )
        }
        panel?.let { tab ->
            OfflinePanel(
                tab = tab,
                player = player,
                entry = entry,
                siblings = siblings,
                speed = speed,
                resizeMode = resizeMode,
                onSpeed = { speed = it; player.setPlaybackSpeed(it) },
                onResize = { resizeMode = it },
                onOpenItem = { id -> panel = null; saveProgress(player); onOpenItem(id) },
                onDismiss = { panel = null; interaction++ }
            )
        }
    }
}

/** Fork: simple panels for the offline player: audio, subtitles, episodes, settings, info. */
@OptIn(UnstableApi::class)
@Composable
private fun OfflinePanel(
    tab: String,
    player: ExoPlayer,
    entry: com.xxxx.emby_tv.data.download.OfflineItem,
    siblings: List<com.xxxx.emby_tv.data.download.OfflineItem>,
    speed: Float,
    resizeMode: Int,
    onSpeed: (Float) -> Unit,
    onResize: (Int) -> Unit,
    onOpenItem: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    data class Opt(val label: String, val selected: Boolean, val onClick: () -> Unit)
    val tracks = player.currentTracks
    fun trackOpts(type: Int, withOff: Boolean): List<Opt> {
        val list = mutableListOf<Opt>()
        val groups = tracks.groups.filter { it.type == type }
        if (withOff) {
            val off = player.trackSelectionParameters.disabledTrackTypes.contains(type) || groups.none { it.isSelected }
            list += Opt(context.getString(com.xxxx.emby_tv.R.string.offline_off), off) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(type, true).build()
            }
        }
        groups.forEach { g ->
            for (i in 0 until g.length) {
                val f = g.getTrackFormat(i)
                val name = listOfNotNull(
                    f.label,
                    f.language?.let { java.util.Locale(it).displayLanguage.takeIf { d -> d.isNotBlank() } ?: it },
                    f.sampleMimeType?.substringAfter("/")?.uppercase(),
                    f.channelCount.takeIf { it > 0 }?.let { "${it}ch" }
                ).distinct().joinToString(" · ").ifBlank { "#${list.size + 1}" }
                list += Opt(name, g.isTrackSelected(i)) {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(type, false)
                        .setOverrideForType(androidx.media3.common.TrackSelectionOverride(g.mediaTrackGroup, i))
                        .build()
                }
            }
        }
        return list
    }
    val title: String
    val opts: List<Opt>
    when (tab) {
        "Audio" -> { title = context.getString(com.xxxx.emby_tv.R.string.audio_label); opts = trackOpts(C.TRACK_TYPE_AUDIO, false) }
        "Subtitles" -> { title = context.getString(com.xxxx.emby_tv.R.string.subtitles); opts = trackOpts(C.TRACK_TYPE_TEXT, true) }
        "Episodes" -> {
            title = context.getString(com.xxxx.emby_tv.R.string.episodes)
            opts = siblings.map { e ->
                Opt("S${e.seasonNumber ?: 0}:E${e.episodeNumber ?: 0} · ${e.name}", e.id == entry.id) { if (e.id != entry.id) onOpenItem(e.id) }
            }
        }
        "Info" -> {
            title = context.getString(com.xxxx.emby_tv.R.string.osd_stats)
            val v = player.videoFormat; val a = player.audioFormat
            val lines = listOfNotNull(
                entry.container?.uppercase(),
                v?.let { "${it.width}×${it.height} · ${it.sampleMimeType?.substringAfter("/")} · ${it.frameRate.takeIf { r -> r > 0 }?.let { r -> "%.2f fps".format(r) } ?: ""}" },
                a?.let { "${it.sampleMimeType?.substringAfter("/")} · ${it.channelCount}ch · ${it.sampleRate} Hz" },
                android.text.format.Formatter.formatFileSize(context, entry.totalBytes),
                context.getString(com.xxxx.emby_tv.R.string.offline_local_file)
            )
            opts = lines.map { Opt(it, false) {} }
        }
        else -> {
            title = context.getString(com.xxxx.emby_tv.R.string.osd_settings)
            val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
            opts = speeds.map { sp -> Opt(context.getString(com.xxxx.emby_tv.R.string.offline_speed, if (sp == 1f) "1×" else "${sp}×"), sp == speed) { onSpeed(sp) } } +
                listOf(
                    Opt(context.getString(com.xxxx.emby_tv.R.string.offline_fit), resizeMode == androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) { onResize(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) },
                    Opt(context.getString(com.xxxx.emby_tv.R.string.offline_zoom), resizeMode == androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM) { onResize(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM) },
                )
        }
    }
    val firstFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(tab) { delay(50); runCatching { firstFocus.requestFocus() } }
    val portrait = isTouchPortrait()
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().dismissOnOutsideTap(onDismiss),
            contentAlignment = com.xxxx.emby_tv.ui.components.popupAlignment(tv = androidx.compose.ui.Alignment.CenterEnd)
        ) {
            androidx.tv.material3.Surface(
                modifier = Modifier
                    .then(if (portrait) Modifier.popupSize(380.dp) else Modifier.fillMaxHeight().width(380.dp))
                    .blockTaps(),
                shape = if (portrait) com.xxxx.emby_tv.ui.components.popupShape(20.dp)
                    else androidx.compose.foundation.shape.RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                colors = androidx.tv.material3.SurfaceDefaults.colors(containerColor = com.xxxx.emby_tv.ui.theme.panelColor(Color(0xF2161616)), contentColor = Color.White)
            ) {
                androidx.compose.foundation.lazy.LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        androidx.tv.material3.Text(title, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 10.dp))
                    }
                    items(opts.size) { i ->
                        val o = opts[i]
                        com.xxxx.emby_tv.ui.touch.Surface(
                            onClick = { o.onClick(); if (tab != "Info") onDismiss() },
                            modifier = Modifier.fillMaxWidth().let { if (i == 0) it.focusRequester(firstFocus) else it },
                            shape = androidx.tv.material3.ClickableSurfaceDefaults.shape(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
                            colors = androidx.tv.material3.ClickableSurfaceDefaults.colors(
                                containerColor = if (o.selected) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                                contentColor = Color.White,
                                focusedContainerColor = glassFocusFill(Color.White),
                                focusedContentColor = glassFocusText(Color.Black)
                            )
                        ) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                androidx.tv.material3.Text(o.label, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 2)
                                if (o.selected) androidx.tv.material3.Icon(
                                    androidx.compose.material.icons.Icons.Default.Check, null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
