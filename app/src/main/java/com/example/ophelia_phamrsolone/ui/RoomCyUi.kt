package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ophelia_phamrsolone.R

/*
 * Các thành phần giao diện dùng chung của RoomCy.
 * Quy ước khoảng cách theo bội số của 4dp: 4, 8, 12, 16, 24.
 * Mọi màu lấy từ MaterialTheme.colorScheme (định nghĩa trong CrypterTheme.kt).
 */

/** Khoảng cách chuẩn, dùng thống nhất cho mọi màn hình. */
internal object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

/** Icon vector trong res/drawable, tô theo màu chữ hiện tại (hoặc màu truyền vào). */
@Composable
internal fun UiIcon(id: Int, contentDescription: String?, modifier: Modifier = Modifier, size: Dp = 20.dp, tint: Color = LocalContentColor.current) {
    Icon(painterResource(id), contentDescription, modifier.size(size), tint = tint)
}

/**
 * Logo RoomCy dạng ngang: biểu tượng ngôi nhà + chữ "Room" xanh lam, "Cy" xanh ngọc.
 * [onDark] = true khi đặt trên nền xanh: chữ chuyển sang trắng và xanh ngọc sáng để vẫn đọc rõ.
 */
@Composable
internal fun RoomCyBrand(modifier: Modifier = Modifier, onDark: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        Image(painterResource(R.drawable.roomcy_icon), contentDescription = null, modifier = Modifier.size(40.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = if (onDark) Color.White else RoomCyColors.LogoBlue)) { append("Room") }
                withStyle(SpanStyle(color = if (onDark) Color(0xFF7FF0D8) else RoomCyColors.Teal)) { append("Cy") }
            },
            fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
        )
    }
}

/**
 * Thanh tiêu đề cố định ở đầu màn hình: nút quay lại (nếu có) + tiêu đề.
 * Dùng cùng một kiểu cho mọi màn hình để khung app luôn ổn định.
 */
@Composable
internal fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = if (onBack != null) Space.xs else Space.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onClick = onBack) { UiIcon(R.drawable.ic_ui_back, "Quay lại", size = 24.dp) }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Khung bao một nhóm nội dung: nền trắng, viền mảnh, có tiêu đề nhỏ phía trên. */
@Composable
internal fun SectionCard(title: String? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Nhãn thông tin nhỏ có icon, ví dụ "20 m²", "Tối đa 3 người". */
@Composable
internal fun FactChip(icon: Int, text: String) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = CircleShape) {
        Row(Modifier.padding(horizontal = Space.md, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UiIcon(icon, null, size = 16.dp)
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Điểm đánh giá: ngôi sao vàng + điểm + số lượt. Chưa có lượt nào thì ghi rõ. */
@Composable
internal fun RatingLine(avg: Double, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (count == 0) {
            Text("Chưa có đánh giá", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            UiIcon(R.drawable.ic_ui_star, null, size = 16.dp, tint = Color(0xFFF5A524))
            Text("%.1f".format(avg), style = MaterialTheme.typography.labelLarge)
            Text("($count)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Trạng thái "không có dữ liệu": icon tròn + tiêu đề + gợi ý bước tiếp theo.
 * Luôn kèm một hành động (nếu có) để người dùng không bị kẹt.
 */
@Composable
internal fun EmptyState(icon: Int, title: String, message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = Space.xl), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            UiIcon(icon, null, size = 32.dp, tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (actionLabel != null && onAction != null) OutlinedButton(onClick = onAction) { Text(actionLabel) }
    }
}

/** Trạng thái lỗi: nói rõ chuyện gì xảy ra và cho nút thử lại ngay tại chỗ. */
@Composable
internal fun ErrorState(message: String, onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(Space.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            UiIcon(R.drawable.ic_ui_error, null)
            Text(message, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRetry) { Text("Thử lại") }
        }
    }
}

/** Khung xám giữ chỗ cho thẻ phòng khi đang tải, để bố cục không bị nhảy. */
@Composable
internal fun RoomCardSkeleton() {
    val tone = MaterialTheme.colorScheme.surfaceVariant
    SectionCard {
        Box(Modifier.fillMaxWidth().height(160.dp).clip(MaterialTheme.shapes.medium).background(tone))
        Box(Modifier.fillMaxWidth(0.7f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(tone))
        Box(Modifier.fillMaxWidth(0.4f).height(18.dp).clip(RoundedCornerShape(4.dp)).background(tone))
    }
}

/** Một dòng trong danh sách mục (trang Tôi): icon tròn + tên + mô tả + mũi tên. */
@Composable
internal fun MenuRow(icon: Int, label: String, description: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            UiIcon(icon, null, tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Ảnh đại diện mặc định: chữ cái đầu của tên trong vòng tròn trắng. */
@Composable
internal fun InitialAvatar(name: String, size: Dp = 64.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
        Text(name.trim().firstOrNull()?.uppercase() ?: "R", fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Bold,
            color = RoomCyColors.LogoBlue)
    }
}

/** Chip lọc đặt trên dải màu xanh: chọn thì nền trắng chữ xanh, chưa chọn thì nền trắng mờ chữ trắng. */
@Composable
internal fun HeaderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = CircleShape,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
        contentColor = if (selected) RoomCyColors.LogoBlue else Color.White,
    ) {
        Text(label, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Hiệu ứng chuyển màu của dải đầu trang (trang chủ, các tab chính, đăng nhập, đăng ký).
 * Chạy chéo từ xanh da trời sáng ở góc trên trái xuống xanh chủ đạo ở góc dưới phải,
 * tạo cảm giác có ánh sáng chiếu từ trên xuống. Sửa màu ở đây là đổi cho mọi màn hình.
 */
internal val HeaderBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF4DB1FF), Color(0xFF2B8BE6), RoomCyColors.Blue),
    start = androidx.compose.ui.geometry.Offset(0f, 0f),
    end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
)
