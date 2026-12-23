package com.example.ophelia_phamrsolone.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import com.example.ophelia_phamrsolone.R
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
    onLogin: (String, String, (String?) -> Unit) -> Unit,
    onRegister: (String) -> Unit,
    onBrowse: (() -> Unit)? = null,
    initialEmail: String = "",
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val ready = !busy && email.isNotBlank() && password.isNotEmpty()
    fun login() {
        if (!ready) return
        focus.clearFocus()
        busy = true
        error = null
        onLogin(email.trim(), password) { message ->
            busy = false
            error = message
        }
    }

    AuthPage("Đăng nhập", busy, onBrowse,
        "Nhập email và mật khẩu đã đăng ký. Nếu chưa có tài khoản, hãy chọn Đăng ký.") {
        Credentials(email, { email = it; error = null }, password, { password = it; error = null },
            busy, ::login)
        AuthSubmit("Đăng nhập", busy, ready, error, ::login)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onRegister(email.trim()) }, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                Text("Đăng ký")
            }
            if (onBrowse != null) TextButton(onClick = onBrowse, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                Text("Xem phòng")
            }
        }
    }
}

@Composable
internal fun AuthPage(
    title: String, busy: Boolean, onBack: (() -> Unit)?, help: String,
    registration: Boolean = false, content: @Composable ColumnScope.() -> Unit,
) {
    var showHelp by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    BackHandler(enabled = onBack != null) { if (!busy) onBack?.invoke() }
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.surface)) {
        val compact = maxHeight < 540.dp
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (onBack != null) IconButton(onClick = onBack, enabled = !busy) {
                        Icon(painterResource(R.drawable.ic_auth_back), "Quay lại",
                            tint = colors.primary, modifier = Modifier.size(28.dp))
                    }
                }
                Text(title, style = MaterialTheme.typography.titleLarge)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = { showHelp = true }) {
                        Text("Trợ giúp", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = if (compact) 6.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (!compact) {
                    KryptchiLogo(registration)
                    Spacer(Modifier.height(if (compact || registration) 8.dp else 20.dp))
                }
                content()
            }
        }
    }
    if (showHelp) {
        AlertDialog(onDismissRequest = { showHelp = false }, title = { Text("Trợ giúp") },
            text = { Text(help) },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Đã hiểu") } })
    }
}

@Composable
private fun KryptchiLogo(compact: Boolean) {
    val size = if (compact) 48.dp else 98.dp
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    Surface(color = if (dark) Color(0xFFFDF0DA) else Color.Transparent, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(if (compact) 4.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Bỏ khoảng đệm an toàn của biểu tượng launcher khi hiển thị trong ứng dụng.
            Image(painterResource(R.drawable.ic_launcher_foreground), null,
                Modifier.size(size).wrapContentSize(unbounded = true).size(size * 1.78f))
            Text("RoomCy", style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun AuthField(
    value: String, onChange: (String) -> Unit, hint: String, icon: Int,
    keyboard: KeyboardType, enabled: Boolean, onDone: (() -> Unit)? = null,
    transformation: VisualTransformation = VisualTransformation.None,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = value, onValueChange = onChange, enabled = enabled,
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(hint) },
        leadingIcon = { Icon(painterResource(icon), null) },
        trailingIcon = action,
        visualTransformation = transformation,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent, unfocusedIndicatorColor = colors.outlineVariant,
            focusedLeadingIconColor = colors.primary, unfocusedLeadingIconColor = colors.outline,
        ),
    )
}

@Composable
internal fun Credentials(
    email: String, onEmail: (String) -> Unit, password: String, onPassword: (String) -> Unit,
    busy: Boolean, onDone: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    AuthField(email, onEmail, "Email", R.drawable.ic_auth_email, KeyboardType.Email, !busy)
    AuthField(password, onPassword, "Mật khẩu", R.drawable.ic_auth_lock, KeyboardType.Password, !busy,
        onDone = onDone,
        transformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        action = {
            TextButton(onClick = { visible = !visible }, enabled = !busy) {
                Text(if (visible) "Ẩn" else "Hiện")
            }
        })
}

@Composable
internal fun AuthSubmit(label: String, busy: Boolean, ready: Boolean, error: String?, onClick: () -> Unit) {
    if (error != null) {
        Text(error, Modifier.fillMaxWidth().padding(top = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
    Spacer(Modifier.height(18.dp))
    Button(onClick = onClick, enabled = ready && !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(8.dp)) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(if (busy) "Đang xử lý…" else label, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview(widthDp = 360, heightDp = 730, showBackground = true)
@Composable
private fun AuthPreview() {
    CrypterTheme { AuthScreen({ _, _, _ -> }, {}, {}) }
}
