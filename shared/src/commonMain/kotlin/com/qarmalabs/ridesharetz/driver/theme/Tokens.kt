package com.qarmalabs.ridesaretz.driver.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * RideShareTZ Driver design system — the ONLY source of colors, spacing,
 * shapes and typography. Screens must never hardcode Color(...), dp or sp.
 */

object RSColor {
    // Surfaces
    val Background = Color(0xFF0D1117)
    val Surface = Color(0xFF151B23)
    val SurfaceElevated = Color(0xFF1C242E)
    val Outline = Color(0xFF2A333F)
    val Divider = Color(0xFF222B36)

    // Content
    val TextPrimary = Color(0xFFF2F5F8)
    val TextSecondary = Color(0xFF98A4B3)
    val TextDisabled = Color(0xFF5C6875)

    // Brand / actions
    val Primary = Color(0xFF17B26A)          // online / go / success actions
    val PrimaryDim = Color(0xFF123B28)       // filled containers on dark surfaces
    val OnPrimary = Color(0xFF06130C)
    val Accent = Color(0xFFF5B700)           // taxi amber — highlights, pooled badge
    val Danger = Color(0xFFE5484D)           // offline / decline / cancel
    val DangerDim = Color(0xFF3B1518)
    val Warning = Color(0xFFF7B955)
    val Info = Color(0xFF4CA6F5)

    // Status pill backgrounds
    val StatusOnlineBg = Color(0xFF123B28)
    val StatusOfflineBg = Color(0xFF232A33)
    val StatusWarningBg = Color(0xFF3A2E14)

    val Scrim = Color(0xCC05080B)
}

/** Vertical rhythm for the whole app. */
object RSSpacing {
    val XS: Dp = 4.dp
    val S: Dp = 8.dp
    val M: Dp = 12.dp
    val L: Dp = 16.dp
    val XL: Dp = 24.dp
    val XXL: Dp = 32.dp
}

object RSShape {
    val Small = RoundedCornerShape(8.dp)
    val Medium = RoundedCornerShape(12.dp)
    val Large = RoundedCornerShape(16.dp)
    val Sheet = RoundedCornerShape(24.dp)
    val Pill = RoundedCornerShape(percent = 50)
    /** Standard interactive control height — large touch targets for driving. */
    val ControlHeight: Dp = 56.dp
    val BigControlHeight: Dp = 64.dp
    /** Hairline border / divider thickness. */
    val Hairline: Dp = 1.dp
    /** Trip progress track height. */
    val ProgressBarHeight: Dp = 6.dp
    /** Default avatar diameter. */
    val AvatarSize: Dp = 48.dp
}

object RSType {
    val Headline = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        color = RSColor.TextPrimary,
    )
    val Title = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = RSColor.TextPrimary,
    )
    val Body = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
        color = RSColor.TextPrimary,
    )
    val Label = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        color = RSColor.TextSecondary,
    )
    val Button = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val Price = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        color = RSColor.TextPrimary,
    )
    val Pill = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun RideShareDriverTheme(content: @Composable () -> Unit) {
    // The driver app is intentionally always-dark: high contrast in sun glare,
    // less battery drain on OLED during long shifts.
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = RSColor.Primary,
            onPrimary = RSColor.OnPrimary,
            secondary = RSColor.Accent,
            background = RSColor.Background,
            surface = RSColor.Surface,
            surfaceVariant = RSColor.SurfaceElevated,
            error = RSColor.Danger,
            outline = RSColor.Outline,
        ),
        shapes = Shapes(
            small = RSShape.Small,
            medium = RSShape.Medium,
            large = RSShape.Large,
        ),
        content = content,
    )
}
