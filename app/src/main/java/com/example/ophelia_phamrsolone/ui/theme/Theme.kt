package com.example.ophelia_phamrsolone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = WhatTheFoodBlueBright,
    secondary = WhatTheFoodBlueLight,
    tertiary = WhatTheFoodGold,
    background = WhatTheFoodNavy,
    surface = Color(0xFF10233B),
    onPrimary = Color.White,
    onBackground = Color(0xFFE3EDF7),
    onSurface = Color(0xFFE3EDF7),
)

private val LightColorScheme = lightColorScheme(
    primary = WhatTheFoodBlue,
    onPrimary = Color.White,
    secondary = WhatTheFoodBlueLight,
    tertiary = WhatTheFoodGreen,
    background = WhatTheFoodBackground,
    surface = WhatTheFoodCard,
    onBackground = WhatTheFoodTextPrimary,
    onSurface = WhatTheFoodTextPrimary,
)

@Composable
fun Ophelia_PhamrsoloneTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
