package com.switch520.gamespider.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RiproColors {
    val Background = Color(0xFF232425)       // .ripro-dark body
    val Header = Color(0xFF191616)           // .ripro-dark .site-header
    val CardSurface = Color(0xFF171819)      // .ripro-dark .post-grid
    val ElevatedSurface = Color(0xFF1D1E1F)  // .ripro-dark .dropdown
    val Border = Color(0xFF2B2C2E)
    val TextPrimary = Color(0xFFEEEEEE)
    val TextSecondary = Color(0xFFA1A1AA)
    val BrandRed = Color(0xFFE52329)         // GAMER red from site logo
    val AccentAmber = Color(0xFFFFC107)      // .navbar-button
    val AccentOrange = Color(0xFFFF9800)     // active dot / alert

    // Black-Gold download box (.bdp-container)
    val BdpContainerBg = Color(0xFF111111)
    val BdpHeaderStart = Color(0xFF1C1710)
    val BdpHeaderEnd = Color(0xFF2D2417)
    val BdpBorder = Color(0xFF3D311D)
    val BdpCardBg = Color(0xFF141414)
    val BdpGold = Color(0xFFE5C185)
    val BdpGoldMuted = Color(0xFFD1B480)
    val BdpPwdBg = Color(0xFF1B1915)
    val BdpPwdBorder = Color(0xFF443722)
}

private val Switch520ColorScheme = darkColorScheme(
    primary = RiproColors.AccentAmber,
    onPrimary = Color(0xFF141414),
    secondary = RiproColors.BrandRed,
    onSecondary = Color.White,
    tertiary = RiproColors.BdpGold,
    background = RiproColors.Background,
    onBackground = RiproColors.TextPrimary,
    surface = RiproColors.CardSurface,
    onSurface = RiproColors.TextPrimary,
    surfaceVariant = RiproColors.ElevatedSurface,
    onSurfaceVariant = RiproColors.TextSecondary,
    outline = RiproColors.Border
)

@Composable
fun Switch520Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Switch520ColorScheme,
        content = content
    )
}
