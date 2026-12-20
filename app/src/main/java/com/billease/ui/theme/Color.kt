package com.billease.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Brand Blue
val BluePrimary = Color(0xFF2563EB)
val BlueOnPrimary = Color(0xFFFFFFFF)
val BlueSoft = Color(0xFFEFF6FF)
val BlueContainer = Color(0xFFDBEAFE)
val BlueDark = Color(0xFF1D4ED8)

// AI / Insights Violet
val VioletAccent = Color(0xFF9333EA)
val VioletSoft = Color(0xFFFAF5FF)
val VioletContainer = Color(0xFFF3E8FF)
val VioletBorder = Color(0xFFE9D5FF)

// Signature Gradient (for accents, badges, chart highlights)
val BrandGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF1683FF),
        Color(0xFF2563EB),
        Color(0xFF9333EA)
    )
)

// Neutral System (Light-first)
val BackgroundLight = Color(0xFFF8FAFC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnSurfaceLight = Color(0xFF0F172A)
val OnSurfaceVariantLight = Color(0xFF475569)
val MutedTextLight = Color(0xFF64748B)
val OutlineLight = Color(0xFFE2E8F0)

// Semantic Colors
val PositiveGreen = Color(0xFF059669)
val PositiveGreenContainer = Color(0xFFECFDF5)

val PendingOrange = Color(0xFFD97706)
val PendingOrangeContainer = Color(0xFFFFFBEB)

val NegativeRed = Color(0xFFDC2626)
val NegativeRedContainer = Color(0xFFFEF2F2)

// Compatibility aliases
val NavyPrimary = BluePrimary
val EmeraldSecondary = PositiveGreen
val ErrorRed = NegativeRed
val ErrorContainerLight = NegativeRedContainer
val SuccessGreen = PositiveGreen
val SuccessContainerLight = PositiveGreenContainer
