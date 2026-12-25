@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.xxxx.emby_tv.ui.touch

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import com.xxxx.emby_tv.ui.theme.GlassMode
import com.xxxx.emby_tv.ui.theme.Glass
import com.xxxx.emby_tv.ui.LocalIsTv
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonGlow
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ButtonShape
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceGlow
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ClickableSurfaceShape
import androidx.tv.material3.Glow
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.SelectableSurfaceBorder
import androidx.tv.material3.SelectableSurfaceColors
import androidx.tv.material3.SelectableSurfaceDefaults
import androidx.tv.material3.SelectableSurfaceGlow
import androidx.tv.material3.SelectableSurfaceScale
import androidx.tv.material3.SelectableSurfaceShape
import androidx.tv.material3.SurfaceColors
import androidx.tv.material3.SurfaceDefaults

/*
 * Fork: touch support for tablets / phones.
 *
 * The androidx.tv.material3 clickable components (Surface, Button...) only react to the D-pad
 * OK key: a finger tap does nothing. These drop-in replacements have the same parameters and add
 * tap (-> onClick) and long press (-> onLongClick) handling. Files import them explicitly, which
 * takes precedence over `import androidx.tv.material3.*`.
 */

/** Tap / long-press for touch screens. Key handling (D-pad) is untouched. */
fun Modifier.touchClickable(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = if (!enabled) this else this.then(
    Modifier.pointerInput(onClick, onLongClick) {
        detectTapGestures(
            onTap = { onClick() },
            onLongPress = if (onLongClick != null) { _ -> onLongClick() } else null
        )
    }
)

/**
 * On phones and tablets nothing takes the focus while the screen is being touched: otherwise each
 * page or popup opens with its first row painted as selected. A keyboard or gamepad still works
 * (the system leaves touch mode on the first key press). TVs are not concerned.
 */
@Composable
fun Modifier.noFocusInTouchMode(): Modifier {
    if (LocalIsTv.current) return this
    val inputMode = LocalInputModeManager.current
    return focusProperties { canFocus = inputMode.inputMode != InputMode.Touch }
}

@Composable
private fun touchModifier(enabled: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier {
    val click by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLongClick)
    val hasLong = onLongClick != null
    return Modifier.noFocusInTouchMode().then(remember(enabled, hasLong) {
        Modifier.touchClickable(
            enabled = enabled,
            onLongClick = if (hasLong) ({ long?.invoke() }) else null,
            onClick = { click() }
        )
    })
}

// ---------- Surface (plain, not clickable): pass-through so the explicit import keeps working ----------

@Composable
fun Surface(
    modifier: Modifier = Modifier,
    tonalElevation: Dp = 0.dp,
    shape: Shape = SurfaceDefaults.shape,
    colors: SurfaceColors = SurfaceDefaults.colors(),
    border: Border = Border.None,
    glow: Glow = Glow.None,
    content: @Composable BoxScope.() -> Unit
) = androidx.tv.material3.Surface(
    modifier = modifier,
    tonalElevation = tonalElevation,
    shape = shape,
    colors = colors,
    border = border,
    glow = glow,
    content = content
)

// ---------- Clickable Surface ----------

@Composable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    tonalElevation: Dp = 0.dp,
    shape: ClickableSurfaceShape = ClickableSurfaceDefaults.shape(),
    colors: ClickableSurfaceColors = ClickableSurfaceDefaults.colors(),
    scale: ClickableSurfaceScale = ClickableSurfaceDefaults.scale(),
    border: ClickableSurfaceBorder = glassSurfaceBorder(),
    glow: ClickableSurfaceGlow = ClickableSurfaceDefaults.glow(),
    interactionSource: MutableInteractionSource? = null,
    touchLongClick: (() -> Unit)? = onLongClick,
    content: @Composable BoxScope.() -> Unit
) = androidx.tv.material3.Surface(
    onClick = onClick,
    modifier = modifier.then(touchModifier(enabled, onClick, touchLongClick)),
    onLongClick = onLongClick,
    enabled = enabled,
    tonalElevation = tonalElevation,
    shape = shape,
    colors = colors,
    scale = scale,
    border = border,
    glow = glow,
    interactionSource = interactionSource,
    content = content
)

// ---------- Selectable Surface ----------

