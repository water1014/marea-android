package com.marea.android.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.marea.android.design.tokens.MareaColors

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
        content = content
    )
}
