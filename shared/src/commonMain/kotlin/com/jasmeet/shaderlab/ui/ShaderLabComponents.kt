package com.jasmeet.shaderlab.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back
import shaderlab.shared.generated.resources.ic_orbit
import shaderlab.shared.generated.resources.ic_zoom_in

internal val SpaceBackground = Color(0xFF05060A)
internal val GlassSurface = Color(0xBA0B0D14)
internal val GlassElevated = Color(0xD9121622)
internal val GlassBorder = Color.White.copy(alpha = 0.14f)
internal val AccentColor = Color(0xFF00F5D4)
internal val AccentContainer = Color(0x3800F5D4)
internal val AccentSelectedSurface = Color(0xE60B2429)
internal val AmberAccent = Color(0xFFFBBF24)
internal val AmberContainer = Color(0x33F59E0B)
internal val SunsetAccent = Color(0xFFFF8A5B)
internal val SunsetContainer = Color(0x33FF7A45)
internal val FestiveAccent = Color(0xFFFFC46B)
internal val FestiveContainer = Color(0x33FFC46B)

/**
 * Circular glassmorphic HUD icon button shared across ShaderLab screens.
 */
@Composable
internal fun HudIconButton(
    icon: DrawableResource,
    contentDescription: String,
    size: Dp = 40.dp,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Glassmorphic pill toggle/action button used in bottom control docks.
 */
@Composable
internal fun DockPillButton(
    icon: DrawableResource,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    accentColor: Color = AccentColor,
    accentContainer: Color = AccentContainer,
) {
    val bgColor by animateColorAsState(
        if (isActive) accentContainer else Color.White.copy(alpha = 0.08f),
    )
    val contentColor by animateColorAsState(
        if (isActive) accentColor else Color.White,
    )

    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (isActive) accentColor.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Circular icon action button used inside bottom control docks.
 */
@Composable
internal fun DockActionButton(
    icon: DrawableResource,
    contentDescription: String,
    isActive: Boolean,
    size: Dp = 40.dp,
    accentColor: Color = AccentColor,
    accentContainer: Color = AccentContainer,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        if (isActive) accentContainer else Color.Transparent,
    )
    val tint by animateColorAsState(
        if (isActive) accentColor else Color.White,
    )

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Compact monospace badge used on HUD headers and shader cards.
 */
@Composable
internal fun StatusPill(
    text: String,
    accentColor: Color,
    containerColor: Color = GlassSurface,
    borderColor: Color = GlassBorder,
    showDot: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
            Text(
                text = text,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }
    }
}

@Preview(name = "HUD Icon Button", showBackground = true, backgroundColor = 0xFF05060A)
@Composable
private fun HudIconButtonPreview() {
    Box(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
    ) {
        HudIconButton(
            icon = Res.drawable.ic_back,
            contentDescription = "Back",
            onClick = {},
        )
    }
}

@Preview(name = "Dock Controls", showBackground = true, backgroundColor = 0xFF05060A)
@Composable
private fun DockControlsPreview() {
    Row(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockActionButton(
            icon = Res.drawable.ic_zoom_in,
            contentDescription = "Zoom in",
            isActive = false,
            size = 36.dp,
            onClick = {},
        )
        DockPillButton(
            icon = Res.drawable.ic_orbit,
            label = "Orbit",
            isActive = true,
            onClick = {},
        )
        DockPillButton(
            icon = Res.drawable.ic_orbit,
            label = "Cinematic",
            isActive = true,
            accentColor = AmberAccent,
            accentContainer = AmberContainer,
            onClick = {},
        )
    }
}

@Preview(name = "Status Pills", showBackground = true, backgroundColor = 0xFF05060A)
@Composable
private fun StatusPillPreview() {
    Row(
        modifier = Modifier
            .background(SpaceBackground)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusPill(
            text = "LIVE SHADER",
            accentColor = AccentColor,
            containerColor = AccentContainer,
            borderColor = AccentColor.copy(alpha = 0.45f),
        )
        StatusPill(
            text = "PLACEHOLDER",
            accentColor = AmberAccent,
            containerColor = AmberContainer,
            borderColor = AmberAccent.copy(alpha = 0.45f),
        )
    }
}
