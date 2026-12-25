package com.xxxx.emby_tv.ui

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Fork: TV / projector vs phone / tablet. */
object DeviceProfile {
    fun isTv(context: Context): Boolean {
        val ui = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (ui?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) return true
        val pm = context.packageManager
        if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) return true
        return !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    }
}

/** true on TVs and projectors (remote control), false on phones and tablets (touch). */
val LocalIsTv = staticCompositionLocalOf { true }

/** The real screen density on phones (the TV layouts are scaled down, see [MobileAdaptation]). */
private val LocalNativeDensity = staticCompositionLocalOf<Density?> { null }

/** Phone or tablet held upright. */
@Composable
fun isTouchPortrait(): Boolean {
    val c = LocalConfiguration.current
    return !LocalIsTv.current && c.screenHeightDp > c.screenWidthDp
}

/** Fork: normal phone text and button sizes, for the screens that have a real mobile layout. */
@Composable
fun NativeDensity(content: @Composable () -> Unit) {
    val native = LocalNativeDensity.current
    if (native == null) content()
    else CompositionLocalProvider(LocalDensity provides native, content = content)
}

/** The app's layouts were designed for a ~960x540 dp TV screen. */
private const val TV_DESIGN_SHORT_SIDE_DP = 540f

/**
 * Fork: on phones and tablets, the TV layout is scaled down to fit the smaller screen
 * (density scaling, the same look as on TV but smaller) and kept out of the status /
 * navigation bars and the camera cutout. TVs are left exactly as before.
 */
@Composable
fun MobileAdaptation(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val isTv = remember { DeviceProfile.isTv(context) }
    if (isTv) {
        CompositionLocalProvider(LocalIsTv provides true, content = content)
        return
    }
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val shortSide = minOf(config.screenWidthDp, config.screenHeightDp).toFloat()
    val factor = (shortSide / TV_DESIGN_SHORT_SIDE_DP).coerceIn(0.6f, 1f)
    val scaled = remember(density, factor) {
        Density(density.density * factor, density.fontScale)
    }
    CompositionLocalProvider(LocalIsTv provides false, LocalNativeDensity provides density, LocalDensity provides scaled) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            content()
        }
    }
}

/** Fork: hides the status / navigation bars while a player is on screen (phones, tablets). */
@Composable
fun ImmersivePlayback() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

/** Fork: grid columns designed for a landscape TV, halved when a phone is held in portrait. */
@Composable
fun adaptiveColumns(tvColumns: Int): Int {
    val c = LocalConfiguration.current
    return if (c.screenHeightDp > c.screenWidthDp) maxOf(2, tvColumns / 2) else tvColumns
}
