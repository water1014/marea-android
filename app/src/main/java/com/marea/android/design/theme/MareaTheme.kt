package com.marea.android.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import com.marea.android.design.tokens.MareaColors

private val MareaTypography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Cursive),
        displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Cursive),
        displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Cursive),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Cursive),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Cursive),
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Cursive),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Cursive),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.SansSerif),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.SansSerif),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.SansSerif),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.SansSerif),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.SansSerif),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.SansSerif)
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
