package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class OrderCardUi(val id: Long, val restaurant: String, val status: String, val total: String, val time: String)

@Composable
fun OrdersScreen(owner: Boolean, orders: List<OrderCardUi>, loading: Boolean, activeStatus: String?, onFilter: (String?) -> Unit, onRefresh: () -> Unit, onOpen: (Long) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (owner) "Quản lý đơn hàng" else "Đơn hàng", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = onRefresh) { Text("Làm mới") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val filters = buildList<Pair<String, String?>> {
                if (!owner) add("Tất cả" to null)
                add("Chờ duyệt" to "pending")
                add("Đã duyệt" to "approved")
                add("Đang giao" to "delivering")
                add("Đã giao" to "delivered")
                add("Hoàn thành" to "completed")
            }
            filters.forEach { (label, status) ->
                FilterChip(selected = activeStatus == status, onClick = { onFilter(status) }, label = { Text(label) })
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!loading && orders.isEmpty()) Text("Chưa có đơn hàng", modifier = Modifier.padding(24.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(orders, key = { it.id }) { order ->
                OutlinedCard(onClick = { onOpen(order.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(order.restaurant, style = MaterialTheme.typography.titleMedium)
                        Text(order.status, color = MaterialTheme.colorScheme.primary)
                        Text(order.total, style = MaterialTheme.typography.titleMedium)
                        Text(order.time)
                        Text("Đơn #${order.id}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}