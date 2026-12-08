package com.example.ui.theme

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
data class MensagemExtraColors(
    val incomingBubble: Color = MessageGray,
    val outgoingBubbleStart: Color = CyanPrimary,
    val outgoingBubbleEnd: Color = ElectricBlue,
    val glassFill: Color = GlassFill,
    val glassStroke: Color = GlassStroke,
    val luminousGlow: Color = LuminousCyan,
    val onlineBadge: Color = OnlineGreen,
    val mutedText: Color = MutedText,
    val isLightMode: Boolean = false
)

val LocalMensagemColors = staticCompositionLocalOf { MensagemExtraColors() }

val MensagemShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MensagemTheme(
    themePreset: String = "dark_cyan",
    accentColorHex: String = "#16B8F4",
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val primaryAccent = when (themePreset) {
        "neon_blue" -> NeonBlueAccent
        "purple" -> PurpleAccent
        "green" -> EmeraldAccent
        "custom" -> parseHexColorOrDefault(accentColorHex, CyanPrimary)
        else -> CyanPrimary
    }

    val secondaryAccent = when (themePreset) {
        "purple" -> Color(0xFFC4B5FD)
        "green" -> Color(0xFF6EE7B7)
        "neon_blue" -> LuminousCyan
        "custom" -> primaryAccent.copy(alpha = 0.85f)
        else -> LuminousCyan
    }

    val isLight = themePreset == "light"

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = primaryAccent,
            onPrimary = PureWhite,
            primaryContainer = primaryAccent.copy(alpha = 0.16f),
            onPrimaryContainer = LightOnBackground,
            secondary = ElectricBlue,
            onSecondary = PureWhite,
            tertiary = LuminousCyan,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnBackground,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = Color(0xFF475E75),
            outline = Color(0xFFC0D3E6),
            error = DangerRed,
            onError = PureWhite
        )
    } else {
        darkColorScheme(
            primary = primaryAccent,
            onPrimary = DeepBlack,
            primaryContainer = DarkBlueSurface,
            onPrimaryContainer = SoftWhite,
            secondary = secondaryAccent,
            onSecondary = DeepBlack,
            tertiary = ElectricBlue,
            onTertiary = PureWhite,
            background = DeepBlack,
            onBackground = PureWhite,
            surface = NavySurface,
            onSurface = PureWhite,
            surfaceVariant = DarkBlueSurface,
            onSurfaceVariant = MutedText,
            outline = primaryAccent.copy(alpha = 0.30f),
            error = DangerRed,
            onError = PureWhite
        )
    }

    val extraColors = if (isLight) {
        MensagemExtraColors(
            incomingBubble = LightBubbleIncoming,
            outgoingBubbleStart = primaryAccent,
            outgoingBubbleEnd = ElectricBlue,
            glassFill = Color(0xE6FFFFFF),
            glassStroke = primaryAccent.copy(alpha = 0.25f),
            luminousGlow = primaryAccent,
            onlineBadge = OnlineGreen,
            mutedText = Color(0xFF5A7188),
            isLightMode = true
        )
    } else {
        MensagemExtraColors(
            incomingBubble = MessageGray,
            outgoingBubbleStart = primaryAccent,
            outgoingBubbleEnd = if (themePreset == "purple") Color(0xFF6366F1)
            else if (themePreset == "green") Color(0xFF059669)
            else ElectricBlue,
            glassFill = Color(0xB30B1D30),
            glassStroke = primaryAccent.copy(alpha = 0.28f),
            luminousGlow = secondaryAccent,
            onlineBadge = OnlineGreen,
            mutedText = MutedText,
            isLightMode = false
        )
    }

    CompositionLocalProvider(LocalMensagemColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMensagemTypography(textScale),
            shapes = MensagemShapes,
            content = content
        )
    }
}
