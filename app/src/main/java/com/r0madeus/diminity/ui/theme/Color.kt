package com.r0madeus.diminity.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class DiminityColorTokens(
    val canvas: Color,
    val surface: Color,
    val elevated: Color,
    val overlay: Color,
    val border: Color,
    val borderStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val signalRec: Color,
    val statusOk: Color,
    val statusWarn: Color,
)

val DarkMonochromeTokens = DiminityColorTokens(
    canvas = Color(0xFF09090B),
    surface = Color(0xFF111114),
    elevated = Color(0xFF18181D),
    overlay = Color(0xFF141418),
    border = Color(0xFF27272C),
    borderStrong = Color(0xFF3A3A42),
    inkPrimary = Color(0xFFFAFAFA),
    inkSecondary = Color(0xFF9A9AA3),
    inkMuted = Color(0xFF63636B),
    accentPrimary = Color(0xFFFAFAFA),
    onAccentPrimary = Color(0xFF09090B),
    signalRec = Color(0xFFE5484D),
    statusOk = Color(0xFF4ADE80),
    statusWarn = Color(0xFFF59E0B),
)

val LightMonochromeTokens = DiminityColorTokens(
    canvas = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    elevated = Color(0xFFF4F4F5),
    overlay = Color(0xFFFFFFFF),
    border = Color(0xFFE4E4E7),
    borderStrong = Color(0xFFA1A1AA),
    inkPrimary = Color(0xFF09090B),
    inkSecondary = Color(0xFF52525B),
    inkMuted = Color(0xFFA1A1AA),
    accentPrimary = Color(0xFF09090B),
    onAccentPrimary = Color(0xFFFAFAFA),
    signalRec = Color(0xFFE5484D),
    statusOk = Color(0xFF16A34A),
    statusWarn = Color(0xFFD97706),
)
