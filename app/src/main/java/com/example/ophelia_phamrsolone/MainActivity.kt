package com.example.ophelia_phamrsolone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ophelia_phamrsolone.api.ErrorInterceptor
import com.example.ophelia_phamrsolone.api.HouseDto
import com.example.ophelia_phamrsolone.api.TokenManager
import com.example.ophelia_phamrsolone.api.dto.NotificationDto
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto
import com.example.ophelia_phamrsolone.repository.AuthRepository
import com.example.ophelia_phamrsolone.repository.AuthRepository.AuthCallback
import com.example.ophelia_phamrsolone.repository.NotificationRepository
import com.example.ophelia_phamrsolone.repository.ApiCalls
import com.example.ophelia_phamrsolone.service.OrderNotifier
import com.example.ophelia_phamrsolone.ui.*
import com.example.ophelia_phamrsolone.util.LocationHelper
import com.example.ophelia_phamrsolone.util.LocationHelper.LocationResultCallback
import java.util.Locale

/**
 * RoomCy - tìm phòng trọ và đặt lịch xem phòng.
 * Khách thuê: tìm phòng, xem chi tiết, lưu phòng, đặt lịch, theo dõi lịch hẹn, đánh giá.
 * Chủ trọ (role Owner): quản lý nhà trọ và phòng, mở khung giờ, xử lý lịch hẹn, nhập mã gặp mặt.
 */
class MainActivity : ComponentActivity() {

    private enum class Screen {
        AUTH, REGISTER, SEARCH, ROOM, APPTS, APPT, FAVORITES, NOTIFICATIONS, PROFILE, PICK_POINT,
        DASH, MY_ROOMS, HOUSE_FORM, ROOM_FORM, SLOTS,
    }

    /** Một màn trong ngăn xếp điều hướng, kèm tham số. */
    private data class Route(val screen: Screen, val id: Long? = null, val house: HouseDto? = null, val status: String? = null)

    private var stack by mutableStateOf(listOf(Route(Screen.AUTH)))
    private val route get() = stack.last()
    private var signedIn by mutableStateOf(false)
    private var landlord by mutableStateOf(false)
    private var userName by mutableStateOf("")
    private var point by mutableStateOf<SearchPoint?>(null)
    private var gps by mutableStateOf<Pair<Double, Double>?>(null)
    private var started = false
    private var askedNotificationPermission = false
    private val notifier by lazy { OrderNotifier(this) }

