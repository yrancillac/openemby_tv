package com.xxxx.emby_tv.ui.components

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import com.xxxx.emby_tv.ui.touch.Surface
import androidx.tv.material3.Text
import androidx.tv.material3.Border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp

import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.Utils
import com.xxxx.emby_tv.data.model.BaseItemDto

private const val LONG_PRESS_MS = 500L

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun BuildItem(
    item: BaseItemDto,
    imgWidth: Dp,
    aspectRatio: Float,
    modifier: Modifier,
    isMyLibrary: Boolean,
    isShowImg17: Boolean = false,
    isShowOverview: Boolean = false,
    serverUrl: String, // 直接接受 serverUrl 而不是 AppModel
    accountName: String? = null,
    isPlaying: Boolean = false,
    onItemClick: () -> Unit,
    onMenuClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    imageOverride: Any? = null,
    showOfflineBadge: Boolean = true,
) {
    // Fork: "downloaded" badge when this item (or an episode of this series) is available offline
    val offlineItems by com.xxxx.emby_tv.data.download.OfflineDownloads.items.collectAsState()
    val isOffline = showOfflineBadge && item.id != null && offlineItems.any {
        it.status == com.xxxx.emby_tv.data.download.OfflineItem.STATUS_DONE &&
            (it.id == item.id || it.seriesId == item.id)
    }
    val glass = com.xxxx.emby_tv.ui.theme.GlassMode.enabled
    val primaryColor = MaterialTheme.colorScheme.secondary
    val isSeries = item.isSeries
    val userData = item.userData
    val isPlayed = userData?.played ?: false
    val itemId = item.id
    val imageTags = item.imageTags
    val primaryTag = imageTags?.get("Primary")

    // Construct Image URL using Utils.getImageUrl
    val imageUrl: Any = imageOverride ?: Utils.getImageUrl(serverUrl, item, isShowImg17)

    // Fork: OK-key long press handled here instead of Surface(onLongClick): on some TVs the
    // Surface still fired onClick when the key was released, which started playback.
    var okDownAt by remember { mutableStateOf(0L) }
    var longPressFired by remember { mutableStateOf(false) }

    // TV 端核心组件：Surface 自动处理焦点缩放、边框和点击
    Surface(
        onClick = onItemClick,
        touchLongClick = onLongClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        border = if (glass) ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, com.xxxx.emby_tv.ui.theme.Glass.stroke)),
            focusedBorder = Border(BorderStroke(2.dp, com.xxxx.emby_tv.ui.theme.Glass.strokeStrong))
        ) else ClickableSurfaceDefaults.border(
            focusedBorder = Border(
                BorderStroke(
                    2.dp,
                    MaterialTheme.colorScheme.onSurface
                )
            )
        ),
        scale = ClickableSurfaceDefaults
            .scale(focusedScale = 1.1f),
        colors = if (glass) ClickableSurfaceDefaults.colors(
            containerColor = com.xxxx.emby_tv.ui.theme.Glass.card,
            focusedContainerColor = com.xxxx.emby_tv.ui.theme.Glass.cardFocused,
            contentColor = Color.White,
            pressedContentColor = Color.White,
            focusedContentColor = Color.White
        ) else ClickableSurfaceDefaults.colors(
            containerColor = Color.Black.copy(alpha = 0.2f),
            focusedContainerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            pressedContentColor = MaterialTheme.colorScheme.secondary,
            focusedContentColor = MaterialTheme.colorScheme.secondary
        ),

        modifier = modifier
            .width(imgWidth)
            //兼容移动端点击  TODO：移除
            // .clickable(interactionSource = null, onClick = onItemClick)
            .wrapContentHeight()
            .onPreviewKeyEvent { keyEvent ->
                if (onLongClick == null) return@onPreviewKeyEvent false
                val isOk = keyEvent.key == Key.DirectionCenter || keyEvent.key == Key.Enter ||
                    keyEvent.key == Key.NumPadEnter
                if (keyEvent.key == Key.Menu && keyEvent.type == KeyEventType.KeyDown) {
                    // Menu key opens the item menu too, like the official app
                    onLongClick()
                    return@onPreviewKeyEvent true
                }
                if (!isOk) return@onPreviewKeyEvent false
                when (keyEvent.type) {
                    KeyEventType.KeyDown -> {
                        if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                            okDownAt = System.currentTimeMillis()
                            longPressFired = false
                        } else if (!longPressFired &&
                            System.currentTimeMillis() - okDownAt >= LONG_PRESS_MS
                        ) {
                            longPressFired = true
                            onLongClick()
                        }
                        true
                    }
                    KeyEventType.KeyUp -> {
                        val held = System.currentTimeMillis() - okDownAt
                        if (okDownAt == 0L) {
                            // Release of a press that started elsewhere (e.g. in a closed dialog)
                        } else if (longPressFired) {
                            // Long press already handled: the release must not click
                        } else if (held >= LONG_PRESS_MS) {
                            onLongClick()
                        } else {
                            onItemClick()
                        }
                        okDownAt = 0L
                        longPressFired = false
                        true
                    }
                    else -> false
                }
            }
            .onKeyEvent { keyEvent ->
                if (onMenuClick != null && keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.Menu -> {
                            onMenuClick()
                            true
                        }
                        Key.Bookmark -> {
                            onMenuClick()
                            true
                        }

                        else -> false
                    }
                } else false
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. 顶部图片区域
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
                    .background(if (glass) com.xxxx.emby_tv.ui.theme.Glass.card else Color(0xFF2D2D2D), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {

                // Fork: AsyncImage instead of SubcomposeAsyncImage (much lighter in long TV rows):
                // no subcomposition and no spinner animation per card while posters load.
                var imageFailed by remember(imageUrl) { mutableStateOf(false) }
                coil3.compose.AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    onSuccess = { imageFailed = false },
                )
                if (imageFailed) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = null,
                        tint = Color.Gray.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                }

                // 账号名称显示
                if (!accountName.isNullOrEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = accountName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .background(primaryColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.playing),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // 播放标记
                if (isSeries || isPlayed) {
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .background(primaryColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isPlayed) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Finished",
                                modifier = Modifier
                                    .size(13.dp)
                                    .align(Alignment.Center),
                                tint = Color.White
                            )
                        }
                        else {
                            Text(
                            text = userData?.unplayedItemCount?.toString() ?: "",
                                color = Color.White,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                if (isOffline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 8.dp, end = 6.dp)
                            .size(22.dp)
                            .background(Color.Black.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DownloadDone,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // 2. 播放进度条
                if (!isSeries && !isMyLibrary) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .height(3.dp)
                            .background(Color.Gray.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction = item.playbackProgress)
                                .background(primaryColor)
                        )
                    }
                }
            }


            // 3. 文字内容区
            Column(
                modifier = Modifier
                    .padding(4.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val title = if (isShowOverview) {
                    item.name
                } else {
                    item.seriesName ?: item.name
                } ?: "Unknown"

                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                if (!isMyLibrary) {
                    val subTitle = if (item.parentIndexNumber != null) {
                        "S${item.parentIndexNumber}:E${item.indexNumber} ${item.name}"
                    } else if (item.type == "Actor") {
                        item.role ?: ""
                    } else {
                        item.productionYear?.toString() ?: "--"
                    }
                    Text(
                        text = subTitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1
                    )
                }

                if (isShowOverview) {
                    Text(
                        text = item.overview ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
