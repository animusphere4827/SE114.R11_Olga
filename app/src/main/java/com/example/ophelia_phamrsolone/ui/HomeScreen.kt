package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.example.ophelia_phamrsolone.R

data class HomeFoodUi(
    val id: String, val name: String, val restaurant: String, val price: String,
    val rating: Float, val distance: Double?, val sold: Int, val imageUrl: String?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    address: String, foods: List<HomeFoodUi>, tab: Int, page: Int,
    loading: Boolean, error: String?, hasNext: Boolean,
    onTab: (Int) -> Unit, onPage: (Int) -> Unit, onRetry: () -> Unit,
    onSearch: (String) -> Unit, onFood: (String) -> Unit,
    onCart: () -> Unit, onAddress: () -> Unit, onAccount: () -> Unit, signedIn: Boolean,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(color = colors.primary, shape = androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Kryptchi", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                        TextButton(
                            onClick = if (signedIn) onCart else onAccount,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = colors.onPrimary.copy(alpha = 0.14f),
                                contentColor = colors.onPrimary,
                            ),
                        ) { Text(if (signedIn) "Giỏ hàng" else "Đăng nhập") }
                    }
                    TextButton(
                        onClick = onAddress,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.onPrimary),
                        contentPadding = PaddingValues(end = 12.dp),
                    ) {
                        Text(address.ifBlank { "Chọn địa chỉ giao hàng" }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Surface(shape = MaterialTheme.shapes.medium, color = colors.surface) {
                        Box(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            FoodSearchField(query, { query = it }, onSearch)
                        }
                    }
                }
            }
        }
        item {
            Surface(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.large,
                color = colors.primaryContainer,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hôm nay ăn món Hàn gì?", style = MaterialTheme.typography.titleLarge, color = colors.onPrimaryContainer)
                        OutlinedButton(
                            onClick = { onSearch("") },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("Xem thực đơn")
                        }
                    }
                    Image(
                        painterResource(R.drawable.food_bibimbap), contentDescription = null,
                        modifier = Modifier.width(112.dp).height(104.dp)
                            .padding(end = 8.dp).clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text("Khám phá món ngon", style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Gần bạn", "Bán chạy", "Đánh giá cao").forEachIndexed { index, label ->
                        FilterChip(selected = index == tab, onClick = { onTab(index) }, label = { Text(label) })
                    }
                }
            }
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
        if (!loading && error != null) item { Box(Modifier.padding(horizontal = 16.dp)) { CatalogMessage(error, "Thử lại", onRetry) } }
        if (!loading && error == null && foods.isEmpty()) item { Box(Modifier.padding(horizontal = 16.dp)) { CatalogMessage("Chưa có món phù hợp") } }
        items(foods, key = { it.id }) { food ->
            Box(Modifier.padding(horizontal = 16.dp)) { FoodCard(food) { onFood(food.id) } }
        }
        if (!loading && (page > 0 || hasNext)) item { PageControls(page, hasNext, onPage) }
    }
}

@Composable
internal fun FoodSearchField(query: String, onChange: (String) -> Unit, onSearch: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            query, onChange, Modifier.weight(1f), label = { Text("Tìm món ăn") }, singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(query.trim()) }),
        )
        Button(onClick = { onSearch(query.trim()) }, modifier = Modifier.heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium) { Text("Tìm") }
    }
}

@Composable
internal fun CatalogMessage(message: String, action: String? = null, onAction: () -> Unit = {}) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, style = MaterialTheme.typography.bodyLarge)
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
internal fun FoodCard(food: HomeFoodUi, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = colors.surface),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!food.imageUrl.isNullOrBlank()) {
                FoodPhoto(0, food.imageUrl, food.name, Modifier.size(88.dp).clip(MaterialTheme.shapes.small))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(food.name, style = MaterialTheme.typography.titleMedium)
                if (food.restaurant.isNotBlank()) {
                    Text(food.restaurant, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                val metadata = listOfNotNull(
                    food.rating.takeIf { it > 0 }?.let { "★ $it" },
                    food.distance?.let { "$it km" },
                    food.sold.takeIf { it > 0 }?.let { "Đã bán $it" },
                )
                if (metadata.isNotEmpty()) Text(metadata.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                if (food.price.isNotBlank()) Text(food.price, color = colors.primary, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Điện thoại", widthDp = 375, heightDp = 800, showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(
    name = "Ngang · chữ lớn · nền tối", widthDp = 740, heightDp = 375,
    fontScale = 1.4f, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES, showBackground = true,
)
@Composable
private fun HomePreview() {
    CrypterTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(
                address = "", foods = emptyList(), tab = 1, page = 0,
                loading = false, error = null, hasNext = false,
                onTab = {}, onPage = {}, onRetry = {}, onSearch = {}, onFood = {},
                onCart = {}, onAddress = {}, onAccount = {}, signedIn = false,
            )
        }
    }
}

@Composable
internal fun PageControls(page: Int, hasNext: Boolean, onPage: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = page > 0, onClick = { onPage(page - 1) }) { Text("Trang trước") }
        Text("${page + 1}", style = MaterialTheme.typography.labelLarge)
        TextButton(enabled = hasNext, onClick = { onPage(page + 1) }) { Text("Trang sau") }
    }
}
