package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class ConfirmLineUi(val name: String, val detail: String, val amount: String)

@Composable
fun ConfirmOrderScreen(
    address: String, lines: List<ConfirmLineUi>, total: String,
    onBack: () -> Unit, onAddress: () -> Unit, submitting: Boolean,
    onPlaceOrder: (String, Boolean) -> Unit,
) {
    var note by rememberSaveable { mutableStateOf("") }
    var cash by rememberSaveable { mutableStateOf(true) }
    ScreenColumn("Xác nhận đơn", onBack) {
        OutlinedCard(onClick = onAddress, modifier = Modifier.fillMaxWidth(), enabled = !submitting) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Địa chỉ giao hàng", style = MaterialTheme.typography.labelLarge)
                Text(address.ifBlank { "Chọn địa chỉ" }, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text("Món đã chọn", style = MaterialTheme.typography.titleLarge)
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                lines.forEachIndexed { index, line ->
                    if (index > 0) HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) { Text(line.name); Text(line.detail, style = MaterialTheme.typography.bodySmall) }
                        Text(line.amount, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), enabled = !submitting, label = { Text("Ghi chú cho quán") })
        Text("Thanh toán", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(cash, onClick = { cash = true }, enabled = !submitting, label = { Text("Tiền mặt") })
            FilterChip(!cash, onClick = { cash = false }, enabled = !submitting, label = { Text("ZaloPay") })
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tổng thanh toán", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(total, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
        Button(enabled = !submitting && address.isNotBlank(), onClick = { onPlaceOrder(note, cash) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (submitting) "Đang đặt đơn…" else "Đặt đơn")
        }
    }
}
