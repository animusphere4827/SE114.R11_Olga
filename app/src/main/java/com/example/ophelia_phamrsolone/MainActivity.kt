package com.example.ophelia_phamrsolone

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ophelia_phamrsolone.ui.theme.Ophelia_PhamrsoloneTheme
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodBackground
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodBlue
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodBlueBright
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodBlueLight
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodBorder
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodGold
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodGreen
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodGreenLight
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodNavy
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodRed
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodSky
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodSkySoft
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodTextMuted
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodTextPrimary
import com.example.ophelia_phamrsolone.ui.theme.WhatTheFoodTextSecondary
import java.util.Locale
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Ophelia_PhamrsoloneTheme {
                WhatTheFoodApp()
            }
        }
    }
}

// ---------------------------------------------------------
// ĐIỀU HƯỚNG MÀN HÌNH (NAVIGATION STATE)
// ---------------------------------------------------------

private sealed class ScreenState {
    object MainTabs : ScreenState()
    data class FoodDetail(val food: RestaurantFoodItem) : ScreenState()
    object ConfirmOrder : ScreenState()
    object OrderDetail : ScreenState()
}

// ---------------------------------------------------------
// DATA MODELS
// ---------------------------------------------------------

private data class FoodCategory(
    val id: String,
    val iconEmoji: String,
    val title: String,
    val badge: String? = null,
    val bgColor: Color = WhatTheFoodSky,
)

private data class FlashSaleFoodItem(
    val emoji: String,
    val name: String,
    val restaurant: String,
    val flashPrice: String,
    val originalPrice: String,
    val soldPercent: Float,
    val soldCountText: String,
    val discountPercent: String,
)

private data class RestaurantFoodItem(
    val id: String,
    val emoji: String,
    val restaurantName: String,
    val foodName: String,
    val rating: String,
    val ratingCount: String,
    val distance: String,
    val deliveryTime: String,
    val price: String,
    val originalPrice: String? = null,
    val discount: String? = null,
    val isFavorite: Boolean = true,
    val promoTags: List<String> = emptyList(),
    val categoryId: String = "all",
    val description: String = "Món ngon đậm vị, chế biến nóng hổi ngay khi đặt, đảm bảo an toàn vệ sinh thực phẩm.",
)

// ---------------------------------------------------------
// MOCK DATA (Icon Emoji đẹp mắt theo ý người dùng)
// ---------------------------------------------------------

private val categoriesData = listOf(
    FoodCategory("rice", "🍚", "Cơm", bgColor = Color(0xFFE8F1FC)),
    FoodCategory("milktea", "🧋", "Đồ uống", badge = "HOT", bgColor = Color(0xFFF2EBFB)),
    FoodCategory("fastfood", "🍔", "Ăn nhanh", bgColor = Color(0xFFFFF2E6)),
    FoodCategory("noodle", "🍜", "Bún - Phở", bgColor = Color(0xFFEBF8FF)),
    FoodCategory("viet", "🍱", "Món Việt", bgColor = Color(0xFFE7F7EE)),
    FoodCategory("freeship", "🛵", "Freeship", badge = "XTRA", bgColor = Color(0xFFE6F5EC)),
    FoodCategory("pizza", "🍕", "Pizza", bgColor = Color(0xFFFFF1EB)),
    FoodCategory("snack", "🥗", "Ăn vặt", bgColor = Color(0xFFEAF4FF)),
)

private val flashSaleFoods = listOf(
    FlashSaleFoodItem("🧋", "Trà sữa trân châu đường đen", "MayCha Trà Sữa", "₫ 19.000", "₫ 38.000", 0.85f, "ĐÃ BÁN 142", "-50%"),
    FlashSaleFoodItem("🍗", "Gà giòn cay + Khoai lắc", "Lotteria - Lê Văn Thọ", "₫ 35.000", "₫ 65.000", 0.72f, "ĐÃ BÁN 89", "-46%"),
    FlashSaleFoodItem("🍛", "Cơm gà xối mỡ đùi góc tư", "Cơm Gà Bà Năm", "₫ 32.000", "₫ 55.000", 0.94f, "SẮP CHÁY HÀNG", "-42%"),
    FlashSaleFoodItem("🍕", "Pizza hải sản cỡ vừa", "Pizza Corner", "₫ 49.000", "₫ 89.000", 0.60f, "ĐÃ BÁN 58", "-45%"),
    FlashSaleFoodItem("🥟", "Há cảo tôm thịt chiên giòn", "Há Cảo Cô Giang", "₫ 22.000", "₫ 40.000", 0.79f, "ĐÃ BÁN 95", "-45%"),
)

