package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Day = lightColorScheme(
    primary = Color(0xFF1452B7), onPrimary = Color.White,
    primaryContainer = Color(0xFFDAE8FF), onPrimaryContainer = Color(0xFF0D326F),
    secondary = Color(0xFF375678), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFEAF7), onSecondaryContainer = Color(0xFF173552),
    background = Color(0xFFF3F6FB), onBackground = Color(0xFF142239),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF142239),
    surfaceVariant = Color(0xFFE6EDF8), onSurfaceVariant = Color(0xFF475A73),
    surfaceContainer = Color(0xFFEAF0FA), surfaceContainerLow = Color(0xFFFFFFFF),
    outline = Color(0xFF63728B), outlineVariant = Color(0xFFCED9EA),
)
private val Night = darkColorScheme(
    primary = Color(0xFFABC9FF), onPrimary = Color(0xFF092C63),
    primaryContainer = Color(0xFF214778), onPrimaryContainer = Color(0xFFDAE8FF),
    secondary = Color(0xFFB7CCE7), onSecondary = Color(0xFF20354C),
    secondaryContainer = Color(0xFF304760), onSecondaryContainer = Color(0xFFDBE8F9),
    background = Color(0xFF111927), onBackground = Color(0xFFEAF1FF),
    surface = Color(0xFF192538), onSurface = Color(0xFFEAF1FF),
    surfaceVariant = Color(0xFF2B3B53), onSurfaceVariant = Color(0xFFBECEE5),
    surfaceContainer = Color(0xFF202E44), surfaceContainerLow = Color(0xFF192538),
    outline = Color(0xFF9AAFCB), outlineVariant = Color(0xFF41536D),
)
private val Base = Typography()
private val CrypterTypography = Base.copy(
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = Base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    labelLarge = Base.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
internal fun CrypterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Night else Day,
        typography = CrypterTypography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
