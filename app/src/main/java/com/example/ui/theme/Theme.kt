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
    val onTopBar: Color
)

val LocalWatsChatColors = staticCompositionLocalOf {
    WatsChatColors(
        chatWallpaper = LightChatWallpaper,
        outgoingBubble = LightOutgoingBubble,
        incomingBubble = LightIncomingBubble,
        onBubble = LightOnSurface,
        bubbleTimestamp = LightOnSurfaceMuted,
        unreadBadge = EmeraldLightAccent,
        onUnreadBadge = Color.White,
        readTick = ReadTickBlue,
        divider = LightDivider,
        topBarContainer = LightBackground,
        onTopBar = EmeraldPrimary
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = TealSoftContainer,
    onPrimaryContainer = TealDeep,
    secondary = EmeraldVibrant,
    onSecondary = Color.White,
    secondaryContainer = MintContainerLight,
    onSecondaryContainer = LightOnSurface,
    tertiary = EmeraldLightAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightBackground,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightDivider,
    error = CallDeclineRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = Color(0xFF002119),
    primaryContainer = MintContainerDark,
    onPrimaryContainer = Color(0xFFD9FDD3),
    secondary = EmeraldLightAccent,
    onSecondary = Color(0xFF002119),
    secondaryContainer = TealDarkSurfaceContainer,
    onSecondaryContainer = DarkOnSurface,
    tertiary = ReadTickBlue,
    onTertiary = DarkBackground,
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
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
            unreadBadge = EmeraldVibrant,
            onUnreadBadge = Color(0xFF002119),
            readTick = ReadTickBlue,
            divider = DarkDivider,
            topBarContainer = DarkSurface,
            onTopBar = DarkOnSurface
        )
    } else {
        WatsChatColors(
            chatWallpaper = LightChatWallpaper,
            outgoingBubble = LightOutgoingBubble,
            incomingBubble = LightIncomingBubble,
            onBubble = LightOnSurface,
            bubbleTimestamp = LightOnSurfaceMuted,
            unreadBadge = EmeraldLightAccent,
            onUnreadBadge = Color.White,
            readTick = ReadTickBlue,
            divider = LightDivider,
            topBarContainer = LightBackground,
            onTopBar = EmeraldPrimary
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
