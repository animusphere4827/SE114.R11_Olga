package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ScreenColumn(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (onBack != null) ReturnButton("Quay lại", onBack)
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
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
            Text(name.ifBlank { "Người dùng CrypterFood" }, style = MaterialTheme.typography.titleLarge)
            if (phone.isNotBlank()) Text(phone)
            Text(if (role.equals("Owner", true)) "Chủ quán" else "Khách hàng")
        }
    }
}
