package com.xxxx.emby_tv.ui.components

import androidx.compose.ui.text.style.TextOverflow
import com.xxxx.emby_tv.ui.isTouchPortrait
import com.xxxx.emby_tv.ui.LocalIsTv
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.focusable
import androidx.compose.foundation.border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import com.xxxx.emby_tv.ui.touch.Surface
import androidx.tv.material3.Text
import com.xxxx.emby_tv.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fork: playback controls laid out like the official Emby app.
 * Title at the top, then at the bottom a seek bar and a row of round buttons:
 * transport controls on the left, audio / subtitles / settings / info on the right.
 */
@Composable
fun EmbyOsd(
    title: String,
    subtitle: String?,
    position: Long,
    duration: Long,
    buffered: Long,
    isPlaying: Boolean,
    isSeries: Boolean,
    isFavorite: Boolean,
    playbackSpeed: Float,
    playFocusRequester: FocusRequester,
    onPlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPanel: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onStop: () -> Unit = {},
    onShowStats: () -> Unit,
) {
    LaunchedEffect(Unit) {
        runCatching { playFocusRequester.requestFocus() }
    }

    val portrait = isTouchPortrait()
    val side = if (portrait) 20.dp else 48.dp
    val small = if (portrait) 17.sp else 14.sp
    Box(modifier = Modifier.fillMaxSize()) {
        // Top scrim + title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = side, vertical = if (portrait) 20.dp else 32.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = if (portrait) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val clock = remember(position / 30_000) {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = clock, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
        }

        // Bottom scrim + controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .padding(start = side, end = side, top = 80.dp, bottom = if (portrait) 20.dp else 32.dp)
        ) {
            SeekBar(position, duration, buffered, onSeekBy)

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(formatTime(position), color = Color.White, fontSize = small)
                Spacer(modifier = Modifier.weight(1f))
                val endsAt = remember(position / 30_000, duration, playbackSpeed) {
                    val remainingMs = ((duration - position).coerceAtLeast(0) / playbackSpeed).toLong()
                    SimpleDateFormat("HH:mm", Locale.getDefault())
                        .format(Date(System.currentTimeMillis() + remainingMs))
                }
                if (duration > 0) {
                    Text(
                        text = stringResource(R.string.osd_ends_at, endsAt),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = small
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("-" + formatTime(duration - position), color = Color.White, fontSize = small)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val transport: @Composable () -> Unit = {
                if (isSeries) {
                    OsdButton(Icons.Default.SkipPrevious, stringResource(R.string.osd_previous), onClick = onPrevious)
                }
                OsdButton(Icons.Default.Replay10, stringResource(R.string.osd_rewind)) { onSeekBy(-10_000) }
                OsdButton(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    stringResource(R.string.osd_play_pause),
                    big = true,
                    modifier = Modifier.focusRequester(playFocusRequester),
                    onClick = onPlayPause
                )
                OsdButton(Icons.Default.Stop, stringResource(R.string.osd_stop), onClick = onStop)
                OsdButton(Icons.Default.Forward30, stringResource(R.string.osd_forward)) { onSeekBy(30_000) }
                if (isSeries) {
                    OsdButton(Icons.Default.SkipNext, stringResource(R.string.osd_next), onClick = onNext)
                }
            }
            val panels: @Composable () -> Unit = {
                if (isSeries) {
                    OsdButton(Icons.AutoMirrored.Filled.FormatListBulleted, stringResource(R.string.episodes)) {
                        onOpenPanel("Episodes")
                    }
                }
                OsdButton(Icons.Default.Audiotrack, stringResource(R.string.audio_label)) { onOpenPanel("Audio") }
                OsdButton(Icons.Default.Subtitles, stringResource(R.string.subtitles)) { onOpenPanel("Subtitles") }
                OsdButton(Icons.Default.Info, stringResource(R.string.osd_stats), onClick = onShowStats)
                OsdButton(Icons.Default.Settings, stringResource(R.string.osd_settings)) { onOpenPanel("Correction") }
            }

            if (portrait) {
                // Fork: upright phone / tablet: two centred rows, all the buttons don't fit on one
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) { transport() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) { panels() }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    transport()
                    Spacer(modifier = Modifier.weight(1f))
                    panels()
                }
            }
        }
    }
}

/** Focusable progress bar: left/right seek by 10 s while it has focus. */
@Composable
private fun SeekBar(position: Long, duration: Long, buffered: Long, onSeekBy: (Long) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val isTv = LocalIsTv.current
    val barHeight = if (focused || !isTv) 8.dp else 4.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTv) 20.dp else 40.dp) // easier to hit with a finger
            .onFocusChanged { focused = it.isFocused }
            // Fork: tap on the bar (touch screen) jumps to that point
            .pointerInput(duration, position) {
                detectTapGestures { offset ->
                    if (duration > 0 && size.width > 0) {
                        val target = (offset.x / size.width * duration).toLong()
                        onSeekBy(target - position)
                    }
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> { onSeekBy(-10_000); true }
                    Key.DirectionRight -> { onSeekBy(10_000); true }
                    else -> false
                }
            }
            .focusable(),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
        ) {
            if (duration > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((buffered.toFloat() / duration).coerceIn(0f, 1f))
                        .background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((position.toFloat() / duration).coerceIn(0f, 1f))
                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun OsdButton(
    icon: ImageVector,
    label: String,
    big: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val portrait = isTouchPortrait()
    val size = if (portrait) (if (big) 76.dp else 60.dp) else (if (big) 64.dp else 52.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 6.dp)
    ) {
        Surface(
            onClick = onClick,
            modifier = modifier
                .size(size)
                .onFocusChanged { focused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.White.copy(alpha = 0.12f),
                contentColor = Color.White,
                focusedContainerColor = com.xxxx.emby_tv.ui.theme.glassFocusFill(Color.White),
                focusedContentColor = com.xxxx.emby_tv.ui.theme.glassFocusText(Color.Black)
            )
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, modifier = Modifier.size(size * 0.55f))
            }
        }
        // Label only under the focused button, like the official app
        Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) {
            if (focused) {
                Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0) / 1000)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
