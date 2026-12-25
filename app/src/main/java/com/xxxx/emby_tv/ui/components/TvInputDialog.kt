package com.xxxx.emby_tv.ui.components

import com.xxxx.emby_tv.ui.theme.glassFocusText
import com.xxxx.emby_tv.ui.theme.glassFocusFill
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.*
import com.xxxx.emby_tv.ui.touch.Button

import androidx.compose.ui.res.stringResource
import com.xxxx.emby_tv.R

/**
 * TV输入对话框组件 - 对应Flutter中的tv_input_dialog.dart
 * Dart转换Kotlin说明：
 * 1. 使用Jetpack Compose的@Composable函数替代Flutter的Widget
 * 2. 使用androidx.tv.material3组件替代Flutter的Material组件，避免与标准Material组件冲突
 * 3. 使用State和MutableState替代Dart中的State类
 */
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun TvInputDialog(
    title: String,
    initialValue: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isNumber: Boolean = false
) {
    var inputText by remember { mutableStateOf(initialValue) }

    // Fork: dark (glass) panel on touch screens and in Liquid Glass, where the buttons were white on white
    val dark = com.xxxx.emby_tv.ui.theme.GlassMode.enabled || !com.xxxx.emby_tv.ui.LocalIsTv.current
    val accent = MaterialTheme.colorScheme.secondary

    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        containerColor = when {
            com.xxxx.emby_tv.ui.theme.GlassMode.enabled -> Color(0xFF2B1D4A)
            dark -> Color(0xFF1B1B22)
            else -> MaterialTheme.colorScheme.onSurface
        },

        title = {
            Text(text = title, color = if (dark) Color.White else Color.Unspecified)
        },
        text = {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = if (isNumber) it.filter { c -> c.isDigit() } else it },
                label = { Text(stringResource(R.string.input_label), color = if (dark) Color.White.copy(alpha = 0.8f) else Color.Unspecified) },
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    keyboardType = if (isNumber) KeyboardType.Number else KeyboardType.Text
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onConfirm(inputText)
                        onDismiss()
                    }
                ),
                singleLine = true,
                colors = if (dark) OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White,
                    focusedBorderColor = Color.White.copy(alpha = 0.8f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                    focusedLabelColor = Color.White.copy(alpha = 0.8f),
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                ) else OutlinedTextFieldDefaults.colors()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(inputText)
                    onDismiss()
                },
                colors = ButtonDefaults.colors(
                    focusedContainerColor = glassFocusFill(if (dark) Color.White else MaterialTheme.colorScheme.secondary),
                    focusedContentColor = glassFocusText(if (dark) Color.Black else MaterialTheme.colorScheme.onSecondary),
                    containerColor = if (dark) accent else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.colors(
                    focusedContainerColor = glassFocusFill(if (dark) Color.White else MaterialTheme.colorScheme.secondary),
                    focusedContentColor = glassFocusText(if (dark) Color.Black else MaterialTheme.colorScheme.onSecondary),
                    containerColor = if (dark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}