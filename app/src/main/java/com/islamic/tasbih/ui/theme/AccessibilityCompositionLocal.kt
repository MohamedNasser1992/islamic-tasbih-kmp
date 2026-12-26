package com.islamic.tasbih.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalAccessibilityMode = compositionLocalOf { false }

@Composable
fun minAccessibleTouchTarget(): Dp {
    return if (LocalAccessibilityMode.current) 64.dp else 48.dp
}