private val recommendedFoods = listOf(
    RestaurantFoodItem(
        id = "1", emoji = "🍛", restaurantName = "Cơm Tấm Phúc Lộc Thọ - Quang Trung",
        foodName = "Cơm sườn bì chả đặc biệt + canh rong biển",
        rating = "4.9", ratingCount = "(1.8k+)", distance = "1.2 km", deliveryTime = "15 phút",
        price = "₫ 48.000", originalPrice = "₫ 65.000", discount = "-26%",
        isFavorite = true, promoTags = listOf("Freeship 0Đ", "Giảm 25K", "Quán Yêu Thích"),
        categoryId = "rice",
        description = "Sườn cốt lết ướp sốt mật ong nướng than hoa thơm lừng, bì heo dai giòn, chả trứng hấp nóng hổi, ăn kèm đồ chua, dưa leo và nước mắm pha kẹo đậm đà.",
    ),
    RestaurantFoodItem(
        id = "2", emoji = "🧋", restaurantName = "Phúc Long Coffee & Tea - Gò Vấp",
        foodName = "Trà sữa Phúc Long size L (Đậm vị trà)",
        rating = "4.8", ratingCount = "(3.2k+)", distance = "0.9 km", deliveryTime = "12 phút",
        price = "₫ 45.000", originalPrice = "₫ 55.000", discount = "-18%",
        isFavorite = true, promoTags = listOf("Freeship Xtra", "Mã 20K"),
        categoryId = "milktea",
        description = "Trà đen nguyên bản Phúc Long thượng hạng hòa quyện sữa béo ngậy, vị trà đậm đà khó quên, dùng kèm trân châu đen dai giòn.",
    ),
    RestaurantFoodItem(
        id = "3", emoji = "🍜", restaurantName = "Bún Bò Huế O Phượng - Nguyễn Oanh",
        foodName = "Tô đặc biệt nạm gân bò viên + chả cua",
        rating = "4.9", ratingCount = "(950+)", distance = "1.8 km", deliveryTime = "20 phút",
        price = "₫ 52.000", originalPrice = "₫ 65.000", discount = "-20%",
        isFavorite = true, promoTags = listOf("Giảm 15K", "Freeship 0Đ"),
        categoryId = "noodle",
        description = "Nước dùng hầm xương ống 12 tiếng thơm nồng mùi sả và mắm ruốc Huế, thịt nạm mềm, gân giòn sần sật, chả cua Huế chuẩn vị.",
    ),
    RestaurantFoodItem(
        id = "4", emoji = "🍔", restaurantName = "Burger Station - Phan Văn Trị",
        foodName = "Combo Burger bò phô mai đôi + Khoai lắc",
        rating = "4.7", ratingCount = "(2.4k+)", distance = "2.1 km", deliveryTime = "22 phút",
        price = "₫ 59.000", originalPrice = "₫ 85.000", discount = "-30%",
        isFavorite = false, promoTags = listOf("Freeship Xtra", "Deal 0Đ"),
        categoryId = "fastfood",
        description = "Hai tầng thịt bò Úc áp chảo thơm lừng cùng 2 lát phô mai Cheddar tan chảy, xà lách tươi và sốt BBQ đặc trưng.",
    ),
    RestaurantFoodItem(
        id = "5", emoji = "🍱", restaurantName = "Sushi Mộc - Ẩm Thực Nhật Bản",
        foodName = "Combo Nigiri cá hồi nướng bơ tỏi 8 miếng",
        rating = "4.8", ratingCount = "(640+)", distance = "3.0 km", deliveryTime = "25 phút",
        price = "₫ 89.000", originalPrice = "₫ 120.000", discount = "-25%",
        isFavorite = true, promoTags = listOf("Freeship 0Đ", "Mã Giảm 30K"),
        categoryId = "viet",
        description = "Cá hồi tươi nhập khẩu Nauy khò lửa xém cạnh với sốt bơ tỏi thơm nức mũi, rắc trứng tôm béo ngậy.",
    ),
    RestaurantFoodItem(
        id = "6", emoji = "🥤", restaurantName = "Rau Má Mix - Thống Nhất Gò Vấp",
        foodName = "Rau má đậu xanh sữa dừa sương sáo",
        rating = "4.9", ratingCount = "(1.5k+)", distance = "0.7 km", deliveryTime = "10 phút",
        price = "₫ 24.000", originalPrice = "₫ 32.000", discount = "-25%",
        isFavorite = true, promoTags = listOf("Freeship Xtra", "Deal 1Đ"),
        categoryId = "milktea",
        description = "Rau má tươi nguyên chất xay mát lạnh kết hợp đậu xanh bùi bùi, nước cốt dừa béo thơm và thạch sương sáo thanh nhiệt.",
    ),
)

// ---------------------------------------------------------
// MAIN APP COMPOSABLE (Hỗ trợ chuyển trang & nhấp vào xem chi tiết)
// ---------------------------------------------------------

