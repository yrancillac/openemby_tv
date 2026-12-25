package com.xxxx.emby_tv.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Fork: "Liquid Glass" theme (soft pink / purple / coral gradient, translucent frosted panels),
 * inspired by the user's Home Assistant "Soft Gradient" dashboard. Old Android has no real blur,
 * so the glass effect is done with translucent tinted fills and thin light borders.
 */
const val LIQUID_GLASS_ID = "liquid_glass"

val LocalGlass = staticCompositionLocalOf { false }

/** Global switch (read anywhere, also inside dialogs and popups); set by the app theme. */
object GlassMode {
    var enabled by androidx.compose.runtime.mutableStateOf(false)
}

object Glass {
    val panel = Color(0xFF2B1D4A).copy(alpha = 0.78f)
    val card = Color.White.copy(alpha = 0.10f)
    val cardFocused = Color.White.copy(alpha = 0.26f)
    val stroke = Color.White.copy(alpha = 0.22f)
    val strokeStrong = Color.White.copy(alpha = 0.85f)
}

/** Panel / dialog background: glass when the Liquid Glass theme is on, else [default]. */
@Composable
fun panelColor(default: Color): Color = if (GlassMode.enabled) Glass.panel else default

/** Top bar / scrim background in the Liquid Glass theme. */
@Composable
fun barColor(default: Color): Color = if (GlassMode.enabled) Color.White.copy(alpha = 0.08f) else default

/** Unfocused fill of a button, row or card: translucent white in Liquid Glass, else [default]. */
@Composable
fun glassFill(default: Color, alpha: Float = 0.12f): Color =
    if (GlassMode.enabled) Color.White.copy(alpha = alpha) else default

/** Focused fill: brighter glass instead of the solid white of the other themes. */
@Composable
fun glassFocusFill(default: Color): Color = if (GlassMode.enabled) Color.White.copy(alpha = 0.32f) else default

/** Text on a focused element: stays white in Liquid Glass, as the fill is not solid. */
@Composable
fun glassFocusText(default: Color): Color = if (GlassMode.enabled) Color.White else default

/** Red text of a focused "delete" row, readable on glass. */
@Composable
fun glassDanger(default: Color): Color = if (GlassMode.enabled) Color(0xFFFFB4AB) else default

/** Thin light outline for glass panels (null when the theme is off). */
@Composable
fun glassStroke(): BorderStroke? = if (GlassMode.enabled) BorderStroke(1.dp, Glass.stroke) else null

private val Int.dp get() = androidx.compose.ui.unit.Dp(this.toFloat())
