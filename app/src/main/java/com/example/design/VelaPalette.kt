package com.example.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class VelaColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardElevated: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val hairline: Color,
    val ink: Color,
    val inkSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val destructive: Color,
    val privateCanvas: Color,
    val privateGlass: Color,
    val privateAccent: Color
)

val LightVelaColors = VelaColors(
    isDark = false,
    canvas = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFFFFFFF),
    glassFill = Color(0xE6FFFFFF),
    glassBorder = Color(0x22000000),
    hairline = Color(0x1F000000),
    ink = Color(0xFF000000),
    inkSecondary = Color(0xFF6E6E73),
    accent = Color(0xFF007AFF),
    accentSoft = Color(0x1A007AFF),
    destructive = Color(0xFFFF3B30),
    privateCanvas = Color(0xFFE8EAF0),
    privateGlass = Color(0xE6EFF1F7),
    privateAccent = Color(0xFF5856D6)
)

val DarkVelaColors = VelaColors(
    isDark = true,
    canvas = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardElevated = Color(0xFF2C2C2E),
    glassFill = Color(0xCC1C1C1E),
    glassBorder = Color(0x33FFFFFF),
    hairline = Color(0x24FFFFFF),
    ink = Color(0xFFFFFFFF),
    inkSecondary = Color(0xFF98989F),
    accent = Color(0xFF0A84FF),
    accentSoft = Color(0x260A84FF),
    destructive = Color(0xFFFF453A),
    privateCanvas = Color(0xFF12141A),
    privateGlass = Color(0xCC1E222B),
    privateAccent = Color(0xFF7D7AFF)
)

val LocalVelaColors = staticCompositionLocalOf { LightVelaColors }
