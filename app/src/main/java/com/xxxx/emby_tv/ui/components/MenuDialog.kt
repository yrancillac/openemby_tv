package com.xxxx.emby_tv.ui.components

import androidx.compose.ui.graphics.compositeOver
import com.xxxx.emby_tv.ui.touch.noFocusInTouchMode
import com.xxxx.emby_tv.ui.touch.blockTaps
import com.xxxx.emby_tv.ui.touch.dismissOnOutsideTap
import com.xxxx.emby_tv.ui.touch.touchClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.*
import com.xxxx.emby_tv.ui.touch.Surface
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.xxxx.emby_tv.R
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xxxx.emby_tv.ui.theme.ThemeColorManager
import com.xxxx.emby_tv.ui.theme.ThemeColor


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MenuDialog(
    needUpdate: Boolean,
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
    onUpdate: () -> Unit,
    onSwitchAccount: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    isShowLogout: Boolean = true,
    onDownloads: (() -> Unit)? = null,
) {
    // 获取当前应用的主题色，用于焦点高亮
    val currentPrimaryColor = MaterialTheme.colorScheme.secondary

    Dialog(
        onDismissRequest = {
            onDismiss()
        },
            properties = DialogProperties(usePlatformDefaultWidth = false) // 撑满全屏以实现渐变背景
        ) {
            // 1. 全屏沉浸式渐变背景
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .dismissOnOutsideTap { onDismiss() }
                ,
                contentAlignment = popupAlignment()
            ) {
                // 2. 菜单容器：玻璃拟态卡片
                Surface(
                    modifier = Modifier
                        // 菜单不需要太宽，窄一点更精致；菜单项较多时允许滚动，避免超出屏幕
                        .popupSize(500.dp, tvMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.9).dp)
                        .blockTaps(),
                    shape = popupShape(24.dp),
                    border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))),
                    colors = SurfaceDefaults.colors(
                        containerColor = com.xxxx.emby_tv.ui.theme.panelColor(MaterialTheme.colorScheme.onPrimary),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .padding(popupPadding(32.dp))
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        // 列表项：带颜色联动的焦点效果
                        val menuItems = mutableListOf<@Composable () -> Unit>()

                        // 返回项
//                        menuItems.add {
//                            MenuListItem(
//                                text = stringResource(R.string.back),
//                                icon = Icons.AutoMirrored.Filled.ArrowBack,
//                                onClick = onDismiss,
//                                modifier = Modifier.focusRequester(firstItemFocusRequester),
//                                primaryColor = currentPrimaryColor
//                            )
//                        }

                        // 搜索项
                        if (onSearch != null) {
                            menuItems.add {
                                MenuListItem(
                                    text = stringResource(R.string.search),
                                    icon = Icons.Filled.Search,
                                    onClick = { onSearch(); onDismiss() },
                                    primaryColor = currentPrimaryColor
                                )
                            }
                        }

                        // Fork: offline downloads
                        if (onDownloads != null) {
                            menuItems.add {
                                MenuListItem(
                                    text = stringResource(R.string.offline_downloads),
                                    icon = Icons.Filled.Download,
                                    onClick = { onDownloads(); onDismiss() },
                                    primaryColor = currentPrimaryColor
                                )
                            }
                        }

                        // 切换账号项
                        if (onSwitchAccount != null) {
                            menuItems.add {
                                MenuListItem(
                                    text = stringResource(R.string.switch_account),
                                    icon = Icons.Filled.SwitchAccount,
                                    onClick = { onSwitchAccount(); onDismiss() },
                                    primaryColor = currentPrimaryColor
                                )
                            }
                        }

                        // 登出项
                        if (isShowLogout) {
                            menuItems.add {
                                MenuListItem(
                                    text = stringResource(R.string.logout),
                                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                                    onClick = { onLogout(); onDismiss() },
                                    primaryColor = currentPrimaryColor
                                )
                            }
                        }

                        // 设置入口：主题/播放/代理/按键/安全/在线字幕统一放在设置页面
                        if (onSettings != null) {
                            menuItems.add {
                                MenuListItem(
                                    text = stringResource(R.string.settings),
                                    icon = Icons.Filled.Settings,
                                    onClick = { onSettings(); onDismiss() },
                                    primaryColor = currentPrimaryColor
                                )
                            }
                        }

                        // 更新项
                        if (needUpdate) {
                            menuItems.add {
                                MenuListItem(
                                    text = stringResource(R.string.download_latest_version),
                                    icon = Icons.Filled.SystemUpdate,
                                    onClick = { onUpdate(); onDismiss() },
                                    primaryColor = currentPrimaryColor
                                )
                            }
                        }

                        // 渲染列表并添加间距
                        menuItems.forEachIndexed { index, item ->
                            item()
                            if (index < menuItems.size - 1) Spacer(modifier = Modifier.height(if (com.xxxx.emby_tv.ui.LocalIsTv.current) 12.dp else 8.dp))
                        }
                    }
                }
            }
        }
}