    private var onImage: ((ByteArray, String) -> Unit)? = null
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val cb = onImage ?: return@registerForActivityResult
        onImage = null
        if (uri == null) return@registerForActivityResult
        val mime = contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        when {
            bytes == null -> toast("Không đọc được ảnh")
            bytes.size > 5 * 1024 * 1024 -> toast("Ảnh quá lớn (tối đa 5 MB)")
            else -> cb(bytes, mime)
        }
    }

    private companion object {
        const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1901
        val APPT_IN_TEXT = Regex("""Lịch hẹn #(\d+)""")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TokenManager.init(this)
        ErrorInterceptor.setOnSessionExpiredListener {
            updateSession(false)
            toast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.")
            reset(Screen.AUTH)
        }
        setContent { CrypterTheme { App() } }

        if (TokenManager.getInstance().refreshToken != null) {
            val session = TokenManager.getInstance()
            userName = session.userName.orEmpty()
            landlord = session.userRole.equals("Owner", true)
            updateSession(true)
            reset(home())
            AuthRepository.getInstance().fetchUserInfo(object : AuthCallback {
                override fun onSuccess(info: UserInfoDto) = applyUser(info, resetHome = false)
                override fun onError(message: String?) { toast(message) }
            })
        } else TokenManager.getInstance().clear()
        if (LocationHelper.hasLocationPermission(this)) locate(false)
        handleIntent(intent)
    }

    @Composable
    private fun App() {
        BackHandler(enabled = stack.size > 1) { back() }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Surface(Modifier.widthIn(max = 760.dp).fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    key(stack.size, route) { Page(route) }
                }
            }
            if (signedIn && route.screen != Screen.AUTH && route.screen != Screen.REGISTER) BottomBar()
        }
    }

    /** Một tab trên thanh điều hướng dưới cùng: màn hình đích, chữ hiển thị và icon. */
    private data class NavTab(val screen: Screen, val label: String, val icon: Int)

    /** Tab của chủ trọ: quản lý lịch hẹn và phòng của mình. */
    private val landlordTabs = listOf(
        NavTab(Screen.DASH, "Tổng quan", R.drawable.ic_nav_dashboard),
        NavTab(Screen.APPTS, "Lịch hẹn", R.drawable.ic_nav_calendar),
        NavTab(Screen.MY_ROOMS, "Phòng", R.drawable.ic_nav_home),
        NavTab(Screen.NOTIFICATIONS, "Thông báo", R.drawable.ic_nav_notifications),
        NavTab(Screen.PROFILE, "Tôi", R.drawable.ic_nav_person),
    )

    /** Tab của người thuê: tìm phòng, đặt lịch xem và lưu phòng yêu thích. */
    private val tenantTabs = listOf(
        NavTab(Screen.SEARCH, "Tìm phòng", R.drawable.ic_nav_search),
        NavTab(Screen.APPTS, "Lịch hẹn", R.drawable.ic_nav_calendar),
        NavTab(Screen.FAVORITES, "Đã lưu", R.drawable.ic_nav_favorite),
        NavTab(Screen.NOTIFICATIONS, "Thông báo", R.drawable.ic_nav_notifications),
        NavTab(Screen.PROFILE, "Tôi", R.drawable.ic_nav_person),
    )

    /**
     * Thanh điều hướng dưới cùng, nền xanh lam của RoomCy.
     * Tab đang mở: icon xanh trên ô trắng và hiện chữ. Tab khác: icon trắng mờ, ẩn chữ cho gọn.
     */
    @Composable
    private fun BottomBar() {
        val tabs = if (landlord) landlordTabs else tenantTabs
        val current = stack.first().screen   // màn hình gốc của tab đang mở
        val colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.onPrimary,
            indicatorColor = MaterialTheme.colorScheme.onPrimary,
            unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
            unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
        )
        NavigationBar(containerColor = MaterialTheme.colorScheme.primary, windowInsets = WindowInsets(0, 0, 0, 0)) {
            tabs.forEach { tab ->
                NavigationBarItem(
                    selected = current == tab.screen,
                    onClick = { reset(tab.screen) },
                    icon = { Icon(androidx.compose.ui.res.painterResource(tab.icon), contentDescription = tab.label, Modifier.size(24.dp)) },
                    label = { Text(tab.label) },
                    alwaysShowLabel = false,
                    colors = colors,
                )
            }
        }
    }

    @Composable
    private fun Page(r: Route) {
        when (r.screen) {
            Screen.AUTH -> AuthPage()
            Screen.REGISTER -> RegisterPage()
            Screen.SEARCH -> SearchRoomsScreen(
                point, onUseGps = { locate(true) }, onPickPoint = { push(Route(Screen.PICK_POINT)) },
                onClearPoint = { point = null }, onOpen = { push(Route(Screen.ROOM, it)) },
            )
            Screen.ROOM -> RoomDetailScreen(
                r.id!!, landlord, onBack = ::back,
                onBooked = { reset(Screen.APPTS); push(Route(Screen.APPT, it)) },
                onEdit = { push(Route(Screen.ROOM_FORM, it)) }, onSlots = { push(Route(Screen.SLOTS, it)) }, toast = ::toast,
            )
            Screen.APPTS -> AppointmentsScreen(landlord, r.status) { push(Route(Screen.APPT, it)) }
            Screen.APPT -> AppointmentDetailScreen(r.id!!, landlord, onBack = ::back, onOpenRoom = { push(Route(Screen.ROOM, it)) }, toast = ::toast)
            Screen.FAVORITES -> FavoritesScreen(onOpen = { push(Route(Screen.ROOM, it)) }, toast = ::toast)
            Screen.NOTIFICATIONS -> NotificationsPage()
            Screen.PROFILE -> ProfilePage()
            Screen.PICK_POINT -> PickPointPage()
            Screen.DASH -> LandlordDashboardScreen(
                userName, onOpenAppointment = { push(Route(Screen.APPT, it)) },
                onPending = { reset(Screen.APPTS, status = "Pending") }, onRooms = { reset(Screen.MY_ROOMS) },
            )
            Screen.MY_ROOMS -> MyRoomsScreen(
                onNewHouse = { push(Route(Screen.HOUSE_FORM)) }, onEditHouse = { push(Route(Screen.HOUSE_FORM, house = it)) },
                onNewRoom = { push(Route(Screen.ROOM_FORM)) }, onOpenRoom = { push(Route(Screen.ROOM, it)) },
                onEditRoom = { push(Route(Screen.ROOM_FORM, it)) }, onSlots = { push(Route(Screen.SLOTS, it)) }, toast = ::toast,
            )
            Screen.HOUSE_FORM -> HouseFormScreen(
                r.house, gps, onUseGps = { locate(true) }, onBack = ::back, onSaved = { reset(Screen.MY_ROOMS) }, toast = ::toast,
            )
            Screen.ROOM_FORM -> RoomFormScreen(
                r.id, onBack = ::back,
                onSaved = { id -> if (r.id == null) { reset(Screen.MY_ROOMS); push(Route(Screen.SLOTS, id)) } else back() },
                pickImage = { cb -> onImage = cb; pickImage.launch("image/*") }, toast = ::toast,
            )
            Screen.SLOTS -> SlotsScreen(r.id!!, onBack = ::back, onOpenAppointment = { push(Route(Screen.APPT, it)) }, toast = ::toast)
        }
    }

    // ─────────────────────────────────────────── điều hướng

    private fun home() = if (landlord) Screen.DASH else Screen.SEARCH

    private fun push(r: Route) {
        if (!signedIn && r.screen !in setOf(Screen.AUTH, Screen.REGISTER)) { reset(Screen.AUTH); return }
        stack = stack + r
    }

    private fun reset(s: Screen, status: String? = null) {
        stack = listOf(Route(s, status = status))
    }

    private fun back() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    private fun toast(s: String?) {
        if (!s.isNullOrBlank()) Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    }

    // ─────────────────────────────────────────── đăng nhập / đăng ký

    private fun updateSession(value: Boolean) {
        signedIn = value
        if (!value) { landlord = false; userName = "" }
        updateNotifier()
    }

    private fun applyUser(info: UserInfoDto, resetHome: Boolean = true) {
        val wasLandlord = landlord
        landlord = info.role.equals("Owner", true)
        userName = info.name.orEmpty()
        updateSession(true)
        if (resetHome || wasLandlord != landlord) reset(home())
    }

    private var accountEmail = ""

    private fun authCallback(done: (String?) -> Unit, welcome: String) = object : AuthCallback {
        override fun onSuccess(info: UserInfoDto) { done(null); applyUser(info); toast(welcome) }
        override fun onError(message: String?) { done(message ?: "Không thể xác thực tài khoản. Vui lòng thử lại.") }
    }

    @Composable
    private fun AuthPage() {
        AuthScreen(
            initialEmail = accountEmail,
            onLogin = { email, password, done ->
                AuthRepository.getInstance().login(email, password, authCallback(done, "Đăng nhập thành công"))
            },
            onRegister = { accountEmail = it; stack = listOf(Route(Screen.AUTH), Route(Screen.REGISTER)) },
        )
    }

    @Composable
    private fun RegisterPage() {
        RegisterScreen(
            initialEmail = accountEmail,
            onBack = { accountEmail = it; back() },
            onRegister = { name, phone, role, email, password, done ->
                AuthRepository.getInstance().register(email, password, name, phone, role, authCallback(done, "Tạo tài khoản thành công"))
            },
        )
    }

    @Composable
    private fun ProfilePage() {
        val session = TokenManager.getInstance()
        ScreenColumn("Tài khoản") {
            AccountSummary(userName.ifBlank { session.userName.orEmpty() }, session.userPhone.orEmpty(), if (landlord) "Owner" else "User")
            if (landlord) {
                OutlinedButton(onClick = { reset(Screen.MY_ROOMS) }, modifier = Modifier.fillMaxWidth()) { Text("Nhà trọ và phòng") }
                OutlinedButton(onClick = { reset(Screen.APPTS) }, modifier = Modifier.fillMaxWidth()) { Text("Lịch hẹn của khách") }
            } else {
                OutlinedButton(onClick = { reset(Screen.APPTS) }, modifier = Modifier.fillMaxWidth()) { Text("Lịch hẹn của tôi") }
                OutlinedButton(onClick = { reset(Screen.FAVORITES) }, modifier = Modifier.fillMaxWidth()) { Text("Phòng đã lưu") }
            }
            Button(onClick = {
                AuthRepository.getInstance().logout {
                    updateSession(false)
                    toast("Đã đăng xuất")
                    reset(Screen.AUTH)
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Đăng xuất") }
        }
    }

    // ─────────────────────────────────────────── UC03: thông báo

    @Composable
    private fun NotificationsPage() {
        var entries by remember { mutableStateOf(emptyList<NotificationDto>()) }
        val read = remember { mutableStateListOf<Long>() }
        var loading by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        fun refresh() {
            if (loading) return
            loading = true; error = null
            NotificationRepository.getNotifications(object : ApiCalls.ResultCallback<List<NotificationDto>> {
                override fun onSuccess(list: List<NotificationDto>) { entries = list; loading = false }
                override fun onError(message: String?) { error = message ?: "Không thể tải thông báo"; loading = false }
            })
        }
        LaunchedEffect(Unit) { refresh() }
        ScreenColumn("Thông báo") {
            LoadState(loading, error, ::refresh)
            if (!loading && error == null && entries.isEmpty()) Text("Bạn chưa có thông báo")
            entries.forEach { n ->
                val unread = n.isRead == false && n.id !in read
                Card(onClick = {
                    if (unread && n.id != null) {
                        NotificationRepository.markAsRead(n.id, object : ApiCalls.ActionCallback {
                            override fun onSuccess() {}
                            override fun onError(message: String?) {}
                        })
                        read.add(n.id)
                    }
                    APPT_IN_TEXT.find(n.content.orEmpty())?.groupValues?.get(1)?.toLongOrNull()?.let { push(Route(Screen.APPT, it)) }
                }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text((if (unread) "● " else "") + (n.title ?: "Thông báo"), style = MaterialTheme.typography.titleMedium)
                        Text(n.content.orEmpty().replace(APPT_IN_TEXT, "").trimEnd(' ', '(', ')'))
                        Text(n.dateTime.orEmpty().replace("T", " ").take(16), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (!signedIn || intent == null) return
        val id = intent.getStringExtra(OrderNotifier.EXTRA_ORDER_ID)?.toLongOrNull()
        when (intent.getStringExtra("extra_target_screen")) {
            "APPOINTMENT" -> if (id != null) { reset(Screen.APPTS); push(Route(Screen.APPT, id)) }
            "NOTIFICATIONS" -> reset(Screen.NOTIFICATIONS)
        }
    }

    override fun onStart() { super.onStart(); started = true; updateNotifier() }

    override fun onStop() { started = false; updateNotifier(); super.onStop() }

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

    // ─────────────────────────────────────────── UC05: vị trí

    /** Lấy GPS; dùng làm điểm tìm phòng (khách) và vị trí nhà trọ (chủ trọ). */
    private fun locate(showToast: Boolean) {
        if (!LocationHelper.hasLocationPermission(this)) {
            if (showToast) LocationHelper.requestLocationPermission(this)
            return
        }
        LocationHelper.fetchCurrentLocation(this, object : LocationResultCallback {
            override fun onLocationFound(address: String?, latitude: Double, longitude: Double) {
                gps = latitude to longitude
                if (showToast || point == null) point = SearchPoint(latitude, longitude, address?.takeIf { it.isNotBlank() } ?: "Vị trí của tôi")
            }
            override fun onError(errorMessage: String?) { if (showToast) toast(errorMessage) }
        })
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST_CODE) {
            if (LocationHelper.hasLocationPermission(this)) locate(true) else toast("Cần quyền vị trí để tìm phòng gần bạn")
        }
    }

    /** Chọn một điểm trên bản đồ (ví dụ trường học) để tìm phòng quanh đó. */
    @Composable
    private fun PickPointPage() {
        val start = point ?: SearchPoint(10.8700, 106.8031, "ĐH Công nghệ Thông tin")
        var picked by remember { mutableStateOf(start) }
        AddressScreen(
            picked.label, picked.lat, picked.lng, pickPointHtml(start.lat, start.lng),
            title = "Tìm phòng quanh điểm",
            presets = listOf(
                Triple("ĐH Công nghệ Thông tin, Thủ Đức", 10.8700, 106.8031),
                Triple("ĐH Bách khoa, Q.10", 10.7721, 106.6579),
                Triple("ĐH Khoa học Tự nhiên, Q.5", 10.7626, 106.6823),
            ),
            confirmLabel = "Tìm quanh điểm này",
            onBack = ::back, onGps = { locate(true); back() },
            onSelect = { label, lat, lng ->
                picked = SearchPoint(lat, lng, label ?: String.format(Locale.getDefault(), "%.5f, %.5f", lat, lng))
                if (label == null) Thread {
                    val name = LocationHelper.reverseGeocode(this, lat, lng)
                    runOnUiThread { if (picked.lat == lat && !name.isNullOrBlank()) picked = picked.copy(label = name) }
                }.start()
            },
            onSearch = { query, result ->
                Thread {
                    val match = runCatching { Geocoder(this, Locale("vi", "VN")).getFromLocationName(query, 1)?.firstOrNull() }.getOrNull()
                    runOnUiThread { result(match) }
                }.start()
            },
            onConfirm = { point = picked; back() },
        )
    }

    private fun pickPointHtml(lat: Double, lng: Double) = ("<!DOCTYPE html><html><head>"
        + "<meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'/>"
        + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
        + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
        + "<style>body{margin:0;padding:0} #map{width:100%;height:100vh}</style>"
        + "</head><body><div id='map'></div><script>"
        + "var map = L.map('map').setView([$lat, $lng], 15);"
        + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {maxZoom: 19}).addTo(map);"
        + "var marker = L.marker([$lat, $lng], {draggable: true}).addTo(map);"
        + "marker.on('dragend', function(){ var p = marker.getLatLng(); AndroidMapBridge.onLocationSelected(p.lat, p.lng); });"
        + "map.on('click', function(e){ marker.setLatLng(e.latlng); AndroidMapBridge.onLocationSelected(e.latlng.lat, e.latlng.lng); });"
        + "window.updateMarker = function(a, b){ map.setView([a, b], 15); marker.setLatLng([a, b]); };"
        + "</script></body></html>")
}
