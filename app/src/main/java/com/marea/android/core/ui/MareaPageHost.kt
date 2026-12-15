package com.marea.android.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.design.tokens.MareaColors

@Composable
fun MareaPageHost(destination: MareaDestination) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = destination.title,
            fontFamily = FontFamily.Serif,
            fontSize = 28.sp,
            color = MareaColors.SecondaryText
        )
    }
}
