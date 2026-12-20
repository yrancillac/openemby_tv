package com.xxxx.emby_tv.ui

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.background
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
fun OfflinePlayerScreen(itemId: String, onExit: () -> Unit) {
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
                    Toast.makeText(context, "${error.errorCodeName}: ${error.cause?.message ?: ""}".take(200), Toast.LENGTH_LONG).show()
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

    AndroidView(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                useController = true
                controllerAutoShow = true
                setShowSubtitleButton(true)
                setShowNextButton(false)
                setShowPreviousButton(false)
                keepScreenOn = true
                isFocusable = true
                isFocusableInTouchMode = true
                this.player = player
                requestFocus()
            }
        },
        update = { view ->
            if (view.player !== player) view.player = player
        }
    )
}
