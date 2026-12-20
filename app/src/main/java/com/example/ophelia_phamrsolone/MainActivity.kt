package com.example.ophelia_phamrsolone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.activity.compose.BackHandler
import androidx.compose.ui.unit.dp
import com.example.ophelia_phamrsolone.ui.*
import com.example.ophelia_phamrsolone.api.*
import com.example.ophelia_phamrsolone.api.dto.*
import com.example.ophelia_phamrsolone.repository.*
import com.example.ophelia_phamrsolone.repository.AuthRepository.AuthCallback
import com.example.ophelia_phamrsolone.repository.AuthRepository.OtpCallback
import com.example.ophelia_phamrsolone.repository.NotificationRepository.NotificationCallback
import com.example.ophelia_phamrsolone.repository.OrderRepository.OrderCallback
import com.example.ophelia_phamrsolone.api.ErrorInterceptor.OnSessionExpiredListener
import com.example.ophelia_phamrsolone.service.OrderNotifier
import com.example.ophelia_phamrsolone.util.LocationHelper
import com.example.ophelia_phamrsolone.util.LocationHelper.LocationResultCallback
import com.example.ophelia_phamrsolone.ui.AuthScreen
import com.example.ophelia_phamrsolone.ui.RegisterScreen
import com.example.ophelia_phamrsolone.ui.HomeFoodUi
import com.example.ophelia_phamrsolone.ui.HomeScreen
import com.example.ophelia_phamrsolone.ui.SearchScreen
import com.example.ophelia_phamrsolone.ui.FoodDetailScreen
import com.example.ophelia_phamrsolone.ui.CartItemUi
import com.example.ophelia_phamrsolone.ui.CartScreen
import com.example.ophelia_phamrsolone.ui.ConfirmLineUi
import com.example.ophelia_phamrsolone.ui.ConfirmOrderScreen
import com.example.ophelia_phamrsolone.ui.OrderCardUi
import com.example.ophelia_phamrsolone.ui.OrdersScreen
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.ophelia_phamrsolone.zalopay.ZaloPayHelper
import com.example.ophelia_phamrsolone.zalopay.ZaloPayHelper.ZaloPayOrderCallback
import com.example.ophelia_phamrsolone.zalopay.ZaloPayHelper.ZaloPayPaymentListener
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

/**
 * Kryptchi - Food Delivery Android Application.
 * Kết nối với REST backend qua Retrofit (Azure Live Backend).
 * Tích hợp đầy đủ F01 - F16:
 * - F05: Đăng ký với SMS OTP
 * - F06: Đăng nhập, Auto-login, Phân quyền Role (User vs Owner)
 * - F07/F19: Thông báo đơn hàng khi app đang mở
 * - F08: Màn hồ sơ hiển thị dữ liệu thật
 * - F09: Home: 3 tab gợi ý (Gần bạn, Bán chạy, Đánh giá 4.8+) + Phân trang dữ liệu
 * - F10: Quyền vị trí & FusedLocation lấy tọa độ GPS thực tế
 * - F11: Tìm kiếm món theo từ khóa, danh mục, gợi ý nhanh
 * - F12: Màn chi tiết món với kích thước (Size), số lượng, ghi chú
 * - F13: Giỏ hàng nhóm theo nhà hàng với subtotal từng quán
 * - F14: Chọn địa chỉ trên bản đồ tương tác & Reverse Geocoding
 * - F15: Màn xác nhận & tạo đơn hàng chuẩn REST API
 * - F16: Tích hợp thanh toán ZaloPay SDK Sandbox & Deep link
 */
class MainActivity : ComponentActivity() {
    private var askedNotificationPermission = false
    private var page by mutableStateOf<(@Composable () -> Unit)?>(null)
    private var ownerNavigation by mutableStateOf(false)
    private val signedInState = mutableStateOf(false)
    private var signedIn: Boolean
        get() = signedInState.value
        set(value) {
            signedInState.value = value
            updateNotifier()
        }
    private val notifier by lazy { OrderNotifier(this) }
    private var started = false
    private var screen by mutableStateOf(Screen.AUTH)
    private var selected: Food? = null
    private var foodRequestId: Long? = null
    private var currentShippingInfo: ShippingInfoDto? = null // F17: đơn hàng thực tế từ API
    private var pendingOrderIdFromNotification: Long = -1 // F19/F20: orderId mở từ thông báo
    private var address by mutableStateOf<String?>(null)
    private var selectedLatitude by mutableStateOf(10.8222)
    private var selectedLongitude by mutableStateOf(106.6875)
    private var placingOrder by mutableStateOf(false)
    private var ownerOrderFilter: String? = null
    private val cart = mutableStateListOf<Line>()


    private val recommendations = mutableStateListOf<HomeFoodUi>()
    private var homeTab by mutableIntStateOf(1)
    private var homePage by mutableIntStateOf(0)
    private var homeLoading by mutableStateOf(false)
    private var homeError by mutableStateOf<String?>(null)
    private var homeHasNext by mutableStateOf(false)
    private var homeRequest = 0
    private var cartLoading by mutableStateOf(false)
    private var cartError by mutableStateOf<String?>(null)
    private var cartBusy by mutableStateOf(false)
    private var checkoutRestaurantId: Long? = null
    private var paymentBusy by mutableStateOf(false)
    private var pendingCreatedOrderId: Long? = null
    private val pageSize = 10

    private companion object {
        const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1901
    }

