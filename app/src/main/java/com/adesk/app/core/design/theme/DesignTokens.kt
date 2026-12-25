package com.adesk.app.core.design.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Единственное место значений дизайна.
 * Менять скругления, отступы, размеры и тайминги — только здесь.
 */
object DesignTokens {
    // Отступы
    val spaceXs = 4.dp
    val spaceS = 8.dp
    val spaceM = 12.dp
    val spaceL = 16.dp
    val spaceXl = 24.dp
    val spaceXxl = 32.dp

    // Скругления
    val radiusS = 8.dp
    val radiusM = 12.dp
    val radiusL = 16.dp
    val radiusDock = 26.dp

    // Блок ввода
    val dockPadding = 10.dp
    val dockElevation = 2.dp
    val chipHeight = 44.dp

    // Размеры элементов
    val buttonHeight = 48.dp
    val iconSizeM = 24.dp
    val iconSizeL = 48.dp

    // Размеры текста
    val textS = 13.sp
    val textM = 15.sp
    val textL = 17.sp
    val textXl = 21.sp
    val textXxl = 24.sp

    // Физика нажатий
    const val pressedScale = 0.97f
    const val pressAnimMillis = 120
    const val messageWidthFraction = 0.98f

    // Motion: стрелки прокрутки
    const val arrowsIdleHideMillis = 1200L
    const val arrowsFadeInMillis = 150
    const val arrowsFadeOutMillis = 300
}