@Composable
fun WhatTheFoodApp() {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf<ScreenState>(ScreenState.MainTabs) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var cartCount by remember { mutableIntStateOf(2) }

    val showToast = { msg: String ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    // Xử lý nút back của Android
    BackHandler(enabled = currentScreen != ScreenState.MainTabs) {
        currentScreen = ScreenState.MainTabs
    }

    when (val state = currentScreen) {
        is ScreenState.FoodDetail -> {
            DetailFoodScreen(
                food = state.food,
                onBack = { currentScreen = ScreenState.MainTabs },
                onAddToCart = { count ->
                    cartCount += count
                    showToast("Đã thêm ${count}x '${state.food.foodName}' vào giỏ!")
                    currentScreen = ScreenState.MainTabs
                },
            )
        }
        is ScreenState.ConfirmOrder -> {
            ConfirmOrderScreen(
                onBack = { currentScreen = ScreenState.MainTabs },
                onOrderSuccess = {
                    cartCount = 0
                    showToast("Đặt đơn thành công! Đang chuyển sang theo dõi đơn...")
                    currentScreen = ScreenState.OrderDetail
                },
            )
        }
        is ScreenState.OrderDetail -> {
            DetailOrderScreen(
                onBack = {
                    selectedTab = 1
                    currentScreen = ScreenState.MainTabs
                },
                showToast = showToast,
            )
        }
        is ScreenState.MainTabs -> {
            Scaffold(
                containerColor = WhatTheFoodBackground,
                bottomBar = {
                    WhatTheFoodBottomBar(
                        selectedTab = selectedTab,
                        cartCount = cartCount,
                        onTabSelected = { selectedTab = it },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (selectedTab) {
                        0 -> WhatTheFoodHomeScreen(
                            cartCount = cartCount,
                            onFoodClick = { food -> currentScreen = ScreenState.FoodDetail(food) },
                            onAddToCart = { item ->
                                cartCount += 1
                                showToast("Đã thêm '$item' vào giỏ hàng! 🛒")
                            },
                            onOpenCart = { selectedTab = 2 },
                            showToast = showToast,
                        )
                        1 -> WhatTheFoodOrdersScreen(
                            onViewDetail = { currentScreen = ScreenState.OrderDetail },
                            showToast = showToast,
                        )
                        2 -> WhatTheFoodCartScreen(
                            cartCount = cartCount,
                            onCheckout = { currentScreen = ScreenState.ConfirmOrder },
                            onClearCart = { cartCount = 0 },
                            showToast = showToast,
                        )
                        3 -> WhatTheFoodNotificationsScreen(showToast = showToast)
                        4 -> WhatTheFoodProfileScreen(showToast = showToast)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// TAB 0: HOME SCREEN (Ảnh Emoji đẹp mắt theo ý người dùng)
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodHomeScreen(
    cartCount: Int,
    onFoodClick: (RestaurantFoodItem) -> Unit,
    onAddToCart: (String) -> Unit,
    onOpenCart: () -> Unit,
    showToast: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf("Gần bạn") }

    val filterChips = listOf("Gần bạn", "Bán chạy", "Đánh giá tốt", "Freeship 0Đ", "Ưu đãi sốc")

    val filteredList = remember(searchQuery, selectedCategoryId, activeFilter) {
        recommendedFoods.filter { food ->
            val matchSearch = searchQuery.isBlank() ||
                food.restaurantName.contains(searchQuery, ignoreCase = true) ||
                food.foodName.contains(searchQuery, ignoreCase = true)
            val matchCat = selectedCategoryId == null ||
                selectedCategoryId == "all" ||
                food.categoryId == selectedCategoryId
            val matchFilter = when (activeFilter) {
                "Freeship 0Đ" -> food.promoTags.any { it.contains("Freeship", ignoreCase = true) }
                "Đánh giá tốt" -> (food.rating.toDoubleOrNull() ?: 0.0) >= 4.8
                "Bán chạy" -> food.ratingCount.contains("k")
                else -> true
            }
            matchSearch && matchCat && matchFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        WhatTheFoodHeader(
            searchQuery = searchQuery,
            cartCount = cartCount,
            onSearchQueryChange = { searchQuery = it },
            onQuickKeywordClick = { kw -> searchQuery = kw },
            onLocationClick = { showToast("Địa chỉ giao: 12 Nguyễn Văn Bảo, P.4, Gò Vấp") },
            onCartClick = onOpenCart,
            onNotificationClick = { showToast("Bạn có 3 thông báo mới từ WhatTheFood!") },
        )

        WhatTheFoodDeliveryBar {
            showToast("Đổi địa chỉ giao hàng bản đồ HERE Maps")
        }

        Spacer(Modifier.height(8.dp))

        WhatTheFoodHeroBanner {
            showToast("Đã lưu Voucher WhatTheFood 70K Freeship 0Đ")
        }

        Spacer(Modifier.height(10.dp))

        // Lưới danh mục ẩm thực emoji tròn mềm mại
        WhatTheFoodCategoryGrid(
            selectedCategoryId = selectedCategoryId,
            onCategoryClick = { cat ->
                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                showToast("Đã lọc danh mục: " + cat.title)
            },
        )

        Spacer(Modifier.height(14.dp))

        WhatTheFoodVoucherStrip { voucherName ->
            showToast("Đã lưu mã: $voucherName")
        }

        Spacer(Modifier.height(14.dp))

        WhatTheFoodFlashSaleSection(
            onItemClick = { item ->
                val matching = recommendedFoods.firstOrNull { it.foodName.contains(item.name) }
                    ?: recommendedFoods.first()
                onFoodClick(matching)
            },
            onViewAllClick = { showToast("Xem tất cả Flash Sale WhatTheFood") },
        )

        Spacer(Modifier.height(12.dp))

        WhatTheFoodFeedHeader(
            activeFilter = activeFilter,
            filterChips = filterChips,
            onFilterChange = { activeFilter = it },
        )

        Spacer(Modifier.height(8.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔍", fontSize = 42.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Không tìm thấy món ăn hoặc quán ăn phù hợp",
                        color = WhatTheFoodTextSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                filteredList.forEach { foodItem ->
                    WhatTheFoodRestaurantCard(
                        item = foodItem,
                        onCardClick = { onFoodClick(foodItem) },
                        onQuickAddClick = { onAddToCart(foodItem.foodName) },
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------
// COMPONENT 3: MÀN HÌNH CHI TIẾT MÓN ĂN & LỰA CHỌN TOPPING
// ---------------------------------------------------------

@Composable
private fun DetailFoodScreen(
    food: RestaurantFoodItem,
    onBack: () -> Unit,
    onAddToCart: (Int) -> Unit,
) {
    var quantity by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }
    var isEggChecked by remember { mutableStateOf(false) }
    var isSizeUpChecked by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Bộ chọn số lượng (+ / -)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = WhatTheFoodSky,
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { if (quantity > 1) quantity -= 1 },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = WhatTheFoodBlue)
                            }
                        }

                        Text(
                            text = quantity.toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = WhatTheFoodTextPrimary,
                        )

                        Surface(
                            shape = CircleShape,
                            color = WhatTheFoodBlue,
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { quantity += 1 },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    // Nút thêm vào giỏ hàng
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onAddToCart(quantity) },
                        color = WhatTheFoodBlue,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "Thêm vào giỏ hàng",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header Top Bar với nút Back
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = WhatTheFoodSky,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onBack),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WhatTheFoodBlue)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "Chi tiết món ăn",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = WhatTheFoodTextPrimary,
                )
            }

            // Ảnh Hero lớn của món
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(WhatTheFoodSkySoft, WhatTheFoodSky),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(food.emoji, fontSize = 90.sp)

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("★", color = WhatTheFoodGold, fontSize = 12.sp)
                        Spacer(Modifier.width(4.dp))
                        Text(food.rating, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(" " + food.ratingCount, color = WhatTheFoodTextMuted, fontSize = 10.sp)
                    }
                }
            }

            // Thông tin món ăn
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = food.foodName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = WhatTheFoodTextPrimary,
                )

                Text(
                    text = "Quán: " + food.restaurantName,
                    color = WhatTheFoodBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = food.price,
                        color = WhatTheFoodBlue,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                    )
                    food.originalPrice?.let { orig ->
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = orig,
                            color = WhatTheFoodTextMuted,
                            fontSize = 13.sp,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                    food.discount?.let { disc ->
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = WhatTheFoodRed,
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                disc,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = WhatTheFoodBorder, modifier = Modifier.padding(vertical = 4.dp))

                Text("Mô tả món ăn", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    text = food.description,
                    color = WhatTheFoodTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }

            Spacer(Modifier.height(8.dp))

            // Topping & Tùy chọn món
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Chọn thêm (Topping)", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isEggChecked = !isEggChecked },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isEggChecked,
                        onCheckedChange = { isEggChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = WhatTheFoodBlue),
                    )
                    Text("Thêm trứng ốp la lòng đào", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("+₫ 7.000", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = WhatTheFoodBlue)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isSizeUpChecked = !isSizeUpChecked },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isSizeUpChecked,
                        onCheckedChange = { isSizeUpChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = WhatTheFoodBlue),
                    )
                    Text("Phần ăn kích thước lớn (Size L)", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("+₫ 10.000", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = WhatTheFoodBlue)
                }

                Spacer(Modifier.height(4.dp))

                Text("Ghi chú cho quán", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Ví dụ: ít đá, không cay, nhiều tương...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WhatTheFoodBlue,
                        unfocusedBorderColor = WhatTheFoodBorder,
                    ),
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

// ---------------------------------------------------------
// COMPONENT 4: MÀN HÌNH GIỎ HÀNG & XÁC NHẬN ĐƠN HÀNG ZALOPAY
// ---------------------------------------------------------

@Composable
private fun ConfirmOrderScreen(
    onBack: () -> Unit,
    onOrderSuccess: () -> Unit,
) {
    var paymentMethod by remember { mutableStateOf("zalopay") }
    var userNote by remember { mutableStateOf("Giao tận cửa phòng, gọi trước 5 phút") }

    Scaffold(
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tổng thanh toán:", color = WhatTheFoodTextSecondary, fontSize = 11.sp)
                        Text("₫ 25.000", color = WhatTheFoodBlue, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Đã tiết kiệm ₫ 35.000", color = WhatTheFoodGreen, fontSize = 10.sp)
                    }

                    Surface(
                        modifier = Modifier.clickable(onClick = onOrderSuccess),
                        color = WhatTheFoodBlue,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "Xác nhận đặt đơn",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = WhatTheFoodSky,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onBack),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WhatTheFoodBlue)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "Xác nhận đặt hàng",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = WhatTheFoodTextPrimary,
                )
            }

            // Địa chỉ nhận hàng
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📍", fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Địa chỉ giao món (HERE Maps)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text("Thay đổi", color = WhatTheFoodBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Nguyễn Phước · 0987 654 321", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text("12 Nguyễn Văn Bảo, Phường 4, Quận Gò Vấp, TP. Hồ Chí Minh", color = WhatTheFoodTextSecondary, fontSize = 12.sp)
                }
            }

            // Tóm tắt món ăn
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Phúc Long Coffee & Tea - Gò Vấp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    HorizontalDivider(color = WhatTheFoodBorder)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🧋", fontSize = 28.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1x Trà sữa Phúc Long size L", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("Ít đá · 70% đường", color = WhatTheFoodTextSecondary, fontSize = 10.sp)
                        }
                        Text("₫ 45.000", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Ghi chú đơn hàng & tài xế
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ghi chú cho tài xế & quán", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedTextField(
                        value = userNote,
                        onValueChange = { userNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = WhatTheFoodBlue,
                            unfocusedBorderColor = WhatTheFoodBorder,
                        ),
                        placeholder = { Text("Ví dụ: Giao tận cửa phòng, ít ớt...", fontSize = 12.sp) },
                    )
                }
            }

            // Phương thức thanh toán (ZaloPay & Tiền mặt theo WORKFLOW)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Phương thức thanh toán", fontWeight = FontWeight.Bold, fontSize = 13.sp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { paymentMethod = "zalopay" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = paymentMethod == "zalopay",
                            onClick = { paymentMethod = "zalopay" },
                            colors = RadioButtonDefaults.colors(selectedColor = WhatTheFoodBlue),
                        )
                        Text("💳 Ví ZaloPay (Môi trường Sandbox)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { paymentMethod = "cash" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = paymentMethod == "cash",
                            onClick = { paymentMethod = "cash" },
                            colors = RadioButtonDefaults.colors(selectedColor = WhatTheFoodBlue),
                        )
                        Text("💵 Tiền mặt khi nhận hàng (COD)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Chi tiết hóa đơn
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Chi tiết thanh toán", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Tiền món ăn", color = WhatTheFoodTextSecondary, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("₫ 45.000", fontSize = 12.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Phí giao hàng (1.2 km)", color = WhatTheFoodTextSecondary, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("₫ 15.000", fontSize = 12.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Voucher giảm giá món", color = WhatTheFoodGreen, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("-₫ 20.000", color = WhatTheFoodGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Ưu đãi Freeship 0Đ", color = WhatTheFoodGreen, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("-₫ 15.000", color = WhatTheFoodGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = WhatTheFoodBorder, modifier = Modifier.padding(vertical = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tổng cộng", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.weight(1f))
                        Text("₫ 25.000", fontWeight = FontWeight.Black, fontSize = 16.sp, color = WhatTheFoodBlue)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------
// COMPONENT 5: MÀN HÌNH QUẢN LÝ ĐƠN HÀNG, TÀI XẾ, THÔNG BÁO & PROFILE
// ---------------------------------------------------------

@Composable
private fun DetailOrderScreen(
    onBack: () -> Unit,
    showToast: (String) -> Unit,
) {
    Scaffold(
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showToast("Đang kết nối tài xế...") },
                        color = Color.White,
                        shape = RoundedCornerShape(8.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.linearGradient(listOf(WhatTheFoodBlue, WhatTheFoodBlue)),
                        ),
                    ) {
                        Text(
                            "📞 Gọi tài xế",
                            color = WhatTheFoodBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                showToast("Xác nhận đã nhận hàng thành công! Đang chuyển sang đánh giá...")
                                onBack()
                            },
                        color = WhatTheFoodBlue,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            "Đã nhận hàng",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = WhatTheFoodSky,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onBack),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WhatTheFoodBlue)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Chi tiết đơn #WTF-8892",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WhatTheFoodTextPrimary,
                    )
                    Text("Trạng thái: Đang giao hàng", color = WhatTheFoodGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Timeline trạng thái giao hàng
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lộ trình đơn hàng", fontWeight = FontWeight.Bold, fontSize = 13.sp)

                    val steps = listOf(
                        "15:05" to "Đã đặt đơn hàng thành công",
                        "15:08" to "Quán ăn đã nhận và chế biến món",
                        "15:15" to "Tài xế đã lấy món và đang giao tới bạn",
                        "15:25" to "Dự kiến giao hàng tới nơi",
                    )

                    steps.forEachIndexed { idx, (time, text) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = if (idx <= 2) WhatTheFoodGreen else Color.LightGray,
                                modifier = Modifier.size(10.dp),
                            ) {}
                            Spacer(Modifier.width(8.dp))
                            Text(time, color = WhatTheFoodTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text,
                                fontSize = 12.sp,
                                color = if (idx == 2) WhatTheFoodGreen else WhatTheFoodTextPrimary,
                                fontWeight = if (idx == 2) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }

            // Thông tin tài xế
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(WhatTheFoodSky),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("🛵", fontSize = 24.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tài xế: Nguyễn Văn Tuấn", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Biển số: 59-X3 888.99 · ★ 4.9 (500+ chuyến)", color = WhatTheFoodTextSecondary, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Món ăn trong đơn
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cơm Tấm Phúc Lộc Thọ - Quang Trung", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    HorizontalDivider(color = WhatTheFoodBorder)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🍛", fontSize = 28.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1x Cơm sườn bì chả đặc biệt", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("₫ 48.000", color = WhatTheFoodBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(color = WhatTheFoodBorder)
                    Text("Phương thức: Ví ZaloPay (Đã thanh toán)", color = WhatTheFoodGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------
// HEADER COMPOSABLES
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodHeader(
    searchQuery: String,
    cartCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onQuickKeywordClick: (String) -> Unit,
    onLocationClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(WhatTheFoodBlue, WhatTheFoodBlueLight),
                    ),
                )
                .padding(top = 12.dp, bottom = 12.dp, start = 14.dp, end = 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            "WhatTheFood",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "Giao món ngon đến bạn",
                            color = WhatTheFoodSky,
                            fontSize = 11.sp,
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        "🔔",
                        fontSize = 20.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onNotificationClick)
                            .padding(4.dp),
                    )

                    Spacer(Modifier.width(8.dp))

                    BadgedBox(
                        badge = {
                            if (cartCount > 0) {
                                Badge(
                                    containerColor = Color.White,
                                    contentColor = WhatTheFoodBlue,
                                ) {
                                    Text(
                                        text = if (cartCount > 99) "99+" else cartCount.toString(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onCartClick)
                            .padding(4.dp),
                    ) {
                        Text("🛒", fontSize = 21.sp)
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onLocationClick),
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("📍", fontSize = 13.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Giao đến: 12 Nguyễn Văn Bảo, Gò Vấp",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(" ▾", color = Color.White, fontSize = 11.sp)
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    singleLine = true,
                    placeholder = {
                        Text(
                            "WhatTheFood khao deal 0Đ, trà sữa 1đ...",
                            fontSize = 13.sp,
                            color = WhatTheFoodTextMuted,
                        )
                    },
                    leadingIcon = {
                        Text("🔍", fontSize = 16.sp)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                "✕",
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSearchQueryChange("") }
                                    .padding(4.dp),
                                color = WhatTheFoodTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = WhatTheFoodBlue,
                                modifier = Modifier.padding(end = 4.dp),
                            ) {
                                Text(
                                    "Tìm",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = WhatTheFoodBlue,
                    ),
                    shape = RoundedCornerShape(10.dp),
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val quickKeywords = listOf("Trà sữa 0đ", "Cơm gà", "Bún bò Huế", "Pizza", "Freeship")
                    quickKeywords.forEach { kw ->
                        Text(
                            text = kw,
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.20f), RoundedCornerShape(12.dp))
                                .clickable { onQuickKeywordClick(kw) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatTheFoodDeliveryBar(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = WhatTheFoodSkySoft,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⚡", fontSize = 14.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                "Giao nhanh 15-20 phút · Miễn phí giao hàng tới 3km",
                color = WhatTheFoodBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Chi tiết >",
                color = WhatTheFoodBlueLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ---------------------------------------------------------
// COMPONENT 1: BANNER KHUYẾN MÃI SIÊU DEAL & DANH MỤC MÓN ĂN
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodHeroBanner(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(130.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF0756BC),
                            Color(0xFF1976D2),
                            Color(0xFF42A5F5),
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Text(
                "🍜",
                fontSize = 72.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 0.dp),
            )

            Column(
                modifier = Modifier.fillMaxWidth(0.72f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFFFFD54F),
                ) {
                    Text(
                        "WHATTHEFOOD SIÊU DEAL",
                        color = WhatTheFoodNavy,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                Text(
                    "ĐỒNG GIÁ 1Đ · DEAL 0Đ",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                )

                Text(
                    "Giảm 70.000đ + Freeship 0đ toàn sàn hôm nay",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                )

                Spacer(Modifier.height(2.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                ) {
                    Text(
                        "Lấy mã ngay  ›",
                        color = WhatTheFoodBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(Modifier.size(12.dp, 4.dp).background(Color.White, RoundedCornerShape(2.dp)))
                Box(Modifier.size(4.dp, 4.dp).background(Color.White.copy(alpha = 0.5f), CircleShape))
                Box(Modifier.size(4.dp, 4.dp).background(Color.White.copy(alpha = 0.5f), CircleShape))
            }
        }
    }
}

// ---------------------------------------------------------
// CATEGORIES GRID (Hình ảnh Emoji đẹp mắt mà người dùng ưng ý)
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodCategoryGrid(
    selectedCategoryId: String?,
    onCategoryClick: (FoodCategory) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val chunked = categoriesData.chunked(4)
            chunked.forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { cat ->
                        WhatTheFoodCategoryCell(
                            category = cat,
                            isSelected = selectedCategoryId == cat.id,
                            modifier = Modifier.weight(1f),
                            onClick = { onCategoryClick(cat) },
                        )
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatTheFoodCategoryCell(
    category: FoodCategory,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bgAnim by animateColorAsState(
        if (isSelected) WhatTheFoodBlue else category.bgColor,
        label = "catBg",
    )

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(bgAnim),
                contentAlignment = Alignment.Center,
            ) {
                Text(category.iconEmoji, fontSize = 23.sp)
            }

            category.badge?.let { badgeText ->
                Surface(
                    color = WhatTheFoodRed,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }

        Text(
            text = category.title,
            color = if (isSelected) WhatTheFoodBlue else WhatTheFoodTextPrimary,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------
// VOUCHER TICKETS STRIP
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodVoucherStrip(onClaim: (String) -> Unit) {
    val vouchers = listOf(
        Triple("FREESHIP 0Đ", "Giảm 30K đơn từ 0Đ", WhatTheFoodGreen),
        Triple("GIẢM 50%", "Tối đa 50K tiệc trưa", WhatTheFoodBlue),
        Triple("MÃ 70K", "Áp dụng quán Yêu Thích", Color(0xFF1976D2)),
        Triple("HOÀN 15%", "Tối đa 30K điểm thưởng", WhatTheFoodGold),
    )

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(vouchers) { (title, subtitle, color) ->
            Card(
                modifier = Modifier
                    .width(170.dp)
                    .clickable { onClaim(title) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp),
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("🎟️", fontSize = 16.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            color = color,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            subtitle,
                            color = WhatTheFoodTextSecondary,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = WhatTheFoodSky,
                    ) {
                        Text(
                            "Lưu",
                            color = WhatTheFoodBlue,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// COMPONENT 2: FLASH SALE ĐẾM NGƯỢC & DANH SÁCH QUÁN ĂN GỢI Ý
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodFlashSaleSection(
    onItemClick: (FlashSaleFoodItem) -> Unit,
    onViewAllClick: () -> Unit,
) {
    var secondsLeft by remember { mutableIntStateOf(3600 + 24 * 60 + 15) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1.seconds)
            secondsLeft -= 1
        }
    }

    val hours = String.format(Locale.getDefault(), "%02d", secondsLeft / 3600)
    val mins = String.format(Locale.getDefault(), "%02d", (secondsLeft % 3600) / 60)
    val secs = String.format(Locale.getDefault(), "%02d", secondsLeft % 60)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "⚡ FLASH SALE",
                    color = WhatTheFoodRed,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                )

                Spacer(Modifier.width(8.dp))

                TimerDigitBox(hours)
                Text(" : ", color = WhatTheFoodTextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                TimerDigitBox(mins)
                Text(" : ", color = WhatTheFoodTextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                TimerDigitBox(secs)

                Spacer(Modifier.weight(1f))

                Text(
                    "Xem tất cả ›",
                    color = WhatTheFoodTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onViewAllClick),
                )
            }

            Spacer(Modifier.height(12.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(flashSaleFoods) { item ->
                    WhatTheFoodFlashSaleItemCard(item = item, onClick = { onItemClick(item) })
                }
            }
        }
    }
}

@Composable
private fun TimerDigitBox(digits: String) {
    Surface(
        color = WhatTheFoodNavy,
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            text = digits,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun WhatTheFoodFlashSaleItemCard(
    item: FlashSaleFoodItem,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(135.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.verticalGradient(listOf(WhatTheFoodBorder, Color.White))),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .background(WhatTheFoodSkySoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(item.emoji, fontSize = 48.sp)

                Surface(
                    modifier = Modifier.align(Alignment.TopEnd),
                    color = Color(0xFFFFD54F),
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Text(
                            item.discountPercent,
                            color = WhatTheFoodRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "GIẢM",
                            color = Color.White,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(WhatTheFoodRed, RoundedCornerShape(2.dp))
                                .padding(horizontal = 2.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    item.name,
                    color = WhatTheFoodTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    item.flashPrice,
                    color = WhatTheFoodBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    item.originalPrice,
                    color = WhatTheFoodTextMuted,
                    fontSize = 9.sp,
                    textDecoration = TextDecoration.LineThrough,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFE2EAF2)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.soldPercent)
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(WhatTheFoodBlue, WhatTheFoodBlueBright),
                                ),
                            ),
                    )
                    Text(
                        text = "🔥 " + item.soldCountText,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------
// GỢI Ý HÔM NAY
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodFeedHeader(
    activeFilter: String,
    filterChips: List<String>,
    onFilterChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "GỢI Ý HÔM NAY",
                color = WhatTheFoodTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.width(6.dp))
            Surface(
                color = WhatTheFoodSky,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    "QUÁN NGON ĐỈNH",
                    color = WhatTheFoodBlue,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filterChips) { chip ->
                val isSelected = chip == activeFilter
                Surface(
                    modifier = Modifier.clickable { onFilterChange(chip) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) WhatTheFoodSky else Color.White,
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.linearGradient(
                            if (isSelected) listOf(WhatTheFoodBlue, WhatTheFoodBlue) else listOf(WhatTheFoodBorder, WhatTheFoodBorder),
                        ),
                    ),
                ) {
                    Text(
                        text = chip,
                        color = if (isSelected) WhatTheFoodBlue else WhatTheFoodTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WhatTheFoodRestaurantCard(
    item: RestaurantFoodItem,
    onCardClick: () -> Unit,
    onQuickAddClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(95.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(WhatTheFoodSkySoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(item.emoji, fontSize = 48.sp)

                if (item.isFavorite) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart),
                        color = WhatTheFoodBlue,
                        shape = RoundedCornerShape(bottomEnd = 6.dp),
                    ) {
                        Text(
                            "Yêu thích",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }

                item.discount?.let { disc ->
                    Surface(
                        modifier = Modifier.align(Alignment.BottomStart),
                        color = Color(0xFFFFD54F),
                        shape = RoundedCornerShape(topEnd = 6.dp),
                    ) {
                        Text(
                            disc,
                            color = WhatTheFoodRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.restaurantName,
                    color = WhatTheFoodTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = item.foodName,
                    color = WhatTheFoodTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("★", color = WhatTheFoodGold, fontSize = 11.sp)
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = item.rating + " " + item.ratingCount,
                        color = WhatTheFoodTextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("  •  ", color = WhatTheFoodTextMuted, fontSize = 9.sp)
                    Text(
                        text = item.distance + " (" + item.deliveryTime + ")",
                        color = WhatTheFoodTextSecondary,
                        fontSize = 10.sp,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    item.promoTags.take(2).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (tag.contains("Freeship")) WhatTheFoodGreenLight else WhatTheFoodSky,
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = Brush.linearGradient(
                                    listOf(
                                        if (tag.contains("Freeship")) WhatTheFoodGreen else WhatTheFoodBlue,
                                        if (tag.contains("Freeship")) WhatTheFoodGreen else WhatTheFoodBlue,
                                    ),
                                ),
                            ),
                        ) {
                            Text(
                                text = tag,
                                color = if (tag.contains("Freeship")) WhatTheFoodGreen else WhatTheFoodBlue,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.price,
                        color = WhatTheFoodBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    item.originalPrice?.let { orig ->
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = orig,
                            color = WhatTheFoodTextMuted,
                            fontSize = 10.sp,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(WhatTheFoodBlue)
                            .clickable(onClick = onQuickAddClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "+",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// TAB 1: ORDERS SCREEN
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodOrdersScreen(
    onViewDetail: () -> Unit,
    showToast: (String) -> Unit,
) {
    var selectedOrderTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Đang giao (1)", "Chờ duyệt", "Lịch sử")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Surface(color = WhatTheFoodBlue, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Đơn Hàng Của Tôi",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White),
        ) {
            tabs.forEachIndexed { idx, label ->
                val isSelected = selectedOrderTab == idx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedOrderTab = idx }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) WhatTheFoodBlue else WhatTheFoodTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .height(2.dp)
                            .width(36.dp)
                            .background(if (isSelected) WhatTheFoodBlue else Color.Transparent),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Bấm vào thẻ để chuyển sang xem chi tiết đơn
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .clickable(onClick = onViewDetail),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🛵", fontSize = 24.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Tài xế đang giao món đến bạn!",
                            color = WhatTheFoodGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Dự kiến giao: 15:25 (còn ~8 phút)",
                            color = WhatTheFoodTextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                    Surface(
                        color = WhatTheFoodGreenLight,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            "ĐANG GIAO",
                            color = WhatTheFoodGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }

                HorizontalDivider(color = WhatTheFoodBorder)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🍛", fontSize = 32.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cơm Tấm Phúc Lộc Thọ - Quang Trung", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("1x Cơm sườn bì chả đặc biệt", color = WhatTheFoodTextSecondary, fontSize = 11.sp)
                        Text("₫ 48.000 (ZaloPay Sandbox)", color = WhatTheFoodBlue, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showToast("Đang kết nối tài xế Nguyễn Văn Tuấn...") },
                        color = Color.White,
                        shape = RoundedCornerShape(8.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(WhatTheFoodBlue, WhatTheFoodBlue))),
                    ) {
                        Text(
                            "📞 Gọi tài xế",
                            color = WhatTheFoodBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onViewDetail),
                        color = WhatTheFoodBlue,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            "Xem chi tiết đơn ›",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// TAB 2: CART SCREEN
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodCartScreen(
    cartCount: Int,
    onCheckout: () -> Unit,
    onClearCart: () -> Unit,
    showToast: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Surface(color = WhatTheFoodBlue, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Giỏ Hàng (${cartCount})",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.weight(1f))
                if (cartCount > 0) {
                    Text(
                        "Xóa tất cả",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            onClearCart()
                            showToast("Đã làm trống giỏ hàng")
                        },
                    )
                }
            }
        }

        if (cartCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛒", fontSize = 52.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Giỏ hàng WhatTheFood đang trống", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Hãy thêm món ngon vào giỏ nhé!", color = WhatTheFoodTextSecondary, fontSize = 12.sp)
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Phúc Long Coffee & Tea", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    HorizontalDivider(color = WhatTheFoodBorder)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🧋", fontSize = 32.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Trà sữa Phúc Long size L", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("Ít đá · 70% đường", color = WhatTheFoodTextSecondary, fontSize = 10.sp)
                            Text("₫ 45.000", color = WhatTheFoodBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Text("x 1", color = WhatTheFoodTextSecondary, fontSize = 12.sp)
                    }

                    HorizontalDivider(color = WhatTheFoodBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WhatTheFoodSky, RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🎟️", fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("Voucher WhatTheFood: Giảm 20.000₫", color = WhatTheFoodBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Đã áp dụng", color = WhatTheFoodGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Tổng thanh toán:", color = WhatTheFoodTextSecondary, fontSize = 11.sp)
                            Text("₫ 25.000", color = WhatTheFoodBlue, fontSize = 18.sp, fontWeight = FontWeight.Black)
                            Text("Tiết kiệm ₫ 20.000", color = WhatTheFoodGreen, fontSize = 10.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        // Bấm Thanh toán để chuyển sang trang Xác nhận đơn
                        Surface(
                            modifier = Modifier.clickable(onClick = onCheckout),
                            color = WhatTheFoodBlue,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                "Thanh toán (1)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// TAB 3: NOTIFICATIONS SCREEN
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodNotificationsScreen(showToast: (String) -> Unit) {
    val notifs = listOf(
        Triple("🎁 Tặng bạn Voucher 50K!", "Deal trưa nay cực sốc, đặt ngay để áp dụng mã giảm giá 50.000đ.", "10 phút trước"),
        Triple("🛵 Đơn hàng đang được giao", "Tài xế đang di chuyển tới địa chỉ của bạn. Vui lòng chú ý điện thoại.", "25 phút trước"),
        Triple("⚡ Flash Sale WhatTheFood mở bán", "Hàng loạt món ngon đồng giá 1Đ chỉ trong khung giờ hôm nay.", "1 giờ trước"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Surface(color = WhatTheFoodBlue, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Thông Báo WhatTheFood",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp),
            )
        }

        Spacer(Modifier.height(8.dp))

        notifs.forEach { (title, desc, time) ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clickable { showToast(title) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WhatTheFoodTextPrimary)
                    Text(desc, fontSize = 11.sp, color = WhatTheFoodTextSecondary)
                    Text(time, fontSize = 9.sp, color = WhatTheFoodTextMuted)
                }
            }
        }
    }
}

// ---------------------------------------------------------
// TAB 4: PROFILE SCREEN
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodProfileScreen(showToast: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(WhatTheFoodBlue, WhatTheFoodBlueLight),
                    ),
                )
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🧑‍🍳", fontSize = 28.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Nguyễn Phước", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Thành viên Kim Cương 💎", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.clickable { showToast("Mở cài đặt tài khoản") },
                ) {
                    Text("Cài đặt", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Ví ZaloPay", color = WhatTheFoodTextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("₫ 250.000", color = WhatTheFoodBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Box(modifier = Modifier.width(1.dp).height(30.dp).background(WhatTheFoodBorder))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Điểm thưởng", color = WhatTheFoodTextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("1.250 Điểm", color = WhatTheFoodGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Box(modifier = Modifier.width(1.dp).height(30.dp).background(WhatTheFoodBorder))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Kho Voucher", color = WhatTheFoodTextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("18 Mã", color = WhatTheFoodGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        val menuOptions = listOf(
            "📍 Sổ địa chỉ nhận hàng (HERE Maps)",
            "❤️ Quán ăn yêu thích",
            "⭐ Đánh giá của tôi",
            "🎟️ Kho Voucher & Ưu đãi",
            "💳 Phương thức thanh toán (ZaloPay)",
            "❓ Trung tâm trợ giúp WhatTheFood",
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Column {
                menuOptions.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showToast("Chọn: $item") }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(item, color = WhatTheFoodTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("›", color = WhatTheFoodTextMuted, fontSize = 16.sp)
                    }
                    if (idx < menuOptions.lastIndex) {
                        HorizontalDivider(color = WhatTheFoodBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// BOTTOM NAVIGATION BAR
// ---------------------------------------------------------

@Composable
private fun WhatTheFoodBottomBar(
    selectedTab: Int,
    cartCount: Int,
    onTabSelected: (Int) -> Unit,
) {
    val items = listOf(
        Triple("🏠", "Trang chủ", 0),
        Triple("📋", "Đơn hàng", 0),
        Triple("🛒", "Giỏ hàng", cartCount),
        Triple("🔔", "Thông báo", 3),
        Triple("👤", "Tôi", 0),
    )

    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 8.dp,
    ) {
        items.forEachIndexed { index, (icon, label, badgeNum) ->
            val isSelected = selectedTab == index
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(index) },
                icon = {
                    if (badgeNum > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = WhatTheFoodBlue,
                                    contentColor = Color.White,
                                ) {
                                    Text(
                                        text = badgeNum.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            },
                        ) {
                            Text(icon, fontSize = 18.sp)
                        }
                    } else {
                        Text(icon, fontSize = 18.sp)
                    }
                },
                label = {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = WhatTheFoodBlue,
                    selectedTextColor = WhatTheFoodBlue,
                    unselectedIconColor = WhatTheFoodTextSecondary,
                    unselectedTextColor = WhatTheFoodTextSecondary,
                    indicatorColor = WhatTheFoodSky,
                ),
            )
        }
    }
}

// ---------------------------------------------------------
// PREVIEWS CHO TỪNG MÀN HÌNH (XEM TRỰC TIẾP TRÊN ANDROID STUDIO)
// ---------------------------------------------------------

@Preview(name = "1. Toàn bộ App (Trang chủ)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun WhatTheFoodPhonePreview() {
    Ophelia_PhamrsoloneTheme {
        WhatTheFoodApp()
    }
}

@Preview(name = "2. Chi tiết món ăn (DetailFood)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun DetailFoodScreenPreview() {
    Ophelia_PhamrsoloneTheme {
        DetailFoodScreen(
            food = recommendedFoods.first(),
            onBack = {},
            onAddToCart = {},
        )
    }
}

@Preview(name = "3. Giỏ hàng (CartScreen)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun CartScreenPreview() {
    Ophelia_PhamrsoloneTheme {
        WhatTheFoodCartScreen(
            cartCount = 2,
            onCheckout = {},
            onClearCart = {},
            showToast = {},
        )
    }
}

@Preview(name = "4. Xác nhận đơn & ZaloPay (ConfirmOrder)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun ConfirmOrderScreenPreview() {
    Ophelia_PhamrsoloneTheme {
        ConfirmOrderScreen(
            onBack = {},
            onOrderSuccess = {},
        )
    }
}

@Preview(name = "5. Danh sách đơn hàng (OrdersScreen)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun OrdersScreenPreview() {
    Ophelia_PhamrsoloneTheme {
        WhatTheFoodOrdersScreen(
            onViewDetail = {},
            showToast = {},
        )
    }
}

@Preview(name = "6. Theo dõi tài xế (DetailOrder)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun DetailOrderScreenPreview() {
    Ophelia_PhamrsoloneTheme {
        DetailOrderScreen(
            onBack = {},
            showToast = {},
        )
    }
}

@Preview(name = "7. Thông tin cá nhân (ProfileScreen)", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun ProfileScreenPreview() {
    Ophelia_PhamrsoloneTheme {
        WhatTheFoodProfileScreen(showToast = {})
    }
}
