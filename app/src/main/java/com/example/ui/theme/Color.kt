package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Official Mensagem Brand Palette
val DeepBlack = Color(0xFF050B14)
val NavySurface = Color(0xFF071522)
val DarkBlueSurface = Color(0xFF102B43)
val DarkBlueElevated = Color(0xFF143552)
val CyanPrimary = Color(0xFF16B8F4)
val LuminousCyan = Color(0xFF55F0FF)
val ElectricBlue = Color(0xFF0E8FE8)
val PureWhite = Color(0xFFFFFFFF)
val SoftWhite = Color(0xFFE6F2FF)
val MutedText = Color(0xFF8FA8C2)
val MessageGray = Color(0xFF202D3A)
val GlassStroke = Color(0x3355F0FF)
val GlassFill = Color(0x990D2136)

// Additional Theme Accents
val NeonBlueAccent = Color(0xFF38BDF8)
val PurpleAccent = Color(0xFF9D7BFF)
val EmeraldAccent = Color(0xFF10E0A0)
val OnlineGreen = Color(0xFF22E58A)
val DangerRed = Color(0xFFFF5C72)
val WarningAmber = Color(0xFFFFB648)

// Light Mode Tokens
val LightBackground = Color(0xFFF3F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE3EEF8)
val LightOnBackground = Color(0xFF071522)
val LightBubbleIncoming = Color(0xFFE7EFF6)

fun parseHexColorOrDefault(hex: String, fallback: Color = CyanPrimary): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorLong = when (clean.length) {
            6 -> ("FF$clean").toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(colorLong)
    } catch (_: Exception) {
        fallback
    }
}
