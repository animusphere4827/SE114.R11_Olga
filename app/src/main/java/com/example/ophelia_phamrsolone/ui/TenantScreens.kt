package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import com.example.ophelia_phamrsolone.R
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ophelia_phamrsolone.api.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Điểm tìm quanh đó (vị trí hiện tại hoặc điểm chọn trên bản đồ). */
data class SearchPoint(val lat: Double, val lng: Double, val label: String)

// ───────────────────────────────────────────── UC04/UC05: tìm phòng

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun SearchRoomsScreen(
    point: SearchPoint?,
    onUseGps: () -> Unit,
    onPickPoint: () -> Unit,
    onClearPoint: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var keyword by rememberSaveable { mutableStateOf("") }
    var minPrice by rememberSaveable { mutableStateOf("") }
    var maxPrice by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var typeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var sort by rememberSaveable { mutableStateOf("new") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var types by remember { mutableStateOf(emptyList<RoomTypeDto>()) }
    val items = remember { mutableStateListOf<RoomCardDto>() }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var request by remember { mutableIntStateOf(0) }

    fun load(reset: Boolean) {
        val next = if (reset) 0 else page + 1
        val id = ++request
        val q = buildMap {
            put("sort", if (sort == "distance" && point == null) "new" else sort)
            put("pageNumber", "$next"); put("pageSize", "20")
            keyword.trim().takeIf { it.isNotEmpty() }?.let { put("q", it) }
            minPrice.toLongOrNull()?.let { put("minPrice", "$it") }
            maxPrice.toLongOrNull()?.let { put("maxPrice", "$it") }
            district.trim().takeIf { it.isNotEmpty() }?.let { put("district", it) }
            typeId?.let { put("roomTypeId", "$it") }
            point?.let { put("lat", "${it.lat}"); put("lng", "${it.lng}") }
        }
        loading = true; error = null
        scope.launch {
            val r = api { search(q) }
            if (id != request) return@launch
            loading = false
            r.onSuccess {
                if (reset) items.clear()
                items.addAll(it.items); total = it.totalCount; page = next
            }.onFailure { error = it.message }
        }
    }
    LaunchedEffect(Unit) { api { roomTypes() }.onSuccess { types = it } }
    LaunchedEffect(sort, typeId, point) { load(true) }
    // Gõ tới đâu lọc tới đó: chờ 400 ms sau lần gõ cuối rồi mới gọi server, tránh gọi sau từng ký tự
    LaunchedEffect(Unit) {
        snapshotFlow { keyword.trim() }.distinctUntilChanged().drop(1).collectLatest { delay(400); load(true) }
    }

    // Số bộ lọc đang bật, hiện trên nút Bộ lọc để người dùng biết danh sách đang bị lọc
    val activeFilters = listOf(minPrice.isNotEmpty(), maxPrice.isNotEmpty(), district.isNotBlank(), typeId != null).count { it }
    fun clearFilters() { minPrice = ""; maxPrice = ""; district = ""; typeId = null; load(true) }

    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.xl)) {

        // 1. Dải màu đầu trang: logo + lời giới thiệu
        Column(
            Modifier.fillMaxWidth()
                .background(HeaderBrush)
                .padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            RoomCyBrand(onDark = true)
            Text("Tìm phòng trọ, hẹn xem trực tiếp, không cần đặt cọc", style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f))
        }

        // 2. Ô tìm kiếm nổi lên trên dải màu: khu vực + từ khóa + bộ lọc
        Card(
            Modifier.padding(horizontal = Space.lg).offset(y = (-32).dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = c.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Row(Modifier.padding(start = Space.md, end = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                // Bấm vào khu vực để chọn điểm trên bản đồ
                TextButton(onClick = onPickPoint, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    UiIcon(R.drawable.ic_ui_location, null, size = 18.dp, tint = c.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(point?.label?.substringBefore(",")?.take(14) ?: "Khu vực", maxLines = 1,
                        style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                }
                VerticalDivider(Modifier.height(24.dp).padding(horizontal = Space.sm), color = c.outlineVariant)
                TextField(
                    keyword, { keyword = it }, Modifier.weight(1f), singleLine = true,
                    placeholder = { Text("Tìm tên đường, tiện ích", maxLines = 1) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { load(true) }),
                )
                IconButton(onClick = { showFilters = true }) {
                    BadgedBox(badge = { if (activeFilters > 0) Badge { Text("$activeFilters") } }) {
                        UiIcon(R.drawable.ic_ui_tune, "Bộ lọc", tint = c.primary)
                    }
                }
            }
        }

        Column(Modifier.offset(y = (-16).dp).padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            // 3. Lối tắt cho các việc hay làm nhất
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                QuickAction(R.drawable.ic_ui_my_location, "Quanh đây") { if (point == null) onUseGps() else sort = "distance" }
                QuickAction(R.drawable.ic_ui_map, "Chọn điểm", onPickPoint)
            }

            // 4. Khám phá theo khu vực: bấm để lọc nhanh theo quận
            Text("Khám phá khu vực", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                DISTRICTS.forEachIndexed { i, name ->
                    DistrictCard(name, i, selected = district == name) {
                        district = if (district == name) "" else name
                        load(true)
                    }
                }
            }

            // 5. Danh sách phòng + cách sắp xếp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(when (sort) { "price" -> "Phòng giá tốt"; "distance" -> "Phòng gần bạn"; else -> "Phòng mới đăng" },
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (!loading && error == null) Text("$total phòng", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                FilterChip(sort == "new", { sort = "new" }, { Text("Mới đăng") })
                FilterChip(sort == "price", { sort = "price" }, { Text("Giá thấp") })
                FilterChip(sort == "distance", { if (point == null) onUseGps() else sort = "distance" }, { Text("Gần nhất") })
            }
            when {
                loading && items.isEmpty() -> repeat(3) { RoomCardSkeleton() }
                error != null -> ErrorState(error ?: "", onRetry = { load(true) })
                items.isEmpty() -> EmptyState(
                    R.drawable.ic_ui_search_off, "Không có phòng phù hợp", "Thử đổi từ khóa, khu vực hoặc bỏ bớt bộ lọc.",
                    actionLabel = if (activeFilters > 0) "Xóa bộ lọc" else null, onAction = ::clearFilters,
                )
                else -> {
                    items.forEach { r -> RoomCard(r, onClick = { onOpen(r.id) }) }
                    if (items.size < total) OutlinedButton(enabled = !loading, onClick = { load(false) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (loading) "Đang tải..." else "Xem thêm phòng")
                    }
                }
            }
        }
    }

    // Bộ lọc mở dạng bảng trượt từ dưới lên, không đẩy danh sách xuống
    if (showFilters) ModalBottomSheet(onDismissRequest = { showFilters = false }) {
        Column(Modifier.padding(horizontal = Space.lg).padding(bottom = Space.xl), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Text("Bộ lọc", style = MaterialTheme.typography.titleLarge)
            Text("Giá thuê mỗi tháng (đồng)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                OutlinedTextField(minPrice, { minPrice = it.filter(Char::isDigit) }, Modifier.weight(1f), singleLine = true,
                    label = { Text("Từ") }, placeholder = { Text("1500000") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(maxPrice, { maxPrice = it.filter(Char::isDigit) }, Modifier.weight(1f), singleLine = true,
                    label = { Text("Đến") }, placeholder = { Text("4000000") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            OutlinedTextField(district, { district = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Quận / huyện") }, placeholder = { Text("Ví dụ: Thủ Đức") })
            Text("Loại phòng", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                FilterChip(typeId == null, { typeId = null }, { Text("Tất cả") })
                types.forEach { t -> FilterChip(typeId == t.id, { typeId = t.id }, { Text(t.name) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                OutlinedButton(onClick = { clearFilters(); showFilters = false }, Modifier.weight(1f)) { Text("Xóa bộ lọc") }
                Button(onClick = { load(true); showFilters = false }, Modifier.weight(1f)) { Text("Xem kết quả") }
            }
        }
    }
}

/** Các quận có nhiều phòng trọ sinh viên, hiện ở mục "Khám phá khu vực". */
private val DISTRICTS = listOf("Thủ Đức", "Gò Vấp", "Bình Thạnh", "Quận 5", "Quận 10", "Tân Bình")

/** Một nút lối tắt: icon trong ô tròn xanh nhạt + chữ bên dưới. */
@Composable
private fun QuickAction(icon: Int, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(76.dp).clip(MaterialTheme.shapes.medium).clickable(onClick = onClick).padding(vertical = Space.xs),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            UiIcon(icon, null, size = 24.dp, tint = MaterialTheme.colorScheme.primary)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
    }
}

/** Thẻ khu vực: nền chuyển màu xanh (mỗi thẻ một sắc độ), tên quận chữ trắng. Đang chọn thì có viền. */
@Composable
private fun DistrictCard(name: String, index: Int, selected: Boolean, onClick: () -> Unit) {
    val shades = listOf(Color(0xFF1976D2), Color(0xFF0B8BD9), Color(0xFF1565C0), Color(0xFF0288D1), Color(0xFF0D47A1), Color(0xFF039BE5))
    val base = shades[index % shades.size]
    Box(
        Modifier.size(128.dp, 84.dp).clip(MaterialTheme.shapes.medium)
            .background(Brush.linearGradient(listOf(base, base.copy(alpha = 0.7f))))
            .then(if (selected) Modifier.border(3.dp, RoomCyColors.Teal, MaterialTheme.shapes.medium) else Modifier)
            .clickable(onClick = onClick).padding(Space.md),
    ) {
        UiIcon(R.drawable.ic_ui_location, null, size = 18.dp, tint = Color.White, modifier = Modifier.align(Alignment.TopStart))
        Text(name, Modifier.align(Alignment.BottomStart), color = Color.White, style = MaterialTheme.typography.titleSmall,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        if (selected) Text("Đang lọc", Modifier.align(Alignment.TopEnd), color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

// ───────────────────────────────────────────── UC06/UC07/UC09: chi tiết phòng + đặt lịch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoomDetailScreen(
    roomId: Long,
    isLandlord: Boolean,
    onBack: () -> Unit,
    onBooked: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onSlots: (Long) -> Unit,
    toast: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var room by remember { mutableStateOf<RoomDetailDto?>(null) }
    var reviews by remember { mutableStateOf(emptyList<RoomRatingDto>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var slotId by rememberSaveable { mutableStateOf<Long?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var people by rememberSaveable { mutableIntStateOf(1) }
    var busy by remember { mutableStateOf(false) }

    fun load() {
        loading = true; error = null
        scope.launch {
            api { room(roomId) }.onSuccess { room = it }.onFailure { error = it.message }
            api { ratings(roomId) }.onSuccess { reviews = it }
            loading = false
        }
    }
    LaunchedEffect(roomId) { load() }

    val scroll = rememberScrollState()
    var bookingY by remember { mutableIntStateOf(0) }   // vị trí phần "Đặt lịch xem phòng" để cuộn tới
    fun toggleFavorite(r: RoomDetailDto) = scope.launch {
        val res = if (r.isFavorite) api { removeFavorite(r.id) } else api { addFavorite(r.id) }
        res.onSuccess { room = r.copy(isFavorite = it.isFavorite); toast(if (it.isFavorite) "Đã lưu phòng" else "Đã bỏ lưu") }
            .onFailure { toast(it.message) }
    }
    val current = room
    val canBook = current != null && !current.isMine && !isLandlord

    ScreenColumn("Chi tiết phòng", onBack, scroll = scroll, bottomBar = if (!canBook) null else ({
        // Thanh đáy: Lưu phòng + Đặt lịch xem (cuộn tới phần chọn khung giờ)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            OutlinedButton(onClick = { toggleFavorite(current!!) }) {
                UiIcon(if (current!!.isFavorite) R.drawable.ic_nav_favorite else R.drawable.ic_ui_heart_outline, null, size = 18.dp,
                    tint = if (current.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp)); Text(if (current.isFavorite) "Đã lưu" else "Lưu")
            }
            Button(onClick = { scope.launch { scroll.animateScrollTo(bookingY) } }, enabled = !current!!.isRented, modifier = Modifier.weight(1f)) {
                Text(if (current.isRented) "Phòng đã cho thuê" else "Đặt lịch xem phòng")
            }
        }
    })) {
        LoadState(loading, error, ::load)
        val r = room ?: return@ScreenColumn
        // Ảnh phòng: vuốt ngang, bo góc
        if (r.images.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            r.images.forEach { FoodPhoto(it, r.title, Modifier.size(300.dp, 200.dp).clip(MaterialTheme.shapes.medium)) }
        }

        // Tên, giá, đánh giá và nút lưu phòng
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(r.title, style = MaterialTheme.typography.headlineSmall)
                Text("${vnd(r.price)}/tháng", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                RatingLine(r.ratingAvg, r.ratingCount)
            }
        }

        // Thông tin chính dạng nhãn để đọc lướt
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            FactChip(R.drawable.ic_nav_home, r.roomType)
            FactChip(R.drawable.ic_ui_area, "%.0f m²".format(r.area))
            FactChip(R.drawable.ic_ui_people, "Tối đa ${r.maxPeople} người")
        }

        SectionCard("Chi phí và địa chỉ") {
            InfoRow("Tiền điện", if (r.electricityPrice > 0) "${vnd(r.electricityPrice)}/kWh" else "Theo giá nhà nước")
            InfoRow("Tiền nước", if (r.waterPrice > 0) vnd(r.waterPrice) else "Miễn phí / theo thực tế")
            InfoRow("Địa chỉ", listOfNotNull(r.house.addressDetail, r.house.street, r.house.ward, r.house.district).joinToString(", "))
            r.house.contactPhone?.let { InfoRow("Liên hệ", it) }
            if (r.house.addressDetail == null) Text("Số nhà và số điện thoại hiện sau khi chủ trọ xác nhận lịch hẹn.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PinsMap(listOf(MapPin(r.id, r.house.latitude, r.house.longitude, r.house.name)), r.house.latitude, r.house.longitude,
                Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium)) {}
        }

        if (r.amenities.isNotEmpty() || r.description.isNotBlank()) SectionCard("Mô tả và tiện ích") {
            if (r.description.isNotBlank()) Text(r.description)
            if (r.amenities.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                r.amenities.forEach {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(it, Modifier.padding(horizontal = Space.md, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        SectionCard("Chủ trọ") {
            Text(r.landlord.name, style = MaterialTheme.typography.titleMedium)
            RatingLine(r.landlord.ratingAvg, r.landlord.ratingCount)
            Text("${r.landlord.completedViewings} lượt xem đã hoàn tất · ${r.landlord.listedRooms} phòng đang đăng",
                style = MaterialTheme.typography.bodyMedium)
            Text("Tham gia từ ${shortDate(r.landlord.joinedAt)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (r.isMine) {
            SectionTitle("Phòng của bạn")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onEdit(r.id) }) { Text("Sửa phòng") }
                OutlinedButton(onClick = { onSlots(r.id) }) { Text("Khung giờ xem") }
            }
        } else if (!isLandlord) SectionCard("Đặt lịch xem phòng", Modifier.onGloballyPositioned { bookingY = it.positionInParent().y.toInt() }) {
            if (r.isRented) Text("Phòng đã cho thuê.")
            else if (r.openSlots.isEmpty()) Text("Chủ trọ chưa mở khung giờ trống. Hãy lưu phòng và quay lại sau.")
            else {
                r.openSlots.groupBy { shortDate(it.startTime) }.forEach { (day, list) ->
                    Text(day, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        list.forEach { s -> FilterChip(slotId == s.id, { slotId = s.id }, { Text(s.startTime.substring(11, 16)) }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Số người đi xem", Modifier.weight(1f))
                    TextButton(enabled = people > 1, onClick = { people-- }) { Text("−") }
                    Text("$people")
                    TextButton(enabled = people < 10, onClick = { people++ }) { Text("+") }
                }
                OutlinedTextField(note, { note = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Ghi chú cho chủ trọ") })
                Button(enabled = slotId != null && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    scope.launch {
                        api { book(BookBody(slotId!!, note.trim(), people)) }
                            .onSuccess { toast("Đã gửi lịch hẹn, chờ chủ trọ xác nhận"); onBooked(it.id) }
                            .onFailure { toast(it.message); busy = false; load() }
                    }
                }) { Text(if (busy) "Đang gửi..." else "Đặt lịch xem phòng") }
            }
        }

        SectionCard("Đánh giá từ người đã xem (${reviews.size})") {
            if (reviews.isEmpty()) Text("Chưa có đánh giá. Người đã đi xem phòng sẽ đánh giá sau buổi xem.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            reviews.forEachIndexed { i, v ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${"★".repeat(v.stars)}${"☆".repeat(5 - v.stars)}  ${v.userName}", style = MaterialTheme.typography.labelLarge)
                    if (v.comment.isNotBlank()) Text(v.comment)
                    Text(shortDate(v.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ───────────────────────────────────────────── UC10/UC17: danh sách lịch hẹn (khách và chủ trọ)

@Composable
internal fun AppointmentsScreen(forLandlord: Boolean, initialStatus: String?, onFindRoom: () -> Unit = {}, onOpen: (Long) -> Unit) {
    val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf(initialStatus) }
    var list by remember { mutableStateOf(emptyList<AppointmentDto>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun load() {
        loading = true; error = null
        scope.launch {
            val r = if (forLandlord) api { landlordAppointments(status) } else api { myAppointments(status) }
            r.onSuccess { list = it }.onFailure { error = it.message }
            loading = false
        }
    }
    LaunchedEffect(status) { load() }
    ScreenColumn(
        if (forLandlord) "Lịch hẹn của khách" else "Lịch hẹn của tôi",
        subtitle = if (forLandlord) "Xác nhận, từ chối và hoàn tất các buổi xem phòng" else "Theo dõi các buổi xem phòng bạn đã đặt",
        // Bộ lọc trạng thái nằm ngay trên dải màu để luôn thấy đang xem nhóm nào
        header = {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                HeaderChip("Tất cả", status == null) { status = null }
                APPT_STATUS.forEach { (k, v) -> HeaderChip(v, status == k) { status = k } }
            }
        },
    ) {
        when {
            loading && list.isEmpty() -> LinearProgressIndicator(Modifier.fillMaxWidth())
            error != null -> ErrorState(error ?: "", ::load)
            list.isEmpty() -> EmptyState(
                R.drawable.ic_nav_calendar,
                if (status == null) "Chưa có lịch hẹn" else "Không có lịch hẹn \"${statusLabel(status)}\"",
                if (forLandlord) "Khi khách đặt lịch xem phòng, lịch hẹn sẽ hiện ở đây."
                else "Tìm phòng ưng ý rồi chọn khung giờ để đặt lịch xem.",
                actionLabel = if (status != null) "Xem tất cả" else if (!forLandlord) "Tìm phòng" else null,
                onAction = { if (status != null) status = null else onFindRoom() },
            )
            else -> {
                Text("${list.size} lịch hẹn", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                list.forEach { AppointmentCard(it, forLandlord) { onOpen(it.id) } }
            }
        }
    }
}

// ───────────────────────────────────────────── chi tiết lịch hẹn

@Composable
internal fun AppointmentDetailScreen(
    id: Long,
    forLandlord: Boolean,
    onBack: () -> Unit,
    onOpenRoom: (Long) -> Unit,
    toast: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf<AppointmentDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) } // cancel | reject
    var code by rememberSaveable { mutableStateOf("") }
    var stars by rememberSaveable { mutableIntStateOf(5) }
    var comment by rememberSaveable { mutableStateOf("") }

    fun load() {
        loading = true; error = null
        scope.launch { api { appointment(id) }.onSuccess { a = it }.onFailure { error = it.message }; loading = false }
    }
    fun act(done: String, call: suspend RoomCyApi.() -> AppointmentDto) {
        busy = true
        scope.launch {
            api(call).onSuccess { a = it; toast(done) }.onFailure { toast(it.message) }
            busy = false
        }
    }
    LaunchedEffect(id) { load() }

    ScreenColumn("Lịch hẹn #$id", onBack) {
        LoadState(loading, error, ::load)
        val x = a ?: return@ScreenColumn
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(shortTime(x.startTime) + " – " + x.endTime.substring(11, 16), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusBadge(x.status)
        }
        Card(onClick = { onOpenRoom(x.room.id) }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FoodPhoto(x.room.coverUrl, x.room.title, Modifier.size(72.dp))
                Column {
                    Text(x.room.title, style = MaterialTheme.typography.titleMedium)
                    Text("${vnd(x.room.price)}/tháng")
                    Text(x.house.name, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Địa chỉ", listOfNotNull(x.house.addressDetail, x.house.street, x.house.ward, x.house.district).joinToString(", "))
                if (x.house.addressDetail == null && !forLandlord) Text("Số nhà hiện khi chủ trọ xác nhận.", style = MaterialTheme.typography.bodySmall)
                if (!forLandlord) {
                    InfoRow("Chủ trọ", x.landlordName)
                    x.house.contactPhone?.let { InfoRow("SĐT chủ trọ", it) }
                } else x.tenant?.let {
                    InfoRow("Khách", it.name)
                    it.phoneNumber?.let { p -> InfoRow("SĐT khách", p) }
                }
                InfoRow("Số người", "${x.partySize}")
                if (x.note.isNotBlank()) InfoRow("Ghi chú", x.note)
                x.cancelReason?.let { InfoRow("Lý do", it) }
            }
        }

        // Mã gặp mặt: khách đưa cho chủ trọ khi đến xem
        if (!forLandlord && x.meetCode != null && (x.status == "Pending" || x.status == "Confirmed")) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Mã gặp mặt")
                    Text(x.meetCode, style = MaterialTheme.typography.displaySmall)
                    Text("Đưa mã này cho chủ trọ khi đến xem phòng.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Thao tác
        if (!forLandlord && (x.status == "Pending" || x.status == "Confirmed")) {
            OutlinedButton(enabled = !busy, onClick = { dialog = "cancel" }, modifier = Modifier.fillMaxWidth()) { Text("Hủy lịch hẹn") }
        }
        if (forLandlord && x.status == "Pending") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy, onClick = { act("Đã xác nhận lịch hẹn") { confirm(id) } }, modifier = Modifier.weight(1f)) { Text("Xác nhận") }
            OutlinedButton(enabled = !busy, onClick = { dialog = "reject" }, modifier = Modifier.weight(1f)) { Text("Từ chối") }
        }
        if (forLandlord && x.status == "Confirmed") {
            SectionTitle("Hoàn tất buổi xem")
            OutlinedTextField(code, { code = it.filter(Char::isDigit).take(4) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Mã gặp mặt 4 số của khách") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            Button(enabled = !busy && code.length == 4, modifier = Modifier.fillMaxWidth(),
                onClick = { act("Đã hoàn tất buổi xem") { complete(id, CodeBody(code)) } }) { Text("Xác nhận đã gặp khách") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !busy, onClick = { act("Đã ghi khách không đến") { noShow(id) } }, modifier = Modifier.weight(1f)) { Text("Khách không đến") }
                OutlinedButton(enabled = !busy, onClick = { dialog = "cancel" }, modifier = Modifier.weight(1f)) { Text("Hủy lịch") }
            }
        }

        // UC11: đánh giá
        if (x.canRate) {
            SectionTitle("Đánh giá phòng")
            Row { (1..5).forEach { s -> TextButton(onClick = { stars = s }) { Text(if (s <= stars) "★" else "☆", style = MaterialTheme.typography.headlineSmall) } } }
            OutlinedTextField(comment, { comment = it.take(1000) }, Modifier.fillMaxWidth(), label = { Text("Nhận xét về phòng") })
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = { act("Cảm ơn bạn đã đánh giá") { rate(id, RateBody(stars, comment.trim())) } }) { Text("Gửi đánh giá") }
        }
        x.rating?.let { Text("Bạn đã đánh giá: ${"★".repeat(it.stars)} ${it.comment}") }

        x.history?.takeIf { it.isNotEmpty() }?.let { steps ->
            SectionTitle("Lịch sử")
            steps.forEach { s ->
                Column {
                    Text("${shortTime(s.changedAt)} · ${statusLabel(s.newStatus)}" + if (s.bySystem) " (tự động)" else "", style = MaterialTheme.typography.bodyMedium)
                    s.reason?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }

    when (dialog) {
        "cancel" -> ReasonDialog("Hủy lịch hẹn", required = forLandlord, onDismiss = { dialog = null }) { reason ->
            dialog = null
            act("Đã hủy lịch hẹn") { cancel(id, ReasonBody(reason.ifBlank { null })) }
        }
        "reject" -> ReasonDialog("Từ chối lịch hẹn", required = true, onDismiss = { dialog = null }) { reason ->
            dialog = null
            act("Đã từ chối lịch hẹn") { reject(id, ReasonBody(reason)) }
        }
    }
}

// ───────────────────────────────────────────── UC08: yêu thích

@Composable
internal fun FavoritesScreen(onOpen: (Long) -> Unit, toast: (String?) -> Unit, onFindRoom: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(emptyList<RoomCardDto>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun load() {
        loading = true; error = null
        scope.launch { api { favorites() }.onSuccess { list = it }.onFailure { error = it.message }; loading = false }
    }
    LaunchedEffect(Unit) { load() }
    ScreenColumn("Phòng đã lưu", subtitle = "Những phòng bạn muốn xem lại hoặc so sánh") {
        when {
            loading && list.isEmpty() -> repeat(2) { RoomCardSkeleton() }
            error != null -> ErrorState(error ?: "", ::load)
            list.isEmpty() -> EmptyState(R.drawable.ic_ui_heart_outline, "Chưa lưu phòng nào",
                "Bấm \"Lưu\" ở trang chi tiết phòng để lưu lại xem sau.", actionLabel = "Tìm phòng", onAction = onFindRoom)
            else -> {
                Text("${list.size} phòng đã lưu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                list.forEach { r ->
                    RoomCard(r, onClick = { onOpen(r.id) }) {
                        TextButton(onClick = {
                            scope.launch { api { removeFavorite(r.id) }.onSuccess { list = list - r; toast("Đã bỏ lưu") }.onFailure { toast(it.message) } }
                        }, contentPadding = PaddingValues(0.dp)) { Text("Bỏ lưu", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}
