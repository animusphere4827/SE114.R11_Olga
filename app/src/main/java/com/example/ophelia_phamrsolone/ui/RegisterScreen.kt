package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import androidx.compose.ui.platform.LocalFocusManager
import com.example.ophelia_phamrsolone.R

@Composable
fun RegisterScreen(
    onBack: (String) -> Unit,
    /** name, phone, role (User | Owner), email, password, done(error) */
    onRegister: (String, String, String, String, String, (String?) -> Unit) -> Unit,
    initialEmail: String = "",
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("User") }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val ready = !busy && name.isNotBlank() && phone.isNotBlank() && email.isNotBlank() && password.isNotEmpty()

    fun submit() {
        if (!ready) return
        focus.clearFocus()
        busy = true
        error = null
        onRegister(name.trim(), phone.trim(), role, email.trim(), password) { message ->
            busy = false
            error = message
        }
    }

    AuthPage("Đăng ký", busy, { onBack(email.trim()) },
        "Người thuê tìm phòng và đặt lịch xem; chủ trọ đăng phòng và mở khung giờ cho xem. Dùng email để đăng nhập, số điện thoại để hai bên liên hệ khi lịch hẹn được xác nhận.",
        registration = true) {
        Text("Tạo tài khoản RoomCy", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(role == "User", { role = "User" }, { Text("Tôi tìm phòng") }, Modifier.weight(1f), enabled = !busy)
            FilterChip(role == "Owner", { role = "Owner" }, { Text("Tôi là chủ trọ") }, Modifier.weight(1f), enabled = !busy)
        }
        Spacer(Modifier.height(8.dp))
        AuthField(name, { name = it; error = null }, "Họ và tên", R.drawable.ic_auth_user, KeyboardType.Text, !busy)
        AuthField(phone, { phone = it; error = null }, "Số điện thoại", R.drawable.ic_auth_phone, KeyboardType.Phone, !busy)
        Credentials(email, { email = it; error = null }, password, { password = it; error = null }, busy, ::submit)
        Text("Mật khẩu từ 6 đến 72 ký tự", Modifier.fillMaxWidth().padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AuthSubmit("Tạo tài khoản", busy, ready, error, ::submit)
        TextButton(onClick = { onBack(email.trim()) }, enabled = !busy) { Text("Đã có tài khoản? Đăng nhập") }
    }
}

@Preview(widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun RegisterPreview() {
    CrypterTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            RegisterScreen(onBack = {}, onRegister = { _, _, _, _, _, _ -> })
        }
    }
}
