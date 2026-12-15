package com.marea.android.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.marea.android.R
import com.marea.android.design.tokens.MareaColors

/** Source Han Serif includes both Simplified Chinese glyphs and a matching Latin serif design. */
val MareaSourceHanSerif = FontFamily(Font(R.font.source_han_serif_sc))

private val MareaTypography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = MareaSourceHanSerif),
        displayMedium = base.displayMedium.copy(fontFamily = MareaSourceHanSerif),
        displaySmall = base.displaySmall.copy(fontFamily = MareaSourceHanSerif),
        headlineLarge = base.headlineLarge.copy(fontFamily = MareaSourceHanSerif),
        headlineMedium = base.headlineMedium.copy(fontFamily = MareaSourceHanSerif),
        headlineSmall = base.headlineSmall.copy(fontFamily = MareaSourceHanSerif),
        titleLarge = base.titleLarge.copy(fontFamily = MareaSourceHanSerif),
        titleMedium = base.titleMedium.copy(fontFamily = MareaSourceHanSerif),
        titleSmall = base.titleSmall.copy(fontFamily = MareaSourceHanSerif),
        bodyLarge = base.bodyLarge.copy(fontFamily = MareaSourceHanSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = MareaSourceHanSerif),
        bodySmall = base.bodySmall.copy(fontFamily = MareaSourceHanSerif),
        labelLarge = base.labelLarge.copy(fontFamily = MareaSourceHanSerif),
        labelMedium = base.labelMedium.copy(fontFamily = MareaSourceHanSerif),
        labelSmall = base.labelSmall.copy(fontFamily = MareaSourceHanSerif)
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
