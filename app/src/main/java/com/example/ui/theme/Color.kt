package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Warm Atelier Paper (available when Light Mode is chosen in Settings)
val PaperBg = Color(0xFFFAF8F5)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSubtleSurface = Color(0xFFF3EFE8)
val PaperHairline = Color(0xFFE5DFD3)
val PaperInkPrimary = Color(0xFF1A191E)
val PaperInkSecondary = Color(0xFF5E5A68)

val CraftCobalt = Color(0xFF2563EB)
val CraftCobaltTint = Color(0xFFEFF6FF)
val CraftTeal = Color(0xFF0D9488)
val CraftTealTint = Color(0xFFCCFBF1)
val CraftMarigold = Color(0xFFD97706)
val CraftMarigoldTint = Color(0xFFFEF3C7)
val CraftCrimson = Color(0xFFE11D48)
val CraftCrimsonTint = Color(0xFFFFE4E6)
val CraftViolet = Color(0xFF6D28D9)
val CraftVioletTint = Color(0xFFF3E8FF)
val CraftTerracotta = Color(0xFFEA580C)
val CraftTerracottaTint = Color(0xFFFFEDD5)
val CraftBerry = Color(0xFFDB2777)
val CraftBerryTint = Color(0xFFFCE7F3)
val CraftIndigo = Color(0xFF3730A3)
val CraftIndigoTint = Color(0xFFE0E7FF)

// Dark Palette — Deep Obsidian-Slate with Subtle Atmospheric Tints (Default)
val ObsidianBg = Color(0xFF090C12)
val ObsidianSurface = Color(0xFF101520)
val ObsidianElevated = Color(0xFF171E2D)
val ObsidianHairline = Color(0xFF232B3D)
val ObsidianInkPrimary = Color(0xFFF4F7FB)
val ObsidianInkSecondary = Color(0xFF8C97AA)

val DarkEmerald = Color(0xFF10B981)
val DarkEmeraldWash = Color(0xFF0B221D)
val DarkCobalt = Color(0xFF38BDF8)
val DarkCobaltWash = Color(0xFF0D1D2F)
val DarkMarigold = Color(0xFFF59E0B)
val DarkMarigoldWash = Color(0xFF251E11)
val DarkCrimson = Color(0xFFF87171)
val DarkCrimsonWash = Color(0xFF2A1419)
val DarkViolet = Color(0xFF8B5CF6)
val DarkVioletWash = Color(0xFF1A152E)
val DarkTerracotta = Color(0xFFFB923C)
val DarkTerracottaWash = Color(0xFF281911)
val DarkRose = Color(0xFFF43F5E)
val DarkRoseWash = Color(0xFF261321)
val DarkTeal = Color(0xFF14B8A6)
val DarkTealWash = Color(0xFF0B2026)

@Immutable
data class StudyExtendedColors(
    val cardSurface: Color,
    val cardElevated: Color,
    val hairlineBorder: Color,
    val mastery: Color,
    val masteryContainer: Color,
    val weak: Color,
    val weakContainer: Color,
    val xpAmber: Color,
    val xpAmberContainer: Color,
    val subtleText: Color,
    val violet: Color,
    val violetContainer: Color,
    val sky: Color,
    val skyContainer: Color,
    val pink: Color,
    val pinkContainer: Color,
    val orange: Color,
    val orangeContainer: Color,
    val indigo: Color,
    val indigoContainer: Color,
)

val LightStudyExtendedColors = StudyExtendedColors(
    cardSurface = PaperSurface,
    cardElevated = PaperSubtleSurface,
    hairlineBorder = PaperHairline,
    mastery = CraftTeal,
    masteryContainer = CraftTealTint,
    weak = CraftCrimson,
    weakContainer = CraftCrimsonTint,
    xpAmber = CraftMarigold,
    xpAmberContainer = CraftMarigoldTint,
    subtleText = PaperInkSecondary,
    violet = CraftViolet,
    violetContainer = CraftVioletTint,
    sky = CraftCobalt,
    skyContainer = CraftCobaltTint,
    pink = CraftBerry,
    pinkContainer = CraftBerryTint,
    orange = CraftTerracotta,
    orangeContainer = CraftTerracottaTint,
    indigo = CraftIndigo,
    indigoContainer = CraftIndigoTint,
)

val DarkStudyExtendedColors = StudyExtendedColors(
    cardSurface = ObsidianSurface,
    cardElevated = ObsidianElevated,
    hairlineBorder = ObsidianHairline,
    mastery = DarkEmerald,
    masteryContainer = DarkEmeraldWash,
    weak = DarkCrimson,
    weakContainer = DarkCrimsonWash,
    xpAmber = DarkMarigold,
    xpAmberContainer = DarkMarigoldWash,
    subtleText = ObsidianInkSecondary,
    violet = DarkViolet,
    violetContainer = DarkVioletWash,
    sky = DarkCobalt,
    skyContainer = DarkCobaltWash,
    pink = DarkRose,
    pinkContainer = DarkRoseWash,
    orange = DarkTerracotta,
    orangeContainer = DarkTerracottaWash,
    indigo = DarkTeal,
    indigoContainer = DarkTealWash,
)

val LocalStudyColors = staticCompositionLocalOf { DarkStudyExtendedColors }
