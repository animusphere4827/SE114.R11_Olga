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
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
        // Vẽ tràn viền trên mọi bản Android để Compose nhận được vùng bàn phím (isImeVisible, imePadding).
        enableEdgeToEdge()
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

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun App() {
        BackHandler(enabled = stack.size > 1) { back() }
        // Ẩn thanh điều hướng khi bàn phím mở để form còn đủ chỗ hiển thị ô nhập và nút Lưu.
        val showBar = signedIn && route.screen != Screen.AUTH && route.screen != Screen.REGISTER &&
            !WindowInsets.isImeVisible
        // Chỉ chừa khoảng cho thanh trạng thái phía trên. Phía dưới để thanh điều hướng kéo nền xanh sát mép màn hình;
        // khi không có thanh điều hướng thì nội dung tự chừa chỗ cho vạch vuốt của hệ thống.
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .imePadding()
        ) {
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .then(if (showBar) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars)),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(Modifier.widthIn(max = 760.dp).fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    key(stack.size, route) { Page(route) }
                }
            }
            if (showBar) BottomBar()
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
        // windowInsets = navigationBars: nền xanh phủ xuống tận đáy, icon vẫn nằm trên vạch vuốt của hệ thống
        NavigationBar(containerColor = MaterialTheme.colorScheme.primary, windowInsets = WindowInsets.navigationBars) {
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
            Screen.APPTS -> AppointmentsScreen(landlord, r.status, onFindRoom = { reset(Screen.SEARCH) }) { push(Route(Screen.APPT, it)) }
            Screen.APPT -> AppointmentDetailScreen(r.id!!, landlord, onBack = ::back, onOpenRoom = { push(Route(Screen.ROOM, it)) }, toast = ::toast)
            Screen.FAVORITES -> FavoritesScreen(onOpen = { push(Route(Screen.ROOM, it)) }, toast = ::toast, onFindRoom = { reset(Screen.SEARCH) })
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
        val name = userName.ifBlank { session.userName.orEmpty() }.ifBlank { "Người dùng RoomCy" }
        var askLogout by remember { mutableStateOf(false) }
        ScreenColumn(
            "Tài khoản",
            // Đầu trang: ảnh đại diện chữ cái đầu + tên + vai trò + số điện thoại
            header = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InitialAvatar(name)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text((if (landlord) "Chủ trọ" else "Người thuê") + session.userPhone?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            },
        ) {
            SectionCard(if (landlord) "Quản lý cho thuê" else "Hoạt động của tôi") {
                if (landlord) {
                    MenuRow(R.drawable.ic_nav_dashboard, "Tổng quan", "Lịch chờ xác nhận và lịch hôm nay") { reset(Screen.DASH) }
                    MenuRow(R.drawable.ic_nav_home, "Nhà trọ và phòng", "Đăng phòng, sửa thông tin, mở khung giờ") { reset(Screen.MY_ROOMS) }
                    MenuRow(R.drawable.ic_nav_calendar, "Lịch hẹn của khách", "Xác nhận hoặc từ chối lịch xem") { reset(Screen.APPTS) }
                } else {
                    MenuRow(R.drawable.ic_nav_calendar, "Lịch hẹn của tôi", "Các buổi xem phòng đã đặt") { reset(Screen.APPTS) }
                    MenuRow(R.drawable.ic_nav_favorite, "Phòng đã lưu", "Phòng bạn muốn xem lại") { reset(Screen.FAVORITES) }
                    MenuRow(R.drawable.ic_nav_search, "Tìm phòng", "Tìm theo khu vực, giá, loại phòng") { reset(Screen.SEARCH) }
                }
                MenuRow(R.drawable.ic_nav_notifications, "Thông báo", "Cập nhật về lịch hẹn") { reset(Screen.NOTIFICATIONS) }
            }
            SectionCard("Cách RoomCy hoạt động") {
                Text(
                    if (landlord) "1. Đăng phòng và mở khung giờ cho xem.\n2. Xác nhận lịch khách đặt.\n3. Khi gặp khách, nhập mã 4 số khách đưa để hoàn tất buổi xem."
                    else "1. Tìm phòng và chọn khung giờ trống.\n2. Chờ chủ trọ xác nhận, khi đó số nhà và số điện thoại sẽ hiện ra.\n3. Đến xem và đưa mã gặp mặt 4 số cho chủ trọ.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            OutlinedButton(onClick = { askLogout = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Đăng xuất") }
        }
        // Hỏi lại trước khi đăng xuất, tránh bấm nhầm
        if (askLogout) AlertDialog(
            onDismissRequest = { askLogout = false },
            title = { Text("Đăng xuất khỏi RoomCy?") },
            text = { Text("Bạn sẽ cần nhập lại email và mật khẩu để đăng nhập.") },
            confirmButton = {
                TextButton(onClick = {
                    askLogout = false
                    AuthRepository.getInstance().logout {
                        updateSession(false)
                        toast("Đã đăng xuất")
                        reset(Screen.AUTH)
                    }
                }) { Text("Đăng xuất") }
            },
            dismissButton = { TextButton(onClick = { askLogout = false }) { Text("Ở lại") } },
        )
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
        val unreadCount = entries.count { it.isRead == false && it.id !in read }
        ScreenColumn("Thông báo", subtitle = if (unreadCount > 0) "Bạn có $unreadCount thông báo chưa đọc" else "Cập nhật mới nhất về lịch hẹn của bạn") {
            when {
                loading && entries.isEmpty() -> LinearProgressIndicator(Modifier.fillMaxWidth())
                error != null -> ErrorState(error ?: "", ::refresh)
                entries.isEmpty() -> EmptyState(R.drawable.ic_nav_notifications, "Chưa có thông báo",
                    "Khi lịch hẹn được xác nhận, từ chối hay sắp đến giờ, bạn sẽ nhận thông báo ở đây.")
            }
            entries.forEach { n ->
                val unread = n.isRead == false && n.id !in read
                // Chưa đọc: nền xanh nhạt + chữ đậm. Đã đọc: nền trắng.
                OutlinedCard(onClick = {
                    if (unread && n.id != null) {
                        NotificationRepository.markAsRead(n.id, object : ApiCalls.ActionCallback {
                            override fun onSuccess() {}
                            override fun onError(message: String?) {}
                        })
                        read.add(n.id)
                    }
                    APPT_IN_TEXT.find(n.content.orEmpty())?.groupValues?.get(1)?.toLongOrNull()?.let { push(Route(Screen.APPT, it)) }
                }, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(containerColor = if (unread) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center) {
                            UiIcon(R.drawable.ic_nav_notifications, null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(n.title ?: "Thông báo", style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (unread) androidx.compose.ui.text.font.FontWeight.Bold else null)
                            Text(n.content.orEmpty().replace(APPT_IN_TEXT, "").trimEnd(' ', '(', ')'), style = MaterialTheme.typography.bodyMedium)
                            Text(n.dateTime.orEmpty().replace("T", " ").take(16), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
        + "<style>html,body{height:100%;margin:0;padding:0} #map{position:absolute;top:0;right:0;bottom:0;left:0}</style>"
        + "</head><body><div id='map'></div><script>"
        + "var map = L.map('map').setView([$lat, $lng], 15);window.addEventListener('resize',function(){map.invalidateSize()});"
        + "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap'}).addTo(map);"
        + "var marker = L.marker([$lat, $lng], {draggable: true}).addTo(map);"
        + "marker.on('dragend', function(){ var p = marker.getLatLng(); AndroidMapBridge.onLocationSelected(p.lat, p.lng); });"
        + "map.on('click', function(e){ marker.setLatLng(e.latlng); AndroidMapBridge.onLocationSelected(e.latlng.lat, e.latlng.lng); });"
        + "window.updateMarker = function(a, b){ map.setView([a, b], 15); marker.setLatLng([a, b]); };"
        + "</script></body></html>")
}
