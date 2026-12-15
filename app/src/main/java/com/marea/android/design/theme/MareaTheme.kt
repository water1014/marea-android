package com.marea.android.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import com.marea.android.design.tokens.MareaColors

/**
 * 暂时用系统衬线：中文落到 Noto Serif CJK，英文落到系统 serif。
 * 以后要换自定义字体：把字体文件放进 app/src/main/res/font/，
 * 再把下面这一行换成 FontFamily(Font(R.font.你的字体))。
 */
val MareaSerif: FontFamily = FontFamily.Serif

private val MareaTypography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = MareaSerif),
        displayMedium = base.displayMedium.copy(fontFamily = MareaSerif),
        displaySmall = base.displaySmall.copy(fontFamily = MareaSerif),
        headlineLarge = base.headlineLarge.copy(fontFamily = MareaSerif),
        headlineMedium = base.headlineMedium.copy(fontFamily = MareaSerif),
        headlineSmall = base.headlineSmall.copy(fontFamily = MareaSerif),
        titleLarge = base.titleLarge.copy(fontFamily = MareaSerif),
        titleMedium = base.titleMedium.copy(fontFamily = MareaSerif),
        titleSmall = base.titleSmall.copy(fontFamily = MareaSerif),
        bodyLarge = base.bodyLarge.copy(fontFamily = MareaSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = MareaSerif),
        bodySmall = base.bodySmall.copy(fontFamily = MareaSerif),
        labelLarge = base.labelLarge.copy(fontFamily = MareaSerif),
        labelMedium = base.labelMedium.copy(fontFamily = MareaSerif),
        labelSmall = base.labelSmall.copy(fontFamily = MareaSerif)
    )
}

@Composable
fun MareaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = MareaColors.Accent,
            background = MareaColors.Background,
            surface = MareaColors.Surface,
            onBackground = MareaColors.PrimaryText,
            onSurface = MareaColors.PrimaryText
        ),
        typography = MareaTypography,
        content = content
    )
}
