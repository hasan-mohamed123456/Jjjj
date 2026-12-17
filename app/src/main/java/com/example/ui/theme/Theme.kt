package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class WatsChatColors(
    val chatWallpaper: Color,
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val onBubble: Color,
    val bubbleTimestamp: Color,
    val unreadBadge: Color,
    val onUnreadBadge: Color,
    val readTick: Color,
    val divider: Color,
    val topBarContainer: Color,
    val onTopBar: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val urgentAccent: Color
)

val LocalWatsChatColors = staticCompositionLocalOf {
    WatsChatColors(
        chatWallpaper = LightChatWallpaper,
        outgoingBubble = LightOutgoingBubble,
        incomingBubble = LightIncomingBubble,
        onBubble = LightOnSurface,
        bubbleTimestamp = LightOnSurfaceMuted,
        unreadBadge = AuraIndigoPrimary,
        onUnreadBadge = Color.White,
        readTick = ReadTickCyan,
        divider = LightDivider,
        topBarContainer = LightSurface,
        onTopBar = AuraIndigoPrimary,
        glassSurface = Color(0xFFFFFFFF).copy(alpha = 0.94f),
        glassBorder = LightDivider,
        urgentAccent = UrgentCoral
    )
}

private val LightColorScheme = lightColorScheme(
    primary = AuraIndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = AuraLavenderContainerLight,
    onPrimaryContainer = AuraDeepViolet,
    secondary = AuraCyanSecondary,
    onSecondary = Color.White,
    secondaryContainer = AuraAquaContainerLight,
    onSecondaryContainer = LightOnSurface,
    tertiary = AuraRoseTertiary,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightDivider,
    error = CallDeclineRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = AuraIndigoDarkPrimary,
    onPrimary = Color(0xFF051332),
    primaryContainer = AuraIndigoContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AuraNeonAqua,
    onSecondary = Color(0xFF03192E),
    secondaryContainer = AuraSlateContainerDark,
    onSecondaryContainer = DarkOnSurface,
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF051332),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkDivider,
    error = CallDeclineRed,
    onError = Color.White
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WatsChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        WatsChatColors(
            chatWallpaper = DarkChatWallpaper,
            outgoingBubble = DarkOutgoingBubble,
            incomingBubble = DarkIncomingBubble,
            onBubble = DarkOnSurface,
            bubbleTimestamp = DarkOnSurfaceMuted,
            unreadBadge = AuraNeonAqua,
            onUnreadBadge = Color(0xFF03192E),
            readTick = ReadTickCyan,
            divider = DarkDivider,
            topBarContainer = DarkSurface,
            onTopBar = DarkOnSurface,
            glassSurface = DarkSurface.copy(alpha = 0.94f),
            glassBorder = Color(0xFF1E3663),
            urgentAccent = UrgentCoral
        )
    } else {
        WatsChatColors(
            chatWallpaper = LightChatWallpaper,
            outgoingBubble = LightOutgoingBubble,
            incomingBubble = LightIncomingBubble,
            onBubble = LightOnSurface,
            bubbleTimestamp = LightOnSurfaceMuted,
            unreadBadge = AuraIndigoPrimary,
            onUnreadBadge = Color.White,
            readTick = AuraIndigoPrimary,
            divider = LightDivider,
            topBarContainer = LightSurface,
            onTopBar = AuraIndigoPrimary,
            glassSurface = Color.White.copy(alpha = 0.95f),
            glassBorder = LightDivider,
            urgentAccent = UrgentCoral
        )
    }

    CompositionLocalProvider(LocalWatsChatColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