    private enum class Screen {
        AUTH, REGISTER, HOME, SEARCH, FOOD, CART, CONFIRM, ORDER_SUCCESS, ORDERS, ORDER, MAP, NOTIFICATIONS, PROFILE, PROFILE_DETAIL, RATING
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CrypterTheme {
                BackHandler(enabled = screen != Screen.HOME && screen != Screen.AUTH) { navigateBack() }
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().imePadding()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        Surface(Modifier.widthIn(max = 760.dp).fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            key(page) { page?.invoke() }
                        }
                    }
                    if (signedIn && screen != Screen.AUTH && screen != Screen.REGISTER) {
                        val destinations = listOf(
                            Triple(Screen.HOME, if (ownerNavigation) "Kênh quán" else "Trang chủ", android.R.drawable.ic_menu_view),
                            Triple(Screen.ORDERS, if (ownerNavigation) "Quản lý đơn" else "Đơn hàng", android.R.drawable.ic_menu_agenda),
                            Triple(Screen.CART, "Giỏ hàng", android.R.drawable.ic_menu_add),
                            Triple(Screen.NOTIFICATIONS, "Thông báo", android.R.drawable.ic_dialog_info),
                            Triple(Screen.PROFILE, "Tôi", android.R.drawable.ic_menu_myplaces)
                        )
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets(0, 0, 0, 0)) {
                            destinations.filter { !ownerNavigation || it.first != Screen.CART }.forEach { (target, label, icon) ->
                                NavigationBarItem(selected = selectedTab() == target, onClick = { show(target) },
                                    icon = {
                                        val bitmap = remember(icon) { getDrawable(icon)!!.toBitmap().asImageBitmap() }
                                        Icon(bitmap, null, Modifier.size(24.dp))
                                    }, label = { Text(label) }, alwaysShowLabel = false)
                            }
                        }
                    }
                }
            }
        }

        TokenManager.init(this)
        ErrorInterceptor.setOnSessionExpiredListener {
            signedIn = false
            ownerNavigation = false
            cart.clear()
            currentShippingInfo = null
            toast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.")
            show(Screen.AUTH)
        }
        show(Screen.HOME)
        fetchFoodsFromApi()
        if (TokenManager.getInstance().refreshToken != null) {
            AuthRepository.getInstance().fetchUserInfo(object : AuthCallback {
                override fun onSuccess(info: UserInfoDto) {
                    signedIn = true
                    applyRoleNavigation(info.role)
                    if (screen == Screen.HOME) show(Screen.HOME)
                }
                override fun onError(message: String?) { toast(message) }
            })
        } else TokenManager.getInstance().clear()
        if (LocationHelper.hasLocationPermission(this)) fetchLocationFromGps(false)
    }

    override fun onStart() {
        super.onStart()
        started = true
        updateNotifier()
    }

    override fun onStop() {
        started = false
        updateNotifier()
        super.onStop()
    }

    /** Chỉ kiểm tra thông báo khi đã đăng nhập và app đang hiển thị. */
    private fun updateNotifier() {
        if (signedIn && started) {
            requestNotificationPermission()
            notifier.start()
        } else notifier.stop()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || askedNotificationPermission) return
        askedNotificationPermission = true
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_PERMISSION_REQUEST_CODE)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F06: Điều hướng role (Role Navigation) – Khách hàng (User) vs Chủ quán (Owner)
    // ─────────────────────────────────────────────────────────────────────────
    private fun applyRoleNavigation(role: String?) {
        ownerNavigation = role.equals("Owner", true) || role.equals("Admin", true)
    }

    private fun selectedTab() = when (screen) {
        Screen.ORDER, Screen.RATING, Screen.ORDER_SUCCESS -> Screen.ORDERS
        Screen.CONFIRM -> Screen.CART
        Screen.PROFILE_DETAIL -> Screen.PROFILE
        Screen.MAP -> if (cart.isEmpty()) Screen.HOME else Screen.CART
        Screen.SEARCH, Screen.FOOD -> Screen.HOME
        else -> screen
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F10: Lấy vị trí thực tế bằng GPS FusedLocationProviderClient
    // ─────────────────────────────────────────────────────────────────────────
    private fun fetchLocationFromGps(showToast: Boolean) {
        if (!LocationHelper.hasLocationPermission(this)) {
            LocationHelper.requestLocationPermission(this)
            return
        }

        if (showToast) toast("📡 Đang xác định tọa độ GPS qua FusedLocation...")
        LocationHelper.fetchCurrentLocation(this, object : LocationResultCallback {
            override fun onLocationFound(foundAddress: String?, lat: Double, lng: Double) {
                address = foundAddress ?: address
                selectedLatitude = lat
                selectedLongitude = lng
                if (showToast) toast("📍 Đã cập nhật vị trí GPS: $address")

            }

            override fun onError(errorMessage: String?) {
                if (showToast) toast("⚠️ " + errorMessage)
            }
        })
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST_CODE) {
            // Android may grant approximate location while fine location is denied.
            // LocationHelper supports either permission, so query the effective state.
            if (LocationHelper.hasLocationPermission(this)) {
                toast("✅ Đã cấp quyền vị trí!")
                fetchLocationFromGps(true)
            } else {
                toast("Bạn đã từ chối quyền vị trí. Kryptchi dùng địa chỉ mặc định.")
            }
        }
    }

    private fun navigateBack() {
        show(when (screen) {
            Screen.REGISTER -> Screen.AUTH
            Screen.ORDER -> Screen.ORDERS
            Screen.PROFILE_DETAIL -> Screen.PROFILE
            Screen.RATING -> if (currentShippingInfo != null) Screen.ORDER else Screen.HOME
            Screen.MAP -> if (cart.isEmpty()) Screen.HOME else Screen.CONFIRM
            Screen.CONFIRM -> Screen.CART
            else -> Screen.HOME
        })
    }

    private fun show(next: Screen) {
        if (!signedIn && next in setOf(Screen.ORDERS, Screen.ORDER, Screen.CART, Screen.CONFIRM, Screen.PROFILE, Screen.PROFILE_DETAIL, Screen.NOTIFICATIONS, Screen.RATING)) {
            toast("Vui lòng đăng nhập để tiếp tục")
            show(Screen.AUTH)
            return
        }
        screen = next
        when (next) {
            Screen.AUTH -> auth()
            Screen.REGISTER -> register()
            Screen.HOME -> home()
            Screen.SEARCH -> search("")
            Screen.FOOD -> food()
            Screen.CART -> cart()
            Screen.CONFIRM -> confirm()
            Screen.ORDER_SUCCESS -> orderSuccess()
            Screen.ORDERS -> orders()
            Screen.ORDER -> order()
            Screen.MAP -> map()
            Screen.NOTIFICATIONS -> notifications()
            Screen.PROFILE -> profile()
            Screen.PROFILE_DETAIL -> profileDetail()
            Screen.RATING -> rating()
        }
    }



    private fun toast(s: String?) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    }

    private fun cash(n: Number): String =
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN")).format(n.toDouble())

    private fun subtotal(): Double =
        cart.filter { it.food.restaurantId == checkoutRestaurantId }.sumOf { it.food.price * it.quantity }



    // ─────────────────────────────────────────────────────────────────────────
    // F06: AUTH – Đăng nhập tài khoản & Điều hướng Role
    // ─────────────────────────────────────────────────────────────────────────
    private fun auth() {
        var otpPhone: String? = null
        val repo = AuthRepository.getInstance()
        fun callback(done: () -> Unit) = object : AuthCallback {
            override fun onSuccess(info: UserInfoDto) {
                done()
                signedIn = true
                applyRoleNavigation(info.role)
                cart.clear()
                show(Screen.HOME)
                fetchFoodsFromApi()
            }
            override fun onError(message: String?) { done(); toast(message) }
        }
        page = {
            AuthScreen(
                onSendOtp = { phone, done ->
                    repo.sendVerificationCode(phone, object : OtpCallback {
                        override fun onCodeSent() { otpPhone = repo.normalizePhoneNumber(phone); done(); toast("Đã gửi mã OTP") }
                        override fun onError(message: String?) { done(); toast(message) }
                    })
                },
                onLogin = { phone, otp, done ->
                    if (repo.normalizePhoneNumber(phone) != otpPhone) {
                        done()
                        toast("Vui lòng gửi OTP cho số điện thoại này")
                    } else repo.verifyOtpAndLogin(otp, phone, callback(done))
                },
                onRegister = { show(Screen.REGISTER) },
                onBrowse = { show(Screen.HOME); fetchFoodsFromApi() },
            )
        }
    }



    // ─────────────────────────────────────────────────────────────────────────
    // F05: REGISTER – Màn đăng ký tài khoản với xác thực SMS OTP
    // ─────────────────────────────────────────────────────────────────────────
    private fun register() {
        var otpPhone: String? = null
        val repo = AuthRepository.getInstance()
        page = {
            RegisterScreen(
                onBack = { show(Screen.AUTH) },
                onSendOtp = { phone, done ->
                    repo.sendVerificationCode(phone, object : OtpCallback {
                        override fun onCodeSent() { otpPhone = repo.normalizePhoneNumber(phone); done(); toast("Đã gửi mã OTP") }
                        override fun onError(message: String?) { done(); toast(message) }
                    })
                },
                onRegister = { name, phone, role, otp, done ->
                    if (name.isBlank() || repo.normalizePhoneNumber(phone) != otpPhone) {
                        done()
                        toast("Vui lòng nhập tên và xác thực số điện thoại đã chọn")
                    } else repo.verifyOtpAndRegister(otp, name.trim(), role, phone,
                        object : AuthCallback {
                            override fun onSuccess(info: UserInfoDto) {
                                done()
                                signedIn = true
                                applyRoleNavigation(info.role)
                                show(Screen.HOME)
                                fetchFoodsFromApi()
                            }
                            override fun onError(message: String?) { done(); toast(message) }
                        })
                },
            )
        }
    }


    // ─────────────────────────────────────────────────────────────────────────
    // Tải danh sách món từ GET /fooditems
    // ─────────────────────────────────────────────────────────────────────────
    private fun fetchFoodsFromApi() {
        val version = ++homeRequest
        homeLoading = true
        homeError = null
        recommendations.clear()
        if (homeTab == 0 && address.isNullOrBlank()) {
            homeLoading = false
            homeError = "Vui lòng chọn vị trí giao hàng để xem món gần bạn"
            homeHasNext = false
            return
        }
        val api = ApiClient.getInstance().foodApi
        val call = when (homeTab) {
            0 -> api.getRecommendedByLocation(selectedLongitude, selectedLatitude, homePage, pageSize)
            1 -> api.getRecommendedBySoldAmount(homePage, pageSize)
            else -> api.getRecommendedByRating(homePage, pageSize)
        }
        call.enqueue(object : Callback<MutableList<FoodNearbyDto>> {
            override fun onResponse(call: Call<MutableList<FoodNearbyDto>>, response: Response<MutableList<FoodNearbyDto>>) {
                if (version != homeRequest) return
                homeLoading = false
                val items = response.body()
                if (!response.isSuccessful || items == null) {
                    homeError = "Không thể tải món ăn (HTTP ${response.code()}). Vui lòng thử lại."
                    homeHasNext = false
                    return
                }
                recommendations.addAll(items.filter { it.foodId != null }.map {
                    HomeFoodUi(it.foodId.toString(), it.name.orEmpty(), it.restaurantName.orEmpty(), "",
                        (it.rating?.avgRating ?: 0.0).toFloat(),
                        if (homeTab == 0) it.distanceInKm else null, it.soldAmount ?: 0, imageUrl = it.imgUrl)
                })
                homeHasNext = items.size == pageSize
            }
            override fun onFailure(call: Call<MutableList<FoodNearbyDto>>, error: Throwable) {
                if (version != homeRequest) return
                homeLoading = false
                homeHasNext = false
                homeError = "Không thể kết nối máy chủ. Kiểm tra mạng và thử lại."
            }
        })
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F09: HOME – 3 Tab gợi ý + Phân trang (Paging) & F10: Vị trí
    // ─────────────────────────────────────────────────────────────────────────
    private fun ownerDashboard() {
        val statuses = listOf(
            "pending" to "Chờ duyệt",
            "approved" to "Đã duyệt",
            "delivering" to "Đang giao",
            "delivered" to "Đã giao",
            "completed" to "Hoàn thành",
        )
        val counts = mutableStateMapOf<String, Int>()
        var pendingLoads by mutableStateOf(statuses.size)
        var loading by mutableStateOf(true)

        fun finishLoad(status: String, size: Int) {
            runOnUiThread {
                counts[status] = size
                pendingLoads -= 1
                loading = pendingLoads > 0
            }
        }

        statuses.forEach { (status, _) ->
            OrderRepository.getInstance().getOwnerOrdersByStatus(
                status,
                object : OrderCallback<MutableList<ShippingInfoDto?>?> {
                    override fun onSuccess(list: MutableList<ShippingInfoDto?>?) {
                        finishLoad(status, list?.size ?: 0)
                    }

                    override fun onError(msg: String?) {
                        finishLoad(status, -1)
                    }
                },
            )
        }

        page = {
            ScreenColumn("Kênh chủ quán") {
                Text("Theo dõi và xử lý đơn của quán.")
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                statuses.forEach { (status, label) ->
                    Card(
                        onClick = {
                            ownerOrderFilter = status
                            show(Screen.ORDERS)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (loading && status !in counts) "…" else if (counts[status] == -1) "Không tải được" else "${counts[status] ?: 0} đơn tải về",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        ownerOrderFilter = "pending"
                        show(Screen.ORDERS)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Mở quản lý đơn hàng")
                }
            }
        }
    }

    private fun home() {
        if (ownerNavigation && signedIn) {
            ownerDashboard()
            return
        }
        page = {
            HomeScreen(
                address.orEmpty(), recommendations, homeTab, homePage, homeLoading, homeError, homeHasNext,
                onTab = { homeTab = it; homePage = 0; fetchFoodsFromApi() },
                onPage = { homePage = it; fetchFoodsFromApi() },
                onRetry = { fetchFoodsFromApi() },
                onSearch = { keyword -> if (signedIn) search(keyword) else show(Screen.AUTH) },
                onFood = { id -> openFood(id) },
                onCart = { show(Screen.CART) },
                onAddress = { show(Screen.MAP) },
                onAccount = { show(if (signedIn) Screen.PROFILE else Screen.AUTH) },
                signedIn = signedIn,
            )
        }
    }

    private fun openFood(id: String) {
        if (!signedIn) {
            toast("Đăng nhập để xem giá, chi tiết và đặt món")
            show(Screen.AUTH)
            return
        }
        val foodId = id.toLongOrNull() ?: return
        screen = Screen.FOOD
        var loading by mutableStateOf(true)
        var error by mutableStateOf<String?>(null)
        fun load() {
            loading = true
            error = null
            ApiClient.getInstance().foodApi.getFoodById(foodId).enqueue(object : Callback<FoodItemDetailDto> {
                override fun onResponse(call: Call<FoodItemDetailDto>, response: Response<FoodItemDetailDto>) {
                    if (screen != Screen.FOOD || foodRequestId != foodId) return
                    loading = false
                    val dto = response.body()
                    if (response.isSuccessful && dto != null && dto.id != null) {
                        selected = foodFromDto(dto)
                        food()
                    } else error = "Không thể tải món ăn (HTTP ${response.code()})"
                }
                override fun onFailure(call: Call<FoodItemDetailDto>, failure: Throwable) {
                    loading = false
                    error = "Không thể kết nối máy chủ"
                }
            })
        }
        foodRequestId = foodId
        page = {
            ScreenColumn("Chi tiết món", { show(Screen.HOME) }) {
                if (loading) LinearProgressIndicator()
                error?.let { Text(it); TextButton(onClick = ::load) { Text("Thử lại") } }
            }
        }
        load()
    }

    private fun foodFromDto(dto: FoodItemDetailDto) = Food(
        id = dto.id.toString(),
        restaurantId = dto.restaurant?.id ?: 0,
        name = dto.foodName.orEmpty(),
        restaurant = dto.restaurant?.name.orEmpty(),
        description = dto.description.orEmpty(),
        price = dto.price ?: 0.0,
        imageUrl = dto.cldnrUrl,
        available = dto.available == true,
        sold = dto.soldAmount ?: 0,
    )



    // ─────────────────────────────────────────────────────────────────────────
    // F11: SEARCH – Tìm kiếm món ăn chuyên sâu theo từ khóa & danh mục
    // ─────────────────────────────────────────────────────────────────────────
    private fun search(initial: String) {
        screen = Screen.SEARCH
        var items by mutableStateOf(emptyList<HomeFoodUi>())
        var loading by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        var index by mutableIntStateOf(0)
        var hasNext by mutableStateOf(false)
        var version = 0
        fun load(pageNumber: Int) {
            index = pageNumber
            val request = ++version
            loading = true
            error = null
            ApiClient.getInstance().foodApi.list(pageNumber, pageSize, initial).enqueue(object : Callback<MutableList<FoodItemDetailDto>> {
                override fun onResponse(call: Call<MutableList<FoodItemDetailDto>>, response: Response<MutableList<FoodItemDetailDto>>) {
                    if (request != version) return
                    loading = false
                    val data = response.body()
                    if (!response.isSuccessful || data == null) { error = "Không thể tìm món (HTTP ${response.code()})"; return }
                    items = data.filter { it.id != null }.map {
                        HomeFoodUi(it.id.toString(), it.foodName.orEmpty(), it.restaurant?.name.orEmpty(),
                            cash(it.price ?: 0.0), 0f, null, it.soldAmount ?: 0, imageUrl = it.cldnrUrl)
                    }
                    hasNext = data.size == pageSize
                }
                override fun onFailure(call: Call<MutableList<FoodItemDetailDto>>, failure: Throwable) {
                    if (request == version) { loading = false; error = "Không thể kết nối máy chủ" }
                }
            })
        }
        page = { SearchScreen(initial, items, loading, error, index, hasNext,
            onSearch = { search(it) }, onPage = ::load, onFood = ::openFood, onBack = { show(Screen.HOME) }) }
        load(0)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F12: FOOD DETAIL – Màn hình chi tiết món (Ảnh, Size, Số lượng, Ghi chú)
    // ─────────────────────────────────────────────────────────────────────────
    private fun food() {
        val item = selected ?: return show(Screen.HOME)
        page = {
            FoodDetailScreen(item.name, item.restaurant, item.description, cash(item.price), item.imageUrl, item.available, cartBusy,
                onBack = { show(Screen.HOME) }, onAdd = { quantity -> addFood(item, quantity) })
        }
    }

    private fun addFood(item: Food, quantity: Int) {
        if (cartBusy) return
        cartBusy = true
        val repo = CartRepository.getInstance()
        repo.getCartByRestaurant(item.restaurantId, object : CartRepository.CartCallback<CartItemDto> {
            override fun onSuccess(data: CartItemDto) {
                val current = data.orderDetails.orEmpty().firstOrNull { it.foodItem?.id?.toString() == item.id }?.amount ?: 0
                save(current + quantity)
            }
            override fun onError(message: String?) {
                // A restaurant may not yet have a cart. Load all carts to distinguish an empty cart from an API error.
                repo.getAllCarts(object : CartRepository.CartCallback<MutableList<CartItemDto>> {
                    override fun onSuccess(data: MutableList<CartItemDto>) {
                        val current = data.flatMap { it.orderDetails.orEmpty() }.firstOrNull { it.foodItem?.id?.toString() == item.id }?.amount ?: 0
                        save(current + quantity)
                    }
                    override fun onError(message: String?) { cartBusy = false; toast(message) }
                })
            }
            private fun save(amount: Int) {
                repo.addToCart(item.id.toLong(), amount, object : CartRepository.ActionCallback {
                    override fun onSuccess() {
                        cartBusy = false
                        toast("Đã thêm món vào giỏ")
                        if (screen == Screen.FOOD) show(Screen.CART)
                    }
                    override fun onError(message: String?) { cartBusy = false; toast(message) }
                })
            }
        })
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F13: CART – Giỏ hàng nhóm theo nhà hàng (Grouped by Restaurant)
    // ─────────────────────────────────────────────────────────────────────────
    private fun cart() {
        page = {
            CartScreen(
                cart.map { CartItemUi(it.food.id.toLong(), it.food.name, it.food.restaurantId, it.food.restaurant, cash(it.food.price), it.quantity) },
                cartLoading, cartBusy, cartError,
                onRefresh = { loadCart() },
                onQuantity = { id, quantity -> updateCart(id, quantity) },
                onRemove = { id -> updateCart(id, 0) },
                onCheckout = { restaurantId -> checkoutRestaurantId = restaurantId; show(Screen.CONFIRM) },
            )
        }
        loadCart()
    }

    private fun loadCart() {
        cartLoading = true
        cartError = null
        CartRepository.getInstance().getAllCarts(object : CartRepository.CartCallback<MutableList<CartItemDto>> {
            override fun onSuccess(data: MutableList<CartItemDto>) {
                cart.clear()
                data.forEach { group ->
                    group.orderDetails.orEmpty().forEach { line ->
                        val dto = line.foodItem
                        if (dto?.id != null && dto.restaurant?.id != null) {
                            cart.add(Line(foodFromDto(dto), line.amount ?: 0))
                        }
                    }
                }
                cartLoading = false
            }
            override fun onError(message: String?) { cartLoading = false; cartError = message ?: "Không thể tải giỏ hàng" }
        })
    }

    private fun updateCart(id: Long, quantity: Int) {
        if (cartBusy || cartLoading) return
        cartBusy = true
        val callback = object : CartRepository.ActionCallback {
            override fun onSuccess() { cartBusy = false; loadCart() }
            override fun onError(message: String?) { cartBusy = false; toast(message) }
        }
        if (quantity <= 0) CartRepository.getInstance().removeCartItem(id, callback)
        else CartRepository.getInstance().addToCart(id, quantity, callback)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F15: CONFIRM – Màn xác nhận chi tiết món, địa chỉ & Tạo đơn hàng
    // F16: Tích hợp thanh toán ZaloPay Sandbox
    // ─────────────────────────────────────────────────────────────────────────
    private fun confirm() {
        val lines = cart.filter { it.food.restaurantId == checkoutRestaurantId }
        if (lines.isEmpty()) {
            toast("Giỏ hàng của quán đang trống")
            show(Screen.CART)
            return
        }
        page = {
            ConfirmOrderScreen(
                address = address.orEmpty(),
                lines = lines.map { ConfirmLineUi(it.food.name, "× ${it.quantity}", cash(it.food.price * it.quantity)) },
                total = cash(lines.sumOf { it.food.price * it.quantity }),
                onBack = { show(Screen.CART) }, onAddress = { show(Screen.MAP) },
                submitting = placingOrder,
                onPlaceOrder = { note, cashPayment -> placeOrderWithBackend(note, cashPayment, lines) },
            )
        }
    }

    /**
     * F15 & F16: Tạo đơn hàng với Backend Azure và xử lý thanh toán ZaloPay Sandbox
     */
    private fun placeOrderWithBackend(note: String, cashPayment: Boolean, lines: List<Line>) {
        if (placingOrder) return
        val restaurantId = checkoutRestaurantId ?: return
        if (address.isNullOrBlank()) {
            toast("Vui lòng chọn địa chỉ nhận hàng")
            return
        }
        if (lines.isEmpty() || lines.any { it.food.restaurantId != restaurantId || it.quantity <= 0 }) {
            toast("Giỏ hàng không hợp lệ. Vui lòng tải lại.")
            return
        }
        placingOrder = true
        val request = CreateOrderRequestDto(
            restaurantId,
            lines.map { CreateOrderItemDto(it.food.id.toLong(), it.quantity) },
            if (cashPayment) "Cash" else "ZaloPay",
            AddressDto(address, selectedLongitude, selectedLatitude), note.trim(),
        )
        OrderRepository.getInstance().createOrder(request, object : OrderCallback<CreateOrderResponseDto> {
            override fun onSuccess(response: CreateOrderResponseDto) {
                placingOrder = false
                val id = response.id
                if (id == null || id <= 0) {
                    toast("Máy chủ chưa trả mã đơn. Hãy kiểm tra lịch sử đơn trước khi đặt lại.")
                    show(Screen.ORDERS)
                    return
                }
                pendingCreatedOrderId = id
                currentShippingInfo = null
                pendingOrderIdFromNotification = id
                // The order already exists. All retries continue from its detail screen.
                CartRepository.getInstance().clearCart(restaurantId, object : CartRepository.ActionCallback {
                    override fun onSuccess() { cart.removeAll { it.food.restaurantId == restaurantId } }
                    override fun onError(message: String?) { toast("Đơn #$id đã tạo. Giỏ hàng chưa làm mới, vui lòng kiểm tra trước khi đặt lại.") }
                })
                toast("Đã tạo đơn #$id")
                show(Screen.ORDER)
            }
            override fun onError(message: String?) {
                placingOrder = false
                toast(message ?: "Không tạo được đơn. Kiểm tra lịch sử đơn nếu kết nối bị gián đoạn.")
            }
        })
    }

    private fun payOrder(info: ShippingInfoDto) {
        if (paymentBusy) return
        val id = info.id ?: return
        paymentBusy = true
        pendingCreatedOrderId = id
        ZaloPayHelper.getInstance().createOrder(id, (info.totalPrice ?: 0.0).toLong(), "Đơn #$id",
            object : ZaloPayOrderCallback {
                override fun onSuccess(token: String?, url: String?, transaction: String?) {
                    ZaloPayHelper.getInstance().startPayment(this@MainActivity, token, url, transaction,
                        (info.totalPrice ?: 0.0).toLong(), object : ZaloPayPaymentListener {
                            override fun onPaymentSuccess(transaction: String?) { reloadPaidOrder(id) }
                            override fun onPaymentCanceled() { paymentBusy = false; toast("Bạn có thể thanh toán lại từ chi tiết đơn #$id") }
                            override fun onPaymentError(message: String?) { paymentBusy = false; toast(message) }
                        })
                }
                override fun onError(message: String?) { paymentBusy = false; toast(message) }
            })
    }

    private fun reloadPaidOrder(id: Long) {
        paymentBusy = false
        currentShippingInfo = null
        pendingOrderIdFromNotification = id
        toast("Đang tải trạng thái thanh toán từ máy chủ")
        if (signedIn) show(Screen.ORDER)
    }

    /** Xử lý khi không kết nối được server: vẫn cho đặt hàng với ID tạm  */


    private fun orderSuccess() {
        pendingOrderIdFromNotification = pendingCreatedOrderId ?: -1
        currentShippingInfo = null
        show(Screen.ORDER)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F17: Màn Đơn hàng – hiển thị danh sách đơn thực tế + filter tab
    // ─────────────────────────────────────────────────────────────────────────
    private fun orders() {
        val isOwnerCompose = ownerNavigation
        val ordersState = mutableStateListOf<OrderCardUi>()
        val loadingState = mutableStateOf(true)
        var activeStatus by mutableStateOf<String?>(if (isOwnerCompose) ownerOrderFilter ?: "pending" else null)
        var requestVersion = 0
        fun loadOrders(status: String?) {
            val version = ++requestVersion
            activeStatus = status
            if (isOwnerCompose) ownerOrderFilter = status
            loadingState.value = true
            ordersState.clear()
            val callback = object : OrderCallback<MutableList<ShippingInfoDto?>?> {
                override fun onSuccess(list: MutableList<ShippingInfoDto?>?) {
                    runOnUiThread {
                        if (version != requestVersion) return@runOnUiThread
                        ordersState.clear()
                        list.orEmpty().filterNotNull().forEach { order ->
                            val id = order.id ?: return@forEach
                            ordersState.add(OrderCardUi(id, order.restaurant?.name ?: "Nhà hàng", statusLabel(order.status), cash((order.totalPrice ?: 0.0).toInt()), order.orderTime?.replace("T", " ")?.take(16) ?: ""))
                        }
                        loadingState.value = false
                    }
                }
                override fun onError(msg: String?) {
                    runOnUiThread { if (version == requestVersion) { loadingState.value = false; toast(msg) } }
                }
            }
            if (isOwnerCompose) OrderRepository.getInstance().getOwnerOrdersByStatus(status ?: "pending", callback)
            else if (status == null) OrderRepository.getInstance().getAllOrders(callback)
            else OrderRepository.getInstance().getOrdersByStatus(status, callback)
        }
        page = {
            CrypterTheme {
                OrdersScreen(isOwnerCompose, ordersState, loadingState.value, activeStatus, { status -> loadOrders(status) }, { loadOrders(activeStatus) }, { id ->
                    val versionForDetail = ++requestVersion
                    OrderRepository.getInstance().getOrderDetail(id, object : OrderCallback<ShippingInfoDto> {
                        override fun onSuccess(info: ShippingInfoDto) { runOnUiThread { if (screen == Screen.ORDERS && versionForDetail == requestVersion) { currentShippingInfo = info; show(Screen.ORDER) } } }
                        override fun onError(msg: String?) { runOnUiThread { toast("Không thể tải chi tiết đơn: " + msg) } }
                    })
                })
            }
        }
        loadOrders(activeStatus)
    }
    /** Nhãn trạng thái tiếng Việt  */
    private fun statusLabel(status: String?): String {
        if (status == null) return "Không rõ"
        when (status) {
            "Pending" -> return "⏳ Chờ xác nhận"
            "Approved" -> return "✅ Đã duyệt"
            "Delivering" -> return "🚴 Đang giao"
            "Delivered" -> return "📦 Đã giao"
            "Completed" -> return "🎉 Hoàn thành"
            else -> return status
        }
    }



    // ─────────────────────────────────────────────────────────────────────────
    // F17: Chi tiết đơn hàng – dữ liệu thực tế, F18 entry point
    // ─────────────────────────────────────────────────────────────────────────
    private fun order() {
        val remoteId = pendingOrderIdFromNotification.takeIf { it > 0 } ?: currentShippingInfo?.id ?: pendingCreatedOrderId
        pendingOrderIdFromNotification = -1
        val repo = OrderRepository.getInstance()
        var detail by mutableStateOf(currentShippingInfo)
        var busy by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        fun refresh() {
            val id = remoteId ?: return
            busy = true
            error = null
            repo.getOrderDetail(id, object : OrderCallback<ShippingInfoDto> {
                override fun onSuccess(info: ShippingInfoDto) { detail = info; busy = false }
                override fun onError(msg: String?) { error = msg ?: "Không thể tải đơn"; busy = false }
            })
        }
        if (detail == null && remoteId != null) refresh()
        page = {
            val si = detail
            ScreenColumn("Chi tiết đơn hàng #" + (remoteId?.toString() ?: pendingCreatedOrderId?.toString().orEmpty()), { show(Screen.ORDERS) }) {
                if (busy) LinearProgressIndicator()
                error?.let { Text(it); TextButton(onClick = ::refresh, enabled = !busy) { Text("Tải lại") } }
                if (si != null) {
                    Text(statusLabel(si.status), style = MaterialTheme.typography.titleLarge)
                    Text(si.orderTime.orEmpty().replace("T", " ").take(16))
                    Text("Thanh toán: " + (si.paymentMethod ?: "Tiền mặt"))
                    Text("Trạng thái thanh toán: " + when (si.paymentStatus) {
                        "Succeeded" -> "Đã thanh toán"
                        "Pending" -> "Chờ thanh toán"
                        "Failed" -> "Thất bại"
                        else -> si.paymentStatus.orEmpty()
                    })
                    if (!ownerNavigation && si.paymentMethod == "ZaloPay" && si.paymentStatus != "Succeeded") {
                        Button(enabled = !paymentBusy, onClick = { payOrder(si) }) {
                            Text(if (paymentBusy) "Đang mở thanh toán…" else "Thanh toán ZaloPay")
                        }
                    }
                    TextButton(enabled = !busy, onClick = ::refresh) { Text("Làm mới trạng thái") }
                    Text(si.address?.name.orEmpty())
                    si.userNote?.takeIf { it.isNotBlank() }?.let { Text("Ghi chú: $it") }
                    Text(si.restaurant?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                    si.shippingInfoDetails.orEmpty().forEach { line ->
                        val qty = line.amount ?: 1
                        Text("${line.foodItem?.foodName ?: "Món ăn"} × $qty   " + cash(((line.foodItem?.price ?: 0.0).toDouble() * qty).toInt()))
                    }
                    Text("Tổng tiền: " + cash((si.totalPrice ?: 0.0).toInt()), style = MaterialTheme.typography.titleLarge)
                    val next = nextStatus(si.status)
                    val acceptDelivery = !ownerNavigation && si.status == "Delivered"
                    if (si.id != null && (ownerNavigation && next != null || acceptDelivery)) {
                        Button(enabled = !busy && error == null, onClick = {
                            busy = true
                            val callback = object : OrderRepository.SimpleCallback {
                                override fun onSuccess() { refresh() }
                                override fun onError(msg: String?) { busy = false; toast(msg) }
                            }
                            if (acceptDelivery) repo.setCompleted(si.id, callback)
                            else repo.updateOwnerOrder(si.id, next, callback)
                        }) { Text(if (acceptDelivery) "Xác nhận đã nhận hàng" else if (next == "Approved") "Duyệt đơn" else statusLabel(next)) }
                    }
                    if (!ownerNavigation && si.status == "Completed") {
                        Button(onClick = { currentShippingInfo = si; show(Screen.RATING) }) { Text("Đánh giá") }
                    }
                } else if (remoteId == null) {
                    Text("Chọn một đơn trong danh sách để xem chi tiết")
                }
            }
        }
    }

    /** Trạng thái kế tiếp (cho Owner)  */
    private fun nextStatus(current: String?): String? {
        if (current == null) return null
        when (current) {
            "Pending" -> return "Approved"
            "Approved" -> return "Delivering"
            "Delivering" -> return "Delivered"
            else -> return null
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F14: MAP – Chọn địa chỉ trên bản đồ tương tác & Reverse Geocoding
    // ─────────────────────────────────────────────────────────────────────────
    private fun map() {
        val back = { show(if (cart.isEmpty()) Screen.HOME else Screen.CONFIRM) }
        val mapHtml = ("<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'/>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>body{margin:0;padding:0;background:#f5f6f8;} #map{width:100%;height:100vh;} .leaflet-control-attribution{display:none;}</style>"
                + "</head><body><div id='map'></div><script>"
                + "var lat = " + selectedLatitude + "; var lng = " + selectedLongitude + ";"
                + "var map = L.map('map', {zoomControl: false}).setView([lat, lng], 16);"
                + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {maxZoom: 19}).addTo(map);"
                + "var marker = L.marker([lat, lng], {draggable: true}).addTo(map);"
                + "marker.bindPopup('<b>📍 Điểm giao hàng</b>').openPopup();"
                + "marker.on('dragend', function(e){ var pos = marker.getLatLng(); if(window.AndroidMapBridge){ window.AndroidMapBridge.onLocationSelected(pos.lat, pos.lng); } });"
                + "map.on('click', function(e){ marker.setLatLng(e.latlng); map.panTo(e.latlng); if(window.AndroidMapBridge){ window.AndroidMapBridge.onLocationSelected(e.latlng.lat, e.latlng.lng); } });"
                + "window.updateMarker = function(newLat, newLng){ map.setView([newLat, newLng], 16); marker.setLatLng([newLat, newLng]); marker.openPopup(); };"
                + "</script></body></html>")
        page = {
            AddressScreen(address.orEmpty(), selectedLatitude, selectedLongitude, mapHtml,
                onBack = back, onGps = { fetchLocationFromGps(true) },
                onSelect = { label, lat, lng ->
                    selectedLatitude = lat
                    selectedLongitude = lng
                    address = label ?: String.format(Locale.getDefault(), "%.5f, %.5f", lat, lng)
                    if (label == null) Thread {
                        val name = LocationHelper.reverseGeocode(this, lat, lng)
                        runOnUiThread {
                            if (selectedLatitude == lat && selectedLongitude == lng && !name.isNullOrBlank()) address = name
                        }
                    }.start()
                },
                onSearch = { query, result ->
                    Thread {
                        val match = runCatching { Geocoder(this, Locale("vi", "VN")).getFromLocationName(query, 1)?.firstOrNull() }.getOrNull()
                        runOnUiThread { result(match) }
                    }.start()
                },
                onConfirm = { toast("Đã chọn địa chỉ giao hàng: $address"); back() })
        }
    }



    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = intent.getStringExtra("extra_target_screen")
        val id = intent.getStringExtra("extra_order_id")?.toLongOrNull()
        if (signedIn && target == "ORDER_DETAIL" && id != null) {
            pendingOrderIdFromNotification = id
            currentShippingInfo = null
            show(Screen.ORDER)
        } else if (signedIn && target == "NOTIFICATIONS") show(Screen.NOTIFICATIONS)
        else ZaloPayHelper.getInstance().handleDeepLink(intent, null)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F20: Màn danh sách thông báo – real data + markAsRead + deep-link
    // ─────────────────────────────────────────────────────────────────────────
    private fun notifications() {
        val inbox = NotificationRepository.getInstance()
        var entries by mutableStateOf(emptyList<NotificationDto>())
        val read = mutableStateListOf<Long>()
        var loading by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        fun refresh() {
            if (loading) return
            loading = true
            error = null
            inbox.getNotifications(object : NotificationCallback<MutableList<NotificationDto>> {
                override fun onSuccess(list: MutableList<NotificationDto>) { entries = list; loading = false }
                override fun onError(msg: String?) { error = msg ?: "Không thể tải thông báo"; loading = false }
            })
        }
        refresh()
        page = {
            ScreenColumn("Thông báo") {
                TextButton(enabled = !loading, onClick = ::refresh) { Text("Làm mới") }
                if (loading) LinearProgressIndicator()
                error?.let { Text(it) }
                if (!loading && error == null && entries.isEmpty()) Text("Bạn chưa có thông báo")
                entries.forEach { n ->
                    val unread = n.isRead == false && n.id !in read
                    Card(onClick = {
                        if (unread && n.id != null) {
                            inbox.markAsRead(n.id, null)
                            read.add(n.id)
                        }
                        val id = Regex("""(?:đơn|order)[^\d]*(\d+)""", RegexOption.IGNORE_CASE)
                            .find(n.content.orEmpty())?.groupValues?.get(1)?.toLongOrNull()
                        if (id != null) {
                            pendingOrderIdFromNotification = id
                            currentShippingInfo = null
                            show(Screen.ORDER)
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text((if (unread) "● " else "") + (n.title ?: "Thông báo"), style = MaterialTheme.typography.titleMedium)
                            Text(n.content.orEmpty())
                            Text(n.dateTime.orEmpty().replace("T", " ").take(16), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }



    // ─────────────────────────────────────────────────────────────────────────
    // F08: PROFILE – Màn hồ sơ hiển thị dữ liệu thật & đăng xuất
    // ─────────────────────────────────────────────────────────────────────────
    private fun profile() {
        val session = TokenManager.getInstance()
        var name by mutableStateOf(session.userName.orEmpty())
        var phone by mutableStateOf(session.userPhone.orEmpty())
        var role by mutableStateOf(session.userRole.orEmpty())
        AuthRepository.getInstance().fetchUserInfo(object : AuthCallback {
            override fun onSuccess(info: UserInfoDto) {
                info.name?.takeIf { it.isNotBlank() }?.let { name = it }
                info.phoneNumber?.takeIf { it.isNotBlank() }?.let { phone = it }
                info.role?.let { role = it }
            }
            override fun onError(errorMessage: String?) { toast(errorMessage) }
        })
        page = {
            ScreenColumn("Tài khoản") {
                AccountSummary(name, phone, role)
                OutlinedButton(onClick = { show(Screen.MAP) }) { Text("Địa chỉ giao hàng") }
                OutlinedButton(onClick = { show(Screen.ORDERS) }) { Text("Đơn hàng của tôi") }
                OutlinedButton(onClick = { show(Screen.NOTIFICATIONS) }) { Text("Thông báo") }
                Button(onClick = {
                    AuthRepository.getInstance().logout(AuthRepository.SimpleCallback {
                        cart.clear()
                        currentShippingInfo = null
                        pendingCreatedOrderId = null
                        signedIn = false
                        applyRoleNavigation("User")
                        toast("Đã đăng xuất thành công")
                        show(Screen.AUTH)
                    })
                }) { Text("Đăng xuất") }
            }
        }
    }

    private fun profileDetail() {
        val session = TokenManager.getInstance()
        page = {
            ScreenColumn("Tài khoản của tôi", { show(Screen.PROFILE) }) {
                AccountSummary(session.userName.orEmpty(), session.userPhone.orEmpty(), session.userRole.orEmpty())
                Text("Quản lý tài khoản", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { show(Screen.MAP) }) { Text("Địa chỉ giao hàng") }
                TextButton(onClick = { show(Screen.NOTIFICATIONS) }) { Text("Thông báo") }
            }
        }
    }

    private fun rating() {
        val info = currentShippingInfo ?: return show(Screen.ORDERS)
        page = {
            var stars by rememberSaveable { mutableIntStateOf(5) }
            var comment by rememberSaveable { mutableStateOf("") }
            var sending by remember { mutableStateOf(false) }
            ScreenColumn("Đánh giá đơn hàng", { show(Screen.ORDER) }) {
                Text(info.restaurant?.name.orEmpty())
                Text(info.shippingInfoDetails.orEmpty().joinToString { it.foodItem?.foodName.orEmpty() })
                Text("Bạn thấy món ăn và dịch vụ thế nào?")
                Row {
                    (1..5).forEach { score ->
                        IconToggleButton(checked = score <= stars, enabled = !sending, onCheckedChange = { stars = score }) {
                            Text(if (score <= stars) "★" else "☆", modifier = Modifier.semantics { contentDescription = "$score sao" })
                        }
                    }
                }
                Text(listOf("Rất tệ", "Chưa hài lòng", "Bình thường", "Hài lòng", "Tuyệt vời!")[stars - 1])
                OutlinedTextField(comment, { comment = it }, enabled = !sending, label = { Text("Nhận xét") })
                Button(enabled = !sending, onClick = {
                    val id = info?.id
                    if (id != null) {
                        sending = true
                        OrderRepository.getInstance().rateOrder(id, stars, comment.trim(), object : OrderRepository.SimpleCallback {
                            override fun onSuccess() {
                                toast("Cảm ơn bạn đã đánh giá $stars sao!")
                                if (screen == Screen.RATING && currentShippingInfo === info) {
                                    currentShippingInfo = null
                                    show(Screen.ORDERS)
                                }
                            }
                            override fun onError(msg: String?) { sending = false; toast(msg) }
                        })
                    }
                }) { Text("Gửi đánh giá") }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Data models
    // ─────────────────────────────────────────────────────────────────────────
    private data class Food(
        val id: String,
        val restaurantId: Long,
        val name: String,
        val restaurant: String,
        val description: String,
        val price: Double,
        val imageUrl: String?,
        val available: Boolean,
        val sold: Int,
    )

    private data class Line(val food: Food, val quantity: Int)
}
