package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Khung chuẩn của một màn hình.
 * - Màn hình chính của một tab (không có [onBack]): dải màu xanh ở đầu trang giống trang chủ,
 *   có tiêu đề, dòng mô tả [subtitle] và phần [header] tùy chọn (ví dụ bộ lọc trạng thái).
 * - Màn hình con (có [onBack]): thanh tiêu đề trắng gọn với nút quay lại, luôn cố định ở trên.
 * [bottomBar]: thanh hành động cố định ở đáy (ví dụ "Đặt lịch xem phòng").
 * [scroll]: cho phép màn hình gọi tự cuộn tới một mục.
 */
@Composable
internal fun ScreenColumn(
    title: String,
    onBack: (() -> Unit)? = null,
    scroll: ScrollState = rememberScrollState(),
    bottomBar: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (onBack != null) TopBar(title, onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)) {
            if (onBack == null) TabHeader(title, subtitle, header)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Space.lg).padding(top = if (onBack == null) Space.lg else 0.dp, bottom = Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.md),
                content = content,
            )
        }
        if (bottomBar != null) Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.sm)) { bottomBar() }
        }
    }
}

/** Dải màu xanh đầu trang của các tab chính: tiêu đề chữ trắng + mô tả ngắn + phần mở rộng. */
@Composable
private fun TabHeader(title: String, subtitle: String?, extra: (@Composable ColumnScope.() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth()
            .background(HeaderBrush)
            .padding(start = Space.lg, end = Space.lg, top = Space.xl, bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
        if (extra != null) { Spacer(Modifier.height(Space.sm)); extra() }
    }
}

@Composable
internal fun ReturnButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.medium,
    ) { Text(label) }
}

@Composable
internal fun AccountSummary(name: String, phone: String, role: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name.ifBlank { "Người dùng RoomCy" }, style = MaterialTheme.typography.titleLarge)
            if (phone.isNotBlank()) Text(phone)
            Text(if (role.equals("Owner", true)) "Chủ trọ" else "Người thuê")
        }
    }
}
