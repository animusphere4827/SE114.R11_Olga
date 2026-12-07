package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class CartItemUi(
    val id: Long, val title: String, val restaurantId: Long,
    val restaurant: String, val price: String, val quantity: Int,
)

@Composable
fun CartScreen(
    items: List<CartItemUi>, loading: Boolean, busy: Boolean, error: String?,
    onRefresh: () -> Unit, onQuantity: (Long, Int) -> Unit, onRemove: (Long) -> Unit,
    onCheckout: (Long) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Giỏ hàng", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                TextButton(enabled = !loading && !busy, onClick = onRefresh) { Text("Làm mới") }
            }
        }
        if (loading || busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (error != null) item { CatalogMessage(error, "Thử lại", onRefresh) }
        if (!loading && error == null && items.isEmpty()) item { CatalogMessage("Giỏ hàng đang trống") }
        items.groupBy { it.restaurantId }.forEach { (restaurantId, lines) ->
            item(key = "restaurant-$restaurantId") { Text(lines.first().restaurant, style = MaterialTheme.typography.titleLarge) }
            items(lines, key = { it.id }) { line ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(line.title, style = MaterialTheme.typography.titleMedium)
                        Text(line.price, color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(enabled = !busy && !loading && line.quantity > 1, onClick = { onQuantity(line.id, line.quantity - 1) }) { Text("−") }
                            Text("${line.quantity}")
                            TextButton(enabled = !busy && !loading && line.quantity < 99, onClick = { onQuantity(line.id, line.quantity + 1) }) { Text("+") }
                            TextButton(enabled = !busy && !loading, onClick = { onRemove(line.id) }) { Text("Xóa") }
                        }
                    }
                }
            }
            item(key = "checkout-$restaurantId") {
                Button(enabled = !busy && !loading && error == null, onClick = { onCheckout(restaurantId) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Đặt món của quán này")
                }
            }
        }
    }
}
