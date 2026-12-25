package com.xxxx.emby_tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Text
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.ui.touch.Button
import java.io.File

/** Fork: after a crash, shows what happened once on the next start (so it can be photographed). */
@Composable
fun CrashReportDialog() {
    val context = LocalContext.current
    val file = remember { File(context.filesDir, "last_crash.txt") }
    var text by remember { mutableStateOf(if (file.exists()) runCatching { file.readText() }.getOrNull() else null) }
    val crash = text ?: return
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    fun close() {
        file.delete()
        text = null
    }
    Dialog(onDismissRequest = { close() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(com.xxxx.emby_tv.ui.theme.panelColor(Color(0xFF1B1B22)), RoundedCornerShape(16.dp))
                .then(
                    com.xxxx.emby_tv.ui.theme.glassStroke()
                        ?.let { Modifier.border(it, RoundedCornerShape(16.dp)) } ?: Modifier
                )
                .padding(20.dp)
        ) {
            Column {
                Text(stringResource(R.string.crash_title), color = Color.White, fontSize = 20.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(R.string.crash_hint), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(crash, color = Color(0xFFFF8A80), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(12.dp))
                androidx.compose.foundation.layout.Row(modifier = Modifier.align(Alignment.End)) {
                    val copied = stringResource(R.string.crash_copied)
                    Button(onClick = {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("OpenEmby YaYa crash", crash))
                        android.widget.Toast.makeText(context, copied, android.widget.Toast.LENGTH_SHORT).show()
                    }) {
                        Text(stringResource(R.string.crash_copy))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(onClick = { close() }, modifier = Modifier.focusRequester(focus)) {
                        Text(stringResource(R.string.crash_close))
                    }
                }
            }
        }
    }
}
