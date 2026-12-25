package com.xxxx.emby_tv.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import com.xxxx.emby_tv.ui.theme.glassFill
import com.xxxx.emby_tv.ui.theme.GlassMode
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.tv.material3.*
import com.xxxx.emby_tv.data.model.BaseItemDto
import androidx.compose.ui.res.stringResource
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.data.local.PreferencesManager
import com.xxxx.emby_tv.data.repository.EmbyRepository
import com.xxxx.emby_tv.ui.components.DoubleBackExitHandler
import com.xxxx.emby_tv.ui.components.BuildItem
import com.xxxx.emby_tv.ui.components.Loading
import com.xxxx.emby_tv.ui.components.MenuDialog
import com.xxxx.emby_tv.ui.components.NoData
import com.xxxx.emby_tv.ui.components.TopStatusBar
import com.xxxx.emby_tv.ui.viewmodel.HomeViewModel
import com.xxxx.emby_tv.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    mainViewModel: MainViewModel,
    navController: NavController,
    onSwitchAccount: () -> Unit = {},
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    // 按两次返回退出APP（可在 按键设置 中开启）；未开启时保持默认的单次返回退出
    val doubleBackToExit = PreferencesManager(context).doubleBackToExit

    // 获取 serverUrl
    val repository = remember { EmbyRepository.getInstance(context) }
    val serverUrl = repository.serverUrl ?: ""

    // 从 HomeViewModel 获取数据
    val resumeItems = homeViewModel.resumeItems
    val libraryLatestItems = homeViewModel.libraryLatestItems
    val favoriteItems = homeViewModel.favoriteItems
    val isLoading = homeViewModel.isLoading
    val errorMessage = homeViewModel.errorMessage

    // Fork: downloaded items on the home screen ("Offline" folder + Continue watching)
    LaunchedEffect(Unit) { com.xxxx.emby_tv.data.download.OfflineDownloads.ensureLoaded(context) }
    val offlineAll by com.xxxx.emby_tv.data.download.OfflineDownloads.items.collectAsState()
    val offlineDone = remember(offlineAll) {
        com.xxxx.emby_tv.data.download.OfflineDownloads.visibleItems(context, offlineAll)
            .filter { it.status == com.xxxx.emby_tv.data.download.OfflineItem.STATUS_DONE }
    }
    val offlineResume = remember(offlineDone) {
        offlineDone.filter { it.positionMs > 0 && !it.played }.sortedByDescending { it.lastPlayedAt }
    }
    val offlineTileName = stringResource(R.string.offline_folder)
    val offlineTile = remember(offlineDone, offlineTileName) {
        if (offlineDone.isEmpty()) null
        else BaseItemDto(id = OFFLINE_TILE_ID, name = offlineTileName, type = "CollectionFolder")
    }
    val offlineTilePoster = offlineDone.firstNotNullOfOrNull { o ->
        o.posterPath?.let { java.io.File(it) }?.takeIf { it.exists() }
    }
    val offlineResumeIds = remember(offlineResume) { offlineResume.map { it.id }.toSet() }
    val mergedResume = remember(resumeItems, offlineResume) {
        val server = resumeItems ?: emptyList()
        val serverIds = server.mapNotNull { it.id }.toSet()
        val extras = offlineResume.filter { it.id !in serverIds }
            .map { com.xxxx.emby_tv.data.download.OfflineDownloads.toBaseItem(it) }
        extras + server
    }
    fun offlineImage(item: BaseItemDto): Any? {
        if (item.id == OFFLINE_TILE_ID) return offlineTilePoster
        if (item.id in offlineResumeIds && resumeItems?.any { it.id == item.id } != true) {
            return com.xxxx.emby_tv.data.download.OfflineDownloads.get(item.id ?: "")?.posterPath
                ?.let { java.io.File(it) }?.takeIf { it.exists() }
        }
        return null
    }

    // Fork: offline mode. When the server can't be reached, offer the downloads.
    var serverUnreachable by remember { mutableStateOf(false) }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            if (libraryLatestItems.isNullOrEmpty()) {
                serverUnreachable = true
            } else {
                android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
            }
            homeViewModel.clearError()
        }
    }
    LaunchedEffect(libraryLatestItems) {
        if (!libraryLatestItems.isNullOrEmpty()) {
            serverUnreachable = false
            // Back online: send what was watched offline to Emby
            runCatching { com.xxxx.emby_tv.data.download.OfflineDownloads.syncWatchState(context) }
        }
    }

    // 检查更新
    LaunchedEffect(Unit) {
        mainViewModel.checkUpdate()
    }

    // 菜单对话框
    if (showMenu) {
        MenuDialog(
            needUpdate = mainViewModel.needUpdate,
            onDismiss = { showMenu = false },
            onLogout = {
                mainViewModel.logout()
                showMenu = false
            },
            onUpdate = {
                mainViewModel.checkUpdate()
                showMenu = false
                navController.navigate("update")
            },
            onSwitchAccount = {
                showMenu = false
                onSwitchAccount()
            },
            onSearch = {
                showMenu = false
                navController.navigate("search")
            },
            onSettings = {
                showMenu = false
                navController.navigate("settings")
            },
            onDownloads = {
                showMenu = false
                navController.navigate("downloads")
            }
        )
    }

    // Fork: long-press menu
    var actionItem by remember { mutableStateOf<BaseItemDto?>(null) }
    actionItem?.let { target ->
        com.xxxx.emby_tv.ui.components.ItemActionsDialog(
            item = target,
            onDismiss = { actionItem = null },
            onPlay = { item, fromStart ->
                val pos = if (fromStart) 0L else (item.userData?.playbackPositionTicks ?: 0L)
                navController.navigate("player/${item.id}?position=$pos")
            },
            onOpen = { id -> navController.navigate("series/$id") },
            onChanged = { homeViewModel.loadData() }
        )
    }

    fun goPlay(item: BaseItemDto) {
        val id = item.id ?: ""
        val userData = item.userData
        val position = userData?.playbackPositionTicks ?: 0L
        navController.navigate("player/$id?position=$position")
    }

    // Calculate User Info
    val currentAccountId = repository.currentAccountId
    val currentAccount = repository.savedAccounts.find { it.id == currentAccountId }
    val userInfo = if (currentAccount != null) {
        val domain = try {
            val uri = java.net.URI(currentAccount.serverUrl)
            uri.host ?: currentAccount.serverUrl
        } catch (e: Exception) {
            currentAccount.serverUrl
        }
        "${currentAccount.username}@$domain"
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部状态栏
        TopStatusBar(
            currentVersion = mainViewModel.currentVersion,
            newVersion = mainViewModel.newVersion,
            needUpdate = mainViewModel.needUpdate,
            showSearchButton = true,
            userInfo = userInfo,
            onMenuClick = { showMenu = true },
            onSearchClick = {
                navController.navigate("search")
            },
            onUserInfoClick = {
                navController.navigate("account")
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (serverUnreachable) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 32.dp, vertical = 12.dp)
                    .background(glassFill(Color.Transparent), RoundedCornerShape(20.dp))
                    .padding(if (GlassMode.enabled) 14.dp else 0.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.offline_server_unreachable),
                    color = Color.White,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 16.dp)
                )
                com.xxxx.emby_tv.ui.touch.Button(onClick = { navController.navigate("downloads") }) {
                    Text(stringResource(R.string.offline_open_downloads))
                }
            }
        }

        // 数据未加载完成时显示 Loading 组件
//        if(isLoading){
//            Loading()
//        }
        if (libraryLatestItems != null || offlineDone.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 40.dp)
            ) {
                // 我的媒体库
                item {
                    MediaSection(
                        title = stringResource(R.string.my_libraries),
                        items = (libraryLatestItems ?: emptyList()) + listOfNotNull(offlineTile),
                        isMyLibrary = true,
                        serverUrl = serverUrl,
                        imageFor = { offlineImage(it) },
                        onItemSelected = { item ->
                            if (item.id == OFFLINE_TILE_ID) {
                                navController.navigate("downloads")
                                return@MediaSection
                            }
                            val firstItem = item.latestItems?.firstOrNull()
                            val type = firstItem?.type ?: ""
                            val id = item.id ?: ""
                            val title = item.name ?: ""
                            navController.navigate("library/$id?libraryName=$title&type=$type")
                        },
                        onMenuPressed = { showMenu = true }
                    )
                }

                // 继续观看
                if (mergedResume.isNotEmpty()) {
                    item {
                        MediaSection(
                            title = stringResource(R.string.continue_watching),
                            items = mergedResume,
                            isShowImg17 = true,
                            isContinueWatching = true,
                            serverUrl = serverUrl,
                            imageFor = { offlineImage(it) },
                            onItemSelected = { item ->
                                val id = item.id ?: ""
                                if (serverUnreachable && com.xxxx.emby_tv.data.download.OfflineDownloads.get(id)?.status ==
                                    com.xxxx.emby_tv.data.download.OfflineItem.STATUS_DONE ||
                                    (id in offlineResumeIds && resumeItems?.any { it.id == id } != true)
                                ) {
                                    navController.navigate("offline_player/$id")
                                } else {
                                    goPlay(item)
                                }
                            },
                            onMenuPressed = { showMenu = true },
                            onItemLongPressed = { actionItem = it }
                        )
                    }
                }

                // 收藏
                if (favoriteItems != null && favoriteItems.isNotEmpty()) {
                    item {
                        MediaSection(
                            title = stringResource(R.string.favorite),
                            items = favoriteItems,
                            isShowImg17 = true,
                            serverUrl = serverUrl,
                            onItemSelected = { item -> goPlay(item) },
                            onMenuPressed = { showMenu = true },
                            onItemLongPressed = { actionItem = it }
                        )
                    }
                }

                // 各库最新内容
                itemsIndexed(
                    libraryLatestItems ?: emptyList(),
                    key = { i, library -> "$i:${library.id}" }
                ) { _, library ->
                    MediaSection(
                        title = library.name ?: "",
                        items = library.latestItems ?: emptyList(),
                        serverUrl = serverUrl,
                        onItemSelected = { item ->
                            if (item.isSeries) {
                                val seriesId = item.id
                                if (!seriesId.isNullOrEmpty()) {
                                    homeViewModel.playNextUp(seriesId) { nextItem: BaseItemDto ->
                                        goPlay(nextItem)
                                    }
                                } else {
                                    goPlay(item)
                                }
                            } else {
                                goPlay(item)
                            }
                        },
                        onMenuPressed = { showMenu = true },
                        onItemLongPressed = { actionItem = it }
                    )
                }
            }
        }
    }

    DoubleBackExitHandler(doubleBackToExit)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MediaSection(
    title: String,
    items: List<BaseItemDto>,
    isMyLibrary: Boolean = false,
    isShowImg17: Boolean = false,
    isContinueWatching: Boolean = false,
    serverUrl: String,
    onItemSelected: (BaseItemDto) -> Unit,
    onMenuPressed: () -> Unit,
    onItemLongPressed: ((BaseItemDto) -> Unit)? = null,
    imageFor: (BaseItemDto) -> Any? = { null },
) {
    val maxLength = when {
        isMyLibrary -> 194.dp
        else -> 214.dp
    }

    val maxAspectRatio = items.mapNotNull {
        val ratio = it.primaryImageAspectRatio?.toFloat()
        if (ratio == null || ratio == 1.0f) null else ratio
    }.maxOrNull() ?: 0.666f

    val imgWidth = if (maxAspectRatio >= 1f) {
        maxLength
    } else {
        (maxLength.value * maxAspectRatio).dp
    }
    val focusRequester = remember { FocusRequester() }

    // 当继续观看的 items 变化时，重新聚焦到第一个项目
    LaunchedEffect(Unit) {
        if (isContinueWatching && items.isNotEmpty()) {
            focusRequester.requestFocus()
        }
    }

    Column {
        Text(
            text = title,
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 32.dp, top = 20.dp, bottom = 16.dp)
        )

        if (items.isEmpty()) {
            NoData(modifier = Modifier.height(maxLength))
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(
                    items,
                    key = { i, item -> "$i:${item.id}" }
                ) { index, item ->

                    val modifier = if ((isContinueWatching) && index == 0) {
                        Modifier.focusRequester(focusRequester)
                    } else {
                        Modifier
                    }



                    BuildItem(
                        modifier = modifier,
                        item = item,
                        aspectRatio = maxAspectRatio,
                        imgWidth = imgWidth,
                        isShowImg17 = isShowImg17,
                        isMyLibrary = isMyLibrary,
                        serverUrl = serverUrl,
                        onItemClick = { onItemSelected(item) },
                        onMenuClick = { onMenuPressed() },
                        onLongClick = onItemLongPressed?.let { cb -> { cb(item) } },
                        imageOverride = imageFor(item),
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(32.dp))
}

private const val OFFLINE_TILE_ID = "__offline__"
