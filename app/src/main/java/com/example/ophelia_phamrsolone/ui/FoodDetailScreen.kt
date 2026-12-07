package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun FoodDetailScreen(
    name: String, restaurant: String, description: String, price: String,
    imageUrl: String?, available: Boolean, busy: Boolean,
    onBack: () -> Unit, onAdd: (Int) -> Unit,
) {
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    ScreenColumn("Chi tiết món", onBack) {
        FoodPhoto(0, imageUrl, name, Modifier.fillMaxWidth().height(216.dp).clip(MaterialTheme.shapes.large))
        Text(name, style = MaterialTheme.typography.headlineMedium)
        Text(restaurant, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(price, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
        if (description.isNotBlank()) Text(description, style = MaterialTheme.typography.bodyLarge)
        HorizontalDivider()
        if (!available) CatalogMessage("Món đang tạm hết")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Số lượng", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            OutlinedButton(enabled = quantity > 1 && !busy, onClick = { quantity-- }) { Text("−") }
            Text("$quantity")
            OutlinedButton(enabled = quantity < 99 && !busy, onClick = { quantity++ }) { Text("+") }
        }
        Button(enabled = available && !busy, onClick = { onAdd(quantity) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (busy) "Đang thêm…" else "Thêm vào giỏ")
        }
    }
}
