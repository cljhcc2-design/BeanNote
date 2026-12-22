package com.beanowners.beannote.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Coffee = Color(0xFF6B4226)
val CoffeeDark = Color(0xFF4A2C1A)
val Cream = Color(0xFFF8F3EE)
val Latte = Color(0xFFEADBC8)
val Leaf = Color(0xFF4E7D4A)

/** 카테고리별 배지 색 */
fun categoryColor(cat: String): Color = when (cat) {
    "품종" -> Color(0xFF4E7D4A)
    "가공" -> Color(0xFF2F6E8F)
    "발효" -> Color(0xFF8A4FA3)
    "등급·품질" -> Color(0xFF9A6B1F)
    "디카페인" -> Color(0xFF5B6B7A)
    "시세" -> Color(0xFFB4463A)
    "작황" -> Color(0xFF4E7D4A)
    "시장" -> Color(0xFF2F6E8F)
    "규제" -> Color(0xFF5B6B7A)
    "경매" -> Color(0xFF9A6B1F)
    else -> Coffee
}

private val scheme = lightColorScheme(
    primary = Coffee,
    onPrimary = Color.White,
    primaryContainer = Latte,
    onPrimaryContainer = CoffeeDark,
    secondary = Leaf,
    background = Cream,
    onBackground = Color(0xFF2A1E17),
    surface = Color.White,
    onSurface = Color(0xFF2A1E17),
    surfaceVariant = Color(0xFFF1E8DF),
    onSurfaceVariant = Color(0xFF6E5D52),
    surfaceContainer = Color(0xFFF3EBE3),
    secondaryContainer = Latte,
    onSecondaryContainer = CoffeeDark,
    outline = Color(0xFFD9CABC),
)

@Composable
fun BeanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
