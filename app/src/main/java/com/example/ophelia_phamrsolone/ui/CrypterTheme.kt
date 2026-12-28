package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Bảng màu RoomCy.
 * Màu chủ đạo là xanh da trời (#1976D2), sáng hơn màu logo một chút cho giao diện nhẹ nhàng.
 * Màu xanh đậm của logo (#0148A0) dành cho chữ đậm và logo. Màu xanh ngọc của chữ "Cy" (#00A88A)
 * chỉ dùng làm điểm nhấn phụ (tertiary), để toàn app vẫn giữ tông xanh lam là chính.
 * Mọi màn hình đều lấy màu qua MaterialTheme.colorScheme, nên muốn đổi màu chỉ cần sửa ở file này.
 */
object RoomCyColors {
    val Blue = Color(0xFF1976D2)        // xanh da trời: nút chính, thanh điều hướng, giá phòng
    val LogoBlue = Color(0xFF0148A0)    // xanh đậm đúng màu logo
    val BlueDark = Color(0xFF0D3C73)    // chữ đậm trên nền xanh nhạt
    val BlueLight = Color(0xFFDDEEFF)   // nền ô được chọn, chip đang bật
    val BlueTint = Color(0xFFF4F9FF)    // nền màn hình, ánh xanh da trời rất nhạt
    val Teal = Color(0xFF00A88A)        // màu chữ "Cy", chỉ dùng làm điểm nhấn
}

/** Giao diện sáng (mặc định). */
private val Day = lightColorScheme(
    primary = RoomCyColors.Blue, onPrimary = Color.White,
    primaryContainer = RoomCyColors.BlueLight, onPrimaryContainer = RoomCyColors.BlueDark,
    secondary = Color(0xFF3A6FA8), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F1FD), onSecondaryContainer = Color(0xFF12305A),
    tertiary = RoomCyColors.Teal, onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5F5EE), onTertiaryContainer = Color(0xFF00382D),
    background = RoomCyColors.BlueTint, onBackground = Color(0xFF0F1E36),
    surface = Color.White, onSurface = Color(0xFF0F1E36),
    surfaceVariant = Color(0xFFE6EFFA), onSurfaceVariant = Color(0xFF46597A),
    // Nền của thẻ (Card), khung thông tin... Phải khai báo đủ, nếu không Material tự dùng màu tím mặc định.
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEBF3FD), surfaceContainerHigh = Color(0xFFE4EEFB),
    surfaceContainerHighest = Color(0xFFDCE9F9), surfaceTint = RoomCyColors.Blue,
    outline = Color(0xFF6A7C99), outlineVariant = Color(0xFFD3E2F4),
)

/** Giao diện tối: vẫn tông xanh lam nhưng sáng hơn để đọc rõ trên nền tối. */
private val Night = darkColorScheme(
    primary = Color(0xFF9CCBFF), onPrimary = Color(0xFF00315F),
    primaryContainer = Color(0xFF0B3F86), onPrimaryContainer = Color(0xFFDCE7FA),
    secondary = Color(0xFFB4CAEB), onSecondary = Color(0xFF1C3354),
    secondaryContainer = Color(0xFF2C4669), onSecondaryContainer = Color(0xFFDCE7FA),
    tertiary = Color(0xFF5FDCC0), onTertiary = Color(0xFF00382D),
    tertiaryContainer = Color(0xFF005142), onTertiaryContainer = Color(0xFFD5F5EE),
    background = Color(0xFF0D1626), onBackground = Color(0xFFE8F0FF),
    surface = Color(0xFF15223A), onSurface = Color(0xFFE8F0FF),
    surfaceVariant = Color(0xFF283A57), onSurfaceVariant = Color(0xFFBCCCE6),
    surfaceContainerLowest = Color(0xFF0B1322), surfaceContainerLow = Color(0xFF15223A),
    surfaceContainer = Color(0xFF1C2B46), surfaceContainerHigh = Color(0xFF233451),
    surfaceContainerHighest = Color(0xFF2A3D5C), surfaceTint = Color(0xFFA9C7FF),
    outline = Color(0xFF94A9C9), outlineVariant = Color(0xFF3D5072),
)

/** Cỡ chữ hơi lớn hơn mặc định để dễ đọc trên điện thoại. */
private val Base = Typography()
private val RoomCyTypography = Base.copy(
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = Base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    labelLarge = Base.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
)

/**
 * Theme dùng cho toàn app. Tên CrypterTheme được giữ lại để không phải sửa các chỗ đang gọi.
 * Tự đổi sáng/tối theo cài đặt của điện thoại.
 */
@Composable
internal fun CrypterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Night else Day,
        typography = RoomCyTypography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
