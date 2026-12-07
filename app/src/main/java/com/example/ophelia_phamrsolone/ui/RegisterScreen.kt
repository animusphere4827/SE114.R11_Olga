package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onSendOtp: (phone: String, onFinished: () -> Unit) -> Unit,
    onRegister: (name: String, phone: String, role: String, otp: String, onFinished: () -> Unit) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("User") }
    var sending by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }

    AccountPage {
        ReturnButton("Về đăng nhập", onBack)
        AccountHeader("Tạo tài khoản", "Xác thực số điện thoại để bắt đầu.")
        AccountForm {
            AccountField(name, { name = it }, "Họ và tên", enabled = !submitting)
            Text("Loại tài khoản", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountRole("Khách hàng", role == "User", !submitting, Modifier.weight(1f)) { role = "User" }
                AccountRole("Chủ quán", role == "Owner", !submitting, Modifier.weight(1f)) { role = "Owner" }
            }
            HorizontalDivider()
            PhoneOtpFields(phone, { phone = it }, otp, { otp = it }, sending, submitting) {
                sending = true
                onSendOtp(phone.trim()) { sending = false }
            }
            AccountAction("Tạo tài khoản", "Đang tạo tài khoản…", submitting,
                !sending && name.isNotBlank() && phone.isNotBlank()) {
                submitting = true
                onRegister(name.trim(), phone.trim(), role, otp) { submitting = false }
            }
        }
    }
}

@Composable
private fun AccountRole(label: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier, shape = MaterialTheme.shapes.medium,
        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            Modifier.fillMaxWidth().selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(widthDp = 360, heightDp = 760, showBackground = true)
@Composable
private fun RegisterPreview() {
    CrypterTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            RegisterScreen(onBack = {}, onSendOtp = { _, _ -> }, onRegister = { _, _, _, _, _ -> })
        }
    }
}
