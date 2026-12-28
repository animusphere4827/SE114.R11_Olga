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
import androidx.compose.ui.graphics.Brush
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
                Text("Chưa có tài khoản? Đăng ký")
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
    // Bố cục giống trang chủ: dải màu xanh có logo ở trên, form nằm trong thẻ trắng nổi lên.
    Column(Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth()
                .background(HeaderBrush)
                .padding(bottom = 56.dp),
        ) {
            // Hàng trên cùng: quay lại (nếu có) + trợ giúp, chữ trắng trên nền xanh
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) IconButton(onClick = onBack, enabled = !busy) {
                    Icon(painterResource(R.drawable.ic_ui_back), "Quay lại", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showHelp = true }) { Text("Trợ giúp", color = Color.White) }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RoomCyBrand(onDark = true)
                Text(
                    if (registration) "Tạo tài khoản để đặt lịch xem phòng hoặc đăng phòng cho thuê"
                    else "Chào mừng bạn quay lại. Đăng nhập để xem lịch hẹn và phòng đã lưu",
                    style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
        // Thẻ trắng chứa tiêu đề và form
        Card(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp).offset(y = (-36).dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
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
