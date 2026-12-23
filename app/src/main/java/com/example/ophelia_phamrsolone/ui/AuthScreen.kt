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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun AuthScreen(
    onLogin: (email: String, password: String, onFinished: () -> Unit) -> Unit,
    onRegister: () -> Unit,
    onBrowse: (() -> Unit)? = null,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    AccountPage {
        AccountHeader("Đăng nhập", "Dùng email và mật khẩu để đăng nhập.")
        AccountForm {
            EmailPasswordFields(email, { email = it }, password, { password = it }, !submitting)
            AccountAction("Đăng nhập", "Đang đăng nhập…", submitting, email.isNotBlank() && password.isNotEmpty()) {
                submitting = true
                onLogin(email.trim(), password) { submitting = false }
            }
        }
        OutlinedButton(
            onClick = onRegister,
            enabled = !submitting,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Tạo tài khoản") }
        if (onBrowse != null) TextButton(onClick = onBrowse, modifier = Modifier.fillMaxWidth()) { Text("Xem phòng trước") }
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
            Text("RoomCy", style = MaterialTheme.typography.labelLarge)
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
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        label = { Text(label) }, shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
    )
}

@Composable
internal fun EmailPasswordFields(
    email: String, onEmail: (String) -> Unit, password: String, onPassword: (String) -> Unit,
    enabled: Boolean, passwordLabel: String = "Mật khẩu",
) {
    var visible by remember { mutableStateOf(false) }
    AccountField(email, { onEmail(it.trim()) }, "Email", KeyboardType.Email, enabled)
    AccountField(
        password, onPassword, passwordLabel, KeyboardType.Password, enabled,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }, enabled = enabled) { Text(if (visible) "Ẩn" else "Hiện") }
        },
    )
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
            AuthScreen(onLogin = { _, _, _ -> }, onRegister = {}, onBrowse = {})
        }
    }
}
