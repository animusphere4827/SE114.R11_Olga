package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SearchScreen(
    initial: String, foods: List<HomeFoodUi>, loading: Boolean, error: String?,
    page: Int, hasNext: Boolean, signedIn: Boolean, onSearch: (String) -> Unit, onPage: (Int) -> Unit,
    onFood: (String) -> Unit, onBack: () -> Unit,
) {
    var query by rememberSaveable(initial) { mutableStateOf(initial) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            ReturnButton("Về trang chủ", onBack)
            Text("Tìm món", style = MaterialTheme.typography.headlineMedium)
        }
        item { FoodSearchField(query, { query = it }, onSearch) }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        else if (error != null) item { CatalogMessage(error, "Thử lại") { onPage(page) } }
        else {
            if (foods.isEmpty()) item { CatalogMessage("Không tìm thấy món phù hợp") }
            items(foods, key = { it.id }) { food -> FoodCard(food, signedIn) { onFood(food.id) } }
            if (page > 0 || hasNext) item { PageControls(page, hasNext, onPage) }
        }
    }
}
