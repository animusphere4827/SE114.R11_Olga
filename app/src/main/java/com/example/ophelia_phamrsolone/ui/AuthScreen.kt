package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun AuthScreen(
    onSendOtp: (String, () -> Unit) -> Unit,
    onLogin: (String, String, () -> Unit) -> Unit,
    onRegister: () -> Unit,
    onBrowse: () -> Unit,
) {
    var phone by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    AccountPage {
        AccountHeader("Đăng nhập", "Dùng số điện thoại và mã OTP để đăng nhập.")
        AccountForm {
            PhoneOtpFields(phone, { phone = it }, otp, { otp = it }, sending, submitting) {
                sending = true
                onSendOtp(phone.trim()) { sending = false }
            }
            AccountAction("Đăng nhập", "Đang đăng nhập…", submitting, !sending && phone.isNotBlank()) {
                submitting = true
                onLogin(phone.trim(), otp) { submitting = false }
            }
        }
        OutlinedButton(
            onClick = onRegister,
            enabled = !submitting && !sending,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Tạo tài khoản") }
        TextButton(onClick = onBrowse, modifier = Modifier.fillMaxWidth()) { Text("Tiếp tục xem món") }
    }
}

@Composable
internal fun AccountPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
internal fun AccountHeader(title: String, description: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CrypterFood", style = MaterialTheme.typography.labelLarge)
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun AccountForm(content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun AccountField(
    value: String, onChange: (String) -> Unit, label: String,
    keyboardType: KeyboardType = KeyboardType.Text, enabled: Boolean = true,
) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        label = { Text(label) }, shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}

@Composable
internal fun PhoneOtpFields(
    phone: String, onPhone: (String) -> Unit, otp: String, onOtp: (String) -> Unit,
    sending: Boolean, submitting: Boolean, onSend: () -> Unit,
) {
    AccountField(phone, onPhone, "Số điện thoại", KeyboardType.Phone, !sending && !submitting)
    FilledTonalButton(
        onClick = onSend,
        enabled = phone.isNotBlank() && !sending && !submitting,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(if (sending) "Đang gửi mã…" else "Gửi mã OTP")
    }
    AccountField(otp, { onOtp(it.filter { digit -> digit in '0'..'9' }.take(6)) }, "Mã OTP (6 chữ số)",
        KeyboardType.Number, !submitting)
}

@Composable
internal fun AccountAction(
    label: String, pendingLabel: String, busy: Boolean, enabled: Boolean, onClick: () -> Unit,
) {
    Button(
        onClick = onClick, enabled = enabled && !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(if (busy) pendingLabel else label, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview(widthDp = 360, heightDp = 730, showBackground = true)
@Composable
private fun AuthPreview() {
    CrypterTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            AuthScreen(onSendOtp = { _, _ -> }, onLogin = { _, _, _ -> }, onRegister = {}, onBrowse = {})
        }
    }
}
