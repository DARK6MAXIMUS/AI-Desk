package com.adesk.app.core.design.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private val CrispPlatform = PlatformTextStyle(includeFontPadding = false)
private val CrispLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun crispStyle(
    weight: FontWeight,
    size: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit = 0.sp
): TextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
    letterSpacing = letterSpacing,
    platformStyle = CrispPlatform,
    lineHeightStyle = CrispLineHeight
)

/**
 * Единая типографика приложения: без лишних отступов шрифта
 * (includeFontPadding = false), ровные межстрочные интервалы и полный набор
 * используемых стилей Material3 — текст на всех экранах одинаково чёткий.
 */
val AiDeskTypography = Typography(
    headlineSmall = crispStyle(FontWeight.SemiBold, DesignTokens.textXxl, 30.sp),
    titleLarge = crispStyle(FontWeight.SemiBold, DesignTokens.textXl, 28.sp),
    titleMedium = crispStyle(FontWeight.Medium, DesignTokens.textL, 24.sp),
    titleSmall = crispStyle(FontWeight.Medium, DesignTokens.textM, 22.sp),
    bodyLarge = crispStyle(FontWeight.Normal, DesignTokens.textL, 26.sp),
    bodyMedium = crispStyle(FontWeight.Normal, DesignTokens.textM, 22.sp),
    bodySmall = crispStyle(FontWeight.Normal, DesignTokens.textS, 19.sp),
    labelLarge = crispStyle(FontWeight.Medium, DesignTokens.textM, 20.sp),
    labelMedium = crispStyle(FontWeight.Medium, DesignTokens.textS, 18.sp, 0.1.sp),
    labelSmall = crispStyle(FontWeight.Normal, DesignTokens.textS, 18.sp, 0.1.sp)
)
