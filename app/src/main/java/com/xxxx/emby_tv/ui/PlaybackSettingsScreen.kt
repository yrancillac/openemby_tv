package com.xxxx.emby_tv.ui

import com.xxxx.emby_tv.ui.theme.glassFocusText
import com.xxxx.emby_tv.ui.theme.glassFocusFill
import com.xxxx.emby_tv.ui.theme.glassFill
import androidx.compose.foundation.layout.ColumnScope
import com.xxxx.emby_tv.ui.components.MobilePage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import com.xxxx.emby_tv.ui.touch.Surface
import androidx.tv.material3.Text
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.data.local.PreferencesManager
import com.xxxx.emby_tv.data.repository.EmbyRepository
import com.xxxx.emby_tv.ui.components.BufferSettingRow
import com.xxxx.emby_tv.ui.components.IntroMarkerSection
import com.xxxx.emby_tv.ui.components.MarkerLibraryState
import com.xxxx.emby_tv.ui.components.MarkerLoadStatus
import com.xxxx.emby_tv.ui.components.toMarkerLibraries
import com.xxxx.emby_tv.util.ExternalPlayerHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 播放设置页（样式对齐账号管理页：居中卡片 + 白底黑字聚焦）
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlaybackSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }

    // 外部播放器偏好：0 从不 / 1 总是 / 2 仅杜比视界
    var externalMode by remember { mutableIntStateOf(prefs.externalPlayerMode) }
    var preferredPlayerPkg by remember { mutableStateOf(prefs.preferredExternalPlayerPackage) }
    var players by remember { mutableStateOf<List<ExternalPlayerHelper.PlayerOption>>(emptyList()) }

    // 多片源版本优先：0 杜比视界优先 / 1 HDR优先 / 2 流畅优先 / 3 默认排序
    var sourcePref by remember { mutableIntStateOf(prefs.sourcePreference) }

    // Fork: compatibility options
    var audioMode by remember { mutableIntStateOf(prefs.audioOutputMode) }
    var tunnelingOn by remember { mutableStateOf(prefs.tunnelingEnabled) }
    var maxBitrate by remember { mutableIntStateOf(prefs.maxBitrateMbps) }

    // 跳过片头
    var autoSkipIntro by remember { mutableStateOf(prefs.autoSkipIntro) }

    // 标记片头（服务端媒体库设置）
    var markerLibraries by remember { mutableStateOf<List<MarkerLibraryState>>(emptyList()) }
    var markerStatus by remember { mutableStateOf<MarkerLoadStatus>(MarkerLoadStatus.Loading) }

    LaunchedEffect(Unit) {
        try {
            val libs = toMarkerLibraries(EmbyRepository.getInstance(context).getVirtualFolders())
            if (libs.isEmpty()) {
                markerStatus = MarkerLoadStatus.NoLibraries
            } else {
                markerLibraries = libs
                markerStatus = MarkerLoadStatus.Loaded
            }
        } catch (e: Exception) {
            // 4xx：权限不足（需管理员）；其他：网络/服务异常
            markerStatus = if (e.message?.contains("HTTP Error: 4") == true) {
                MarkerLoadStatus.Denied
            } else {
                MarkerLoadStatus.Failed
            }
        }
    }

    // 缓冲设置
    var minBufferMs by remember { mutableIntStateOf(prefs.minBufferMs) }
    var maxBufferMs by remember { mutableIntStateOf(prefs.maxBufferMs) }
    var playbackBufferMs by remember { mutableIntStateOf(prefs.playbackBufferMs) }
    var rebufferMs by remember { mutableIntStateOf(prefs.rebufferMs) }
    var bufferSizeBytes by remember { mutableIntStateOf(prefs.bufferSizeBytes) }

    val firstFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150)
        try {
            firstFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
        players = withContext(Dispatchers.IO) {
            ExternalPlayerHelper.queryPlayers(context)
        }
    }

    // Fork: the list is shared by the TV card and the full-width page on phones and tablets
    val options: @Composable ColumnScope.() -> Unit = {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ===== Fork: audio output =====
                    item { SectionTitle(stringResource(R.string.fork_audio_output)) }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.fork_audio_auto),
                            isSelected = audioMode == PreferencesManager.AUDIO_MODE_AUTO,
                            isFirst = true,
                            focusRequester = firstFocusRequester
                        ) {
                            audioMode = PreferencesManager.AUDIO_MODE_AUTO
                            prefs.audioOutputMode = audioMode
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.fork_audio_pcm),
                            isSelected = audioMode == PreferencesManager.AUDIO_MODE_PCM
                        ) {
                            audioMode = PreferencesManager.AUDIO_MODE_PCM
                            prefs.audioOutputMode = audioMode
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.fork_audio_server),
                            isSelected = audioMode == PreferencesManager.AUDIO_MODE_SERVER
                        ) {
                            audioMode = PreferencesManager.AUDIO_MODE_SERVER
                            prefs.audioOutputMode = audioMode
                        }
                    }

                    // ===== Fork: tunneling =====
                    item { SectionTitle(stringResource(R.string.fork_tunneling)) }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.fork_tunneling_off),
                            isSelected = !tunnelingOn
                        ) {
                            tunnelingOn = false
                            prefs.tunnelingEnabled = false
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.fork_tunneling_on),
                            isSelected = tunnelingOn
                        ) {
                            tunnelingOn = true
                            prefs.tunnelingEnabled = true
                        }
                    }

                    // ===== Fork: max streaming quality =====
                    item { SectionTitle(stringResource(R.string.fork_max_quality)) }
                    items(PreferencesManager.MAX_BITRATE_OPTIONS) { mbps ->
                        SettingOptionRow(
                            title = if (mbps == 0) stringResource(R.string.fork_quality_original)
                            else stringResource(R.string.fork_quality_mbps, mbps),
                            isSelected = maxBitrate == mbps
                        ) {
                            maxBitrate = mbps
                            prefs.maxBitrateMbps = mbps
                        }
                    }

                    // ===== 外部播放器偏好 =====
                    item { SectionTitle(stringResource(R.string.external_player_preference)) }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.external_player_never),
                            isSelected = externalMode == 0
                        ) {
                            externalMode = 0
                            prefs.externalPlayerMode = 0
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.external_player_always),
                            isSelected = externalMode == 1
                        ) {
                            externalMode = 1
                            prefs.externalPlayerMode = 1
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.external_player_dv_only),
                            isSelected = externalMode == 2
                        ) {
                            externalMode = 2
                            prefs.externalPlayerMode = 2
                        }
                    }

                    // ===== 默认外部播放器 =====
                    item { SectionTitle(stringResource(R.string.default_external_player)) }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.external_player_system),
                            isSelected = preferredPlayerPkg.isEmpty()
                        ) {
                            preferredPlayerPkg = ""
                            prefs.preferredExternalPlayerPackage = ""
                        }
                    }
                    items(players) { player ->
                        SettingOptionRow(
                            title = player.label,
                            isSelected = preferredPlayerPkg == player.packageName
                        ) {
                            preferredPlayerPkg = player.packageName ?: ""
                            prefs.preferredExternalPlayerPackage = preferredPlayerPkg
                        }
                    }

                    // ===== 多片源版本优先 =====
                    item { SectionTitle(stringResource(R.string.source_preference)) }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.source_pref_dv_first),
                            isSelected = sourcePref == 0
                        ) {
                            sourcePref = 0
                            prefs.sourcePreference = 0
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.source_pref_hdr_first),
                            isSelected = sourcePref == 1
                        ) {
                            sourcePref = 1
                            prefs.sourcePreference = 1
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.source_pref_smooth),
                            isSelected = sourcePref == 2
                        ) {
                            sourcePref = 2
                            prefs.sourcePreference = 2
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.source_pref_default),
                            isSelected = sourcePref == 3
                        ) {
                            sourcePref = 3
                            prefs.sourcePreference = 3
                        }
                    }

                    // ===== 跳过片头 =====
                    item { SectionTitle(stringResource(R.string.skip_intro)) }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.manual_skip_intro),
                            isSelected = !autoSkipIntro
                        ) {
                            autoSkipIntro = false
                            prefs.autoSkipIntro = false
                        }
                    }
                    item {
                        SettingOptionRow(
                            title = stringResource(R.string.auto_skip_intro),
                            isSelected = autoSkipIntro
                        ) {
                            autoSkipIntro = true
                            prefs.autoSkipIntro = true
                        }
                    }

                    // ===== 标记片头（服务端） =====
                    item { SectionTitle(stringResource(R.string.intro_marker_section)) }
                    when (markerStatus) {
                        MarkerLoadStatus.Loading -> {
                            item { MarkerDescText(stringResource(R.string.intro_marker_loading)) }
                        }
                        MarkerLoadStatus.Denied -> {
                            item { MarkerDescText(stringResource(R.string.intro_marker_need_admin)) }
                        }
                        MarkerLoadStatus.Failed -> {
                            item { MarkerDescText(stringResource(R.string.intro_marker_load_failed)) }
                        }
                        MarkerLoadStatus.NoLibraries -> {
                            item { MarkerDescText(stringResource(R.string.intro_marker_no_libraries)) }
                        }
                        MarkerLoadStatus.Loaded -> {
                            item {
                                IntroMarkerSection(
                                    libraries = markerLibraries,
                                    onUpdateLibrary = { itemId, update ->
                                        markerLibraries = markerLibraries.map {
                                            if (it.itemId == itemId) update(it) else it
                                        }
                                    },
                                    showDescription = true,
                                    rowSpacing = 8.dp,
                                    optionRow = { label, selected, onClick ->
                                        SettingOptionRow(
                                            title = label,
                                            isSelected = selected,
                                            onClick = onClick
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // ===== 缓冲设置 =====
                    item { SectionTitle(stringResource(R.string.buffer_settings)) }
                    item {
                        BufferSettingRow(
                            nameResId = R.string.min_buffer,
                            descResId = R.string.min_buffer_desc,
                            recommendResId = R.string.min_buffer_recommend,
                            options = listOf(15_000, 20_000, 30_000, 45_000, 60_000, 90_000, 120_000),
                            currentValue = minBufferMs,
                            onValueChange = {
                                minBufferMs = it
                                prefs.minBufferMs = it
                            },
                            formatResId = R.string.seconds
                        )
                    }
                    item {
                        BufferSettingRow(
                            nameResId = R.string.max_buffer,
                            descResId = R.string.max_buffer_desc,
                            recommendResId = R.string.max_buffer_recommend,
                            options = listOf(30_000, 60_000, 90_000, 120_000, 180_000, 300_000),
                            currentValue = maxBufferMs,
                            onValueChange = {
                                maxBufferMs = it
                                prefs.maxBufferMs = it
                            },
                            formatResId = R.string.seconds
                        )
                    }
                    item {
                        BufferSettingRow(
                            nameResId = R.string.playback_buffer,
                            descResId = R.string.playback_buffer_desc,
                            recommendResId = R.string.playback_buffer_recommend,
                            options = listOf(1_000, 2_000, 3_000, 5_000, 8_000, 10_000),
                            currentValue = playbackBufferMs,
                            onValueChange = {
                                playbackBufferMs = it
                                prefs.playbackBufferMs = it
                            },
                            formatResId = R.string.seconds
                        )
                    }
                    item {
                        BufferSettingRow(
                            nameResId = R.string.rebuffer,
                            descResId = R.string.rebuffer_desc,
                            recommendResId = R.string.rebuffer_recommend,
                            options = listOf(3_000, 5_000, 8_000, 10_000, 15_000, 20_000),
                            currentValue = rebufferMs,
                            onValueChange = {
                                rebufferMs = it
                                prefs.rebufferMs = it
                            },
                            formatResId = R.string.seconds
                        )
                    }
                    item {
                        BufferSettingRow(
                            nameResId = R.string.buffer_size,
                            descResId = R.string.buffer_size_desc,
                            recommendResId = R.string.buffer_size_recommend,
                            options = listOf(32_768_000, 65_536_000, 134_217_728, 268_435_456, 536_870_912),
                            currentValue = bufferSizeBytes,
                            onValueChange = {
                                bufferSizeBytes = it
                                prefs.bufferSizeBytes = it
                            },
                            formatResId = R.string.mega_bytes
                        )
                    }
                    item {
                        // 重置默认（账号页按钮样式：聚焦白底黑字）
                        Surface(
                            onClick = {
                                val defaults = prefs.getBufferDefaults()
                                minBufferMs = defaults.minBufferMs
                                maxBufferMs = defaults.maxBufferMs
                                playbackBufferMs = defaults.playbackBufferMs
                                rebufferMs = defaults.rebufferMs
                                bufferSizeBytes = defaults.bufferSizeBytes
                                prefs.resetBufferDefaults()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))),
                                focusedBorder = Border(BorderStroke(2.dp, Color.White))
                            ),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color.White.copy(alpha = 0.08f),
                                focusedContainerColor = glassFocusFill(Color.White.copy(alpha = 0.95f)),
                                contentColor = Color.White,
                                focusedContentColor = glassFocusText(Color.Black)
                            )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.reset_default),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
    }

    if (!LocalIsTv.current) {
        MobilePage(title = stringResource(R.string.playback_settings), onBack = onBack, scroll = false, content = options)
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onKeyEvent { event ->
                if (event.key == Key.Back && event.type == KeyEventType.KeyUp) {
                    onBack()
                    true
                } else false
            },
        contentAlignment = Alignment.Center
    ) {
        // 主卡片容器（同账号页）
        Surface(
            modifier = Modifier
                .width(700.dp)
                .heightIn(min = 400.dp, max = 620.dp),
            shape = RoundedCornerShape(24.dp),
            border = com.xxxx.emby_tv.ui.theme.glassStroke()?.let { androidx.tv.material3.Border(it) } ?: androidx.tv.material3.Border.None,
            colors = androidx.tv.material3.SurfaceDefaults.colors(
                containerColor = com.xxxx.emby_tv.ui.theme.panelColor(Color(0xFF161616).copy(alpha = 0.6f))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                Text(
                    text = stringResource(R.string.playback_settings),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                options()
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        // Fork: the theme colour is unreadable on the gradient background (no dark card there)
        color = if (!LocalIsTv.current || com.xxxx.emby_tv.ui.theme.GlassMode.enabled) Color.White.copy(alpha = 0.75f)
        else MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
    )
}

/**
 * 设置选项行（账号页样式）：
 * 未聚焦：5% 白底 + 12% 白边框；选中项：主题色边框 + 淡色背景 + 对勾
 * 聚焦：白色背景 + 黑色文字 + 2dp 白边框
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingOptionRow(
    title: String,
    isSelected: Boolean,
    isFirst: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    val isTv = LocalIsTv.current
    var modifier = Modifier
        .fillMaxWidth()
        .then(if (isTv) Modifier.height(52.dp) else Modifier)
    if (isFirst && focusRequester != null) {
        modifier = modifier.focusRequester(focusRequester)
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        border = ClickableSurfaceDefaults.border(
            border = if (isSelected) {
                Border(BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary))
            } else {
                Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)))
            },
            focusedBorder = Border(BorderStroke(2.dp, Color.White))
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isSelected) glassFill(MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.2f), 0.22f)
            else Color.White.copy(alpha = 0.05f),
            focusedContainerColor = glassFocusFill(Color.White.copy(alpha = 0.95f)),
            contentColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
            focusedContentColor = glassFocusText(Color.Black)
        )
    ) {
        Row(
            modifier = Modifier
                .then(if (isTv) Modifier.fillMaxSize() else Modifier.fillMaxWidth().heightIn(min = 52.dp))
                .padding(horizontal = 16.dp, vertical = if (isTv) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                fontSize = 16.sp,
                maxLines = if (isTv) 1 else 3
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.width(22.dp),
                    tint = LocalContentColor.current
                )
            }
        }
    }
}

/** 标记片头区块的说明/状态文字 */
@Composable
private fun MarkerDescText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.6f),
        lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}
