@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.xxxx.emby_tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.xxxx.emby_tv.R
import com.xxxx.emby_tv.ui.LocalIsTv
import com.xxxx.emby_tv.ui.NativeDensity
import com.xxxx.emby_tv.ui.isTouchPortrait
import com.xxxx.emby_tv.ui.theme.Glass
import com.xxxx.emby_tv.ui.theme.GlassMode
import com.xxxx.emby_tv.ui.touch.Surface

/*
 * Fork: layouts shared by the settings screens and popups on phones and tablets.
 * Every helper keeps the original TV layout when LocalIsTv is true.
 */

/** Title bar + full-width content on phones and tablets (max 640 dp wide, centred). */
@Composable
fun MobilePage(
    title: String,
    onBack: () -> Unit,
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) = NativeDensity {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                modifier = Modifier.size(44.dp),
                shape = ClickableSurfaceDefaults.shape(CircleShape),
                border = ClickableSurfaceDefaults.border(border = Border(BorderStroke(1.dp, Glass.stroke))),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White,
                    focusedContainerColor = Color.White.copy(alpha = 0.3f),
                    focusedContentColor = Color.White
                )
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.align(Alignment.Center).size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = if (scroll) 24.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

/** A settings screen: centred title and rows on TV, [MobilePage] on phones and tablets. */
@Composable
fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tvTitleGap: Dp = 32.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!LocalIsTv.current) {
        MobilePage(title, onBack, content = content)
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(tvTitleGap))
        content()
    }
}

/** Row width: a fraction of the screen on TV, the full page width on phones and tablets. */
@Composable
fun Modifier.settingsWidth(tvFraction: Float): Modifier =
    if (LocalIsTv.current) fillMaxWidth(tvFraction) else fillMaxWidth()

/** Setting with an on / off switch. */
@Composable
fun SettingsToggleRow(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    val isTv = LocalIsTv.current
    val glass = GlassMode.enabled
    val radius = if (isTv) 12.dp else 18.dp
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(radius)),
        scale = if (isTv) ClickableSurfaceDefaults.scale() else ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (glass) Glass.stroke else Color.White.copy(alpha = 0.15f))),
            focusedBorder = Border(BorderStroke(2.dp, if (glass) Glass.strokeStrong else MaterialTheme.colorScheme.primary))
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (glass || !isTv) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.15f),
            contentColor = Color.White,
            focusedContainerColor = if (glass || !isTv) Glass.cardFocused else MaterialTheme.colorScheme.primary,
            focusedContentColor = if (glass || !isTv) Color.White else MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (isTv) 56.dp else 64.dp)
                .padding(horizontal = if (isTv) 20.dp else 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (description != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = description, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(end = 4.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            SwitchPill(enabled)
        }
    }
}

@Composable
private fun SwitchPill(enabled: Boolean) {
    Box(
        modifier = Modifier
            .size(52.dp, 30.dp)
            .background(if (enabled) Color(0xFF34C759) else Color.Gray.copy(alpha = 0.55f), CircleShape)
            .padding(3.dp),
        contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(modifier = Modifier.size(24.dp).background(Color.White, CircleShape))
    }
}

// ---------- Popups ----------

/** Popups sit at the bottom of an upright phone (thumb reach), at [tv] everywhere else. */
@Composable
fun popupAlignment(tv: Alignment = Alignment.Center): Alignment =
    if (isTouchPortrait()) Alignment.BottomCenter else tv

/** Popup size: fixed width on TV; on phones the screen width minus a margin, never wider than [tvWidth]. */
@Composable
fun Modifier.popupSize(tvWidth: Dp, tvMaxHeight: Dp = Dp.Unspecified): Modifier {
    if (LocalIsTv.current) {
        return width(tvWidth).then(if (tvMaxHeight != Dp.Unspecified) Modifier.heightIn(max = tvMaxHeight) else Modifier)
    }
    val screen = LocalConfiguration.current.screenHeightDp
    return padding(12.dp)
        .widthIn(max = tvWidth)
        .fillMaxWidth()
        .heightIn(max = (screen * 0.86f).dp)
}

@Composable
fun popupShape(tvRadius: Dp): Shape = RoundedCornerShape(if (LocalIsTv.current) tvRadius else 28.dp)

/** Inner padding designed for a TV popup, tightened on phones. */
@Composable
fun popupPadding(tv: Dp): Dp = if (LocalIsTv.current) tv else minOf(tv, 18.dp)

/** Side margin of full-width player panels: [tv] on TV, small when the screen is narrow. */
@Composable
fun panelSideMargin(tv: Dp): Dp = when {
    LocalIsTv.current -> tv
    LocalConfiguration.current.screenWidthDp < 600 -> 16.dp
    else -> minOf(tv, 64.dp)
}

/** Label + value controls: on one line, or the controls under the label when the screen is narrow. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabeledControls(label: String, controls: @Composable RowScope.() -> Unit) {
    val title: @Composable () -> Unit = {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
    if (!LocalIsTv.current && LocalConfiguration.current.screenWidthDp < 600) {
        Column(modifier = Modifier.fillMaxWidth()) {
            title()
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) { controls() }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            title()
            Row(verticalAlignment = Alignment.CenterVertically, content = controls)
        }
    }
}