@Composable
fun Surface(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    tonalElevation: Dp = 0.dp,
    shape: SelectableSurfaceShape = SelectableSurfaceDefaults.shape(),
    colors: SelectableSurfaceColors = SelectableSurfaceDefaults.colors(),
    scale: SelectableSurfaceScale = SelectableSurfaceDefaults.scale(),
    border: SelectableSurfaceBorder = SelectableSurfaceDefaults.border(),
    glow: SelectableSurfaceGlow = SelectableSurfaceDefaults.glow(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit
) = androidx.tv.material3.Surface(
    selected = selected,
    onClick = onClick,
    modifier = modifier.then(touchModifier(enabled, onClick, onLongClick)),
    enabled = enabled,
    onLongClick = onLongClick,
    tonalElevation = tonalElevation,
    shape = shape,
    colors = colors,
    scale = scale,
    border = border,
    glow = glow,
    interactionSource = interactionSource,
    content = content
)

// ---------- Liquid Glass defaults ----------

/** Buttons without their own colours were a near-solid white block in Liquid Glass. */
@Composable
fun glassButtonColors(default: ButtonColors): ButtonColors =
    if (!GlassMode.enabled) default
    else ButtonDefaults.colors(
        containerColor = Color.White.copy(alpha = 0.16f),
        contentColor = Color.White,
        focusedContainerColor = Color.White.copy(alpha = 0.32f),
        focusedContentColor = Color.White,
        pressedContainerColor = Color.White.copy(alpha = 0.32f),
        pressedContentColor = Color.White,
        disabledContainerColor = Color.White.copy(alpha = 0.06f),
        disabledContentColor = Color.White.copy(alpha = 0.4f)
    )

@Composable
private fun glassButtonBorder(default: ButtonBorder): ButtonBorder =
    if (!GlassMode.enabled) default
    else ButtonDefaults.border(
        border = Border(BorderStroke(1.dp, Glass.stroke), shape = CircleShape),
        focusedBorder = Border(BorderStroke(2.dp, Glass.strokeStrong), shape = CircleShape)
    )

/** The focused fill is translucent in Liquid Glass: an outline keeps the focus visible from the sofa. */
@Composable
private fun glassSurfaceBorder(): ClickableSurfaceBorder =
    if (!GlassMode.enabled) ClickableSurfaceDefaults.border()
    else ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Glass.strokeStrong)))

// ---------- Buttons ----------

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale = ButtonDefaults.scale(),
    glow: ButtonGlow = ButtonDefaults.glow(),
    shape: ButtonShape = ButtonDefaults.shape(),
    colors: ButtonColors = glassButtonColors(ButtonDefaults.colors()),
    tonalElevation: Dp = 0.dp,
    border: ButtonBorder = glassButtonBorder(ButtonDefaults.border()),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) = androidx.tv.material3.Button(
    onClick = onClick,
    modifier = modifier.then(touchModifier(enabled, onClick, onLongClick)),
    onLongClick = onLongClick,
    enabled = enabled,
    scale = scale,
    glow = glow,
    shape = shape,
    colors = colors,
    tonalElevation = tonalElevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content
)

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale = OutlinedButtonDefaults.scale(),
    glow: ButtonGlow = OutlinedButtonDefaults.glow(),
    shape: ButtonShape = OutlinedButtonDefaults.shape(),
    colors: ButtonColors = glassButtonColors(OutlinedButtonDefaults.colors()),
    tonalElevation: Dp = 0.dp,
    border: ButtonBorder = glassButtonBorder(OutlinedButtonDefaults.border()),
    contentPadding: PaddingValues = OutlinedButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) = androidx.tv.material3.OutlinedButton(
    onClick = onClick,
    modifier = modifier.then(touchModifier(enabled, onClick, onLongClick)),
    onLongClick = onLongClick,
    enabled = enabled,
    scale = scale,
    glow = glow,
    shape = shape,
    colors = colors,
    tonalElevation = tonalElevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content
)

/** Fork: tap on the dimmed area around a popup closes it (touch screens). */
fun Modifier.dismissOnOutsideTap(onDismiss: () -> Unit): Modifier = touchClickable(onClick = onDismiss)

/** Fork: taps inside a popup panel must not reach the "outside" handler behind it. */
fun Modifier.blockTaps(): Modifier = this.then(Modifier.pointerInput(Unit) { detectTapGestures { } })
