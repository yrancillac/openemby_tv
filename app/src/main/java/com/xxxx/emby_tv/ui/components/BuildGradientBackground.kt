package com.xxxx.emby_tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.content.Context
import com.xxxx.emby_tv.ui.theme.ThemeColor
import com.xxxx.emby_tv.ui.theme.ThemeColorManager

@Composable
fun BuildGradientBackground(
    context: Context,
    themeColor: ThemeColor = ThemeColorManager.getThemeColorById(context, "purple"), // 默认使用紫罗兰色
    content: @Composable () -> Unit
) {

    if (themeColor.id == com.xxxx.emby_tv.ui.theme.LIQUID_GLASS_ID) {
        // Fork: Liquid Glass background: deep violet -> purple -> pink -> coral, with soft light blobs
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        0.0f to Color(0xFF1E1240),
                        0.45f to Color(0xFF5A2A8C),
                        0.75f to Color(0xFFB0478F),
                        1.0f to Color(0xFFEE8A72),
                        start = Offset.Zero,
                        end = Offset.Infinite
                    )
                )
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x55FF9AD5), Color.Transparent),
                        center = Offset(1500f, 150f),
                        radius = 900f
                    )
                )
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x447B8CFF), Color.Transparent),
                        center = Offset(150f, 900f),
                        radius = 1000f
                    )
                )
        ) {
            content()
        }
        return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    0.0f to themeColor.primaryDark,
                    1.0f to themeColor.secondaryLight,
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
    ) {
        content()
    }
}