package com.xxxx.emby_tv.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.BorderStroke
import com.xxxx.emby_tv.ui.theme.GlassMode
import com.xxxx.emby_tv.ui.theme.Glass
import com.xxxx.emby_tv.ui.components.settingsWidth
import com.xxxx.emby_tv.ui.components.MobilePage
import com.xxxx.emby_tv.ui.theme.glassFill
import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import com.xxxx.emby_tv.ui.touch.Button
import com.xxxx.emby_tv.ui.touch.Surface
import com.xxxx.emby_tv.AppUpdateManager
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.ui.components.Loading
import com.xxxx.emby_tv.ui.viewmodel.MainViewModel

@Composable
fun UpdateScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity ?: return
    val updateManager = remember { AppUpdateManager(activity) }
    var downloadProgress by remember { mutableStateOf(0) }
    var isDownloading by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var attemptKey by remember { mutableStateOf(0) }

    DisposableEffect(Unit) { onDispose { updateManager.cancelUpdate() } }

    LaunchedEffect(mainViewModel.downloadUrl, attemptKey) {
        if (mainViewModel.downloadUrl.isNotEmpty() && !isDownloading) {
            isDownloading = true
            finished = false
            errorMessage = ""
            statusMessage = ""
            updateManager.startUpdate(
                downloadUrl = mainViewModel.downloadUrl,
                onProgress = { progress -> downloadProgress = progress },
                onStatus = { statusMessage = it },
                onSuccess = {
                    isDownloading = false
                    finished = true
                    statusMessage = ""
                },
                onError = { error ->
                    isDownloading = false
                    errorMessage = error
                }
            )
        }
    }

    val isTv = LocalIsTv.current
    val content: @Composable ColumnScope.() -> Unit = {
        if (mainViewModel.downloadUrl.isEmpty()) {
            Loading()
        } else {
            Text(
                text = if (finished) "100%" else "$downloadProgress%",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val color = MaterialTheme.colorScheme.onSurface
            val trackColor = glassFill(MaterialTheme.colorScheme.surface.copy(alpha = 0.3f), 0.12f)
            val shown = if (finished) 100 else downloadProgress
            Canvas(
                modifier = Modifier
                    .settingsWidth(0.8f)
                    .height(8.dp)
            ) {
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
                drawRoundRect(color = color, size = size.copy(width = size.width * shown / 100), cornerRadius = radius)
            }
            if (statusMessage.isNotEmpty() && errorMessage.isEmpty()) Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFFC857),
                modifier = Modifier.padding(top = 12.dp)
            )
            if (finished) Text(
                text = stringResource(R.string.update_completed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 12.dp)
            )
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.download_failed, errorMessage),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFFF6B6B),
                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                )
            }
            if (errorMessage.isNotEmpty() || finished) {
                Button(onClick = { attemptKey++ }) {
                    Text(stringResource(R.string.update_retry))
                }
            }
        }

        if (mainViewModel.newVersion.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                modifier = Modifier
                    .settingsWidth(0.8f)
                    .padding(horizontal = if (isTv) 16.dp else 0.dp),
                colors = SurfaceDefaults.colors(
                    containerColor = glassFill(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), 0.12f)
                ),
                border = if (GlassMode.enabled) Border(BorderStroke(1.dp, Glass.stroke)) else Border.None,
                shape = RoundedCornerShape(if (isTv) 12.dp else 20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.current_version, com.xxxx.emby_tv.ui.viewmodel.displayVersion(mainViewModel.currentVersion)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.latest_version, com.xxxx.emby_tv.ui.viewmodel.displayVersion(mainViewModel.newVersion)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (mainViewModel.updateLog.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.update_log),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mainViewModel.updateLog ,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isTv) Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()) else Modifier)
                        )
                    }
                }
            }
        }

    }

    if (!isTv) {
        MobilePage(title = stringResource(R.string.update_title), onBack = onBack, content = content)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.update_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        content()
        Spacer(modifier = Modifier.height(32.dp))
    }
}