/**
 * 封装一个漂亮的菜单项
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MenuListItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val isTv = com.xxxx.emby_tv.ui.LocalIsTv.current
    ListItem(
        selected = false,
        onClick = onClick,
        modifier = modifier.noFocusInTouchMode().touchClickable(onClick = onClick),
        scale = ListItemDefaults.scale(focusedScale = if (isTv) 1.05f else 1f),
        shape = ListItemDefaults.shape(RoundedCornerShape(if (isTv) 12.dp else 18.dp)),
        colors = ListItemDefaults.colors(
            containerColor = Color.White.copy(alpha = if (com.xxxx.emby_tv.ui.theme.GlassMode.enabled || !isTv) 0.12f else 0.05f),
            contentColor = Color.White.copy(alpha = if (com.xxxx.emby_tv.ui.theme.GlassMode.enabled || !isTv) 0.95f else 0.8f),
            focusedContainerColor = primaryColor, // 聚焦时使用当前选中的主题色！
            focusedContentColor = Color.White
        ),
        headlineContent = {
            Text(
                text = text,
                fontSize = if (isTv) 22.sp else 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = if (isTv) Modifier else Modifier.padding(vertical = 6.dp)
            )
        },
        leadingContent = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    )
}


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ThemeSelectionDialog(
    onDismiss: () -> Unit,
    onThemeSelected: (ThemeColor) -> Unit
) {
    val context = LocalContext.current
    val firstItemFocusRequester = remember { FocusRequester() }
    val themeColors = ThemeColorManager.getThemeColors(context)
    val currentId = remember { com.xxxx.emby_tv.data.local.PreferencesManager(context).themeId }
    val current = ThemeColorManager.getThemeColorById(context, currentId)
    val isTv = com.xxxx.emby_tv.ui.LocalIsTv.current
    // Fork: 2 wide cards per row on an upright phone, 4 on TV (names were cut letter by letter)
    val phone = com.xxxx.emby_tv.ui.isTouchPortrait()
    val gap = if (isTv) 32.dp else 14.dp
    val side = if (isTv) 80.dp else 16.dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false) // 撑满全屏
    ) {
        // 1. 全屏沉浸式背景
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (com.xxxx.emby_tv.ui.theme.GlassMode.enabled)
                        Brush.linearGradient(listOf(Color(0xFF1E1240), Color(0xFF5A2A8C), Color(0xFF8A3A86)))
                    else if (!isTv) Brush.linearGradient(
                        // Fork: a dark version of the current theme instead of plain black
                        listOf(current.primaryDark, current.secondaryLight).map { Color.Black.copy(alpha = 0.55f).compositeOver(it) }
                    )
                    else Brush.radialGradient(
                        colors = listOf(Color(0xFF2B2B2B), Color(0xFF0A0A0A)),
                        center = Offset(0.5f, 0.5f)
                    )
                )
        ) {
            val grid: @Composable (Modifier) -> Unit = { gridModifier ->
                //  颜色网格：使用更大的间距和更精致的卡片
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (phone) 2 else 4), // 4列在 16:9 屏幕上视觉最平衡
                    modifier = gridModifier,
                    contentPadding = PaddingValues(vertical = if (isTv) 20.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(gap),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    items(themeColors.size) { index ->
                        val theme = themeColors[index]
                        ThemeCard(
                            theme = theme,
                            selected = theme.id == currentId,
                            onClick = { onThemeSelected(theme) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTv) 180.dp else 112.dp)
                                .then(if (index == 0) Modifier.focusRequester(firstItemFocusRequester) else Modifier)
                        )
                    }
                }
            }
            if (isTv) {
                // TV 端需要极大的页边距
                grid(Modifier.fillMaxSize().padding(horizontal = side, vertical = 20.dp))
            } else {
                MobilePage(title = stringResource(R.string.theme_color), onBack = onDismiss, scroll = false) {
                    grid(Modifier.weight(1f))
                }
            }
        }
    }
}

/** 每一个主题色选项 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ThemeCard(theme: ThemeColor, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val isTv = com.xxxx.emby_tv.ui.LocalIsTv.current
    val shape = RoundedCornerShape(if (isTv) 20.dp else 24.dp)
    val glass = theme.id == com.xxxx.emby_tv.ui.theme.LIQUID_GLASS_ID
    Surface(
        onClick = onClick,
        modifier = modifier,
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (isTv) 1.12f else 1f), // 稍微加大缩放感
        shape = ClickableSurfaceDefaults.shape(shape),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = Glow(
                elevationColor = theme.secondary.copy(alpha = 0.5f),
                elevation = 20.dp
            )
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(if (selected) 2.dp else 1.dp, Color.White.copy(alpha = if (selected) 0.9f else 0.22f)),
                shape = shape
            ),
            focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = shape)
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 渐变背景叠加层
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.85f) // 让背景透出一点底部的深色，更有质感
                    .background(
                        if (glass) Brush.linearGradient(
                            listOf(Color(0xFF3B2470), Color(0xFF8A3FA0), Color(0xFFD9608F), Color(0xFFEE8A72))
                        )
                        else Brush.linearGradient(
                            0.0f to theme.primaryDark,
                            1.0f to theme.secondaryLight,
                            start = Offset.Zero,
                            end = Offset.Infinite
                        )
                    )
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(24.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = theme.primaryDark, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = theme.name,
                modifier = Modifier
                    .align(if (isTv) Alignment.Center else Alignment.BottomStart)
                    .padding(if (isTv) 0.dp else 14.dp),
                maxLines = if (isTv) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = if (isTv) MaterialTheme.typography.headlineSmall.fontSize else 17.sp
                )
            )
        }
    }
}
