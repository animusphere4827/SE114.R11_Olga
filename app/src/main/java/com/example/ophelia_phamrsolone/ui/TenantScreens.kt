package com.example.ophelia_phamrsolone.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import kotlinx.coroutines.launch

/** Điểm tìm quanh đó (vị trí hiện tại hoặc điểm chọn trên bản đồ). */
data class SearchPoint(val lat: Double, val lng: Double, val label: String)

// ───────────────────────────────────────────── UC04/UC05: tìm phòng

@OptIn(ExperimentalLayoutApi::class)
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
    var showMap by rememberSaveable { mutableStateOf(false) }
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

    ScreenColumn("Tìm phòng trọ") {
        OutlinedTextField(
            keyword, { keyword = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Tên đường, tiện ích, tên nhà trọ") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { load(true) }),
            trailingIcon = { TextButton(onClick = { load(true) }) { Text("Tìm") } },
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(sort == "new", { sort = "new" }, { Text("Mới đăng") })
            FilterChip(sort == "price", { sort = "price" }, { Text("Giá thấp") })
            FilterChip(sort == "distance", { if (point == null) onUseGps() else sort = "distance" }, { Text("Gần nhất") })
            FilterChip(showFilters, { showFilters = !showFilters }, { Text("Bộ lọc") })
            FilterChip(showMap, { showMap = !showMap }, { Text("Bản đồ") })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(point?.let { "Quanh: ${it.label}" } ?: "Chưa chọn vị trí", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onUseGps) { Text("Vị trí tôi") }
            TextButton(onClick = onPickPoint) { Text("Chọn điểm") }
            if (point != null) TextButton(onClick = { if (sort == "distance") sort = "new"; onClearPoint() }) { Text("Bỏ") }
        }
        if (showFilters) OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(minPrice, { minPrice = it.filter(Char::isDigit) }, Modifier.weight(1f), singleLine = true,
                        label = { Text("Giá từ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(maxPrice, { maxPrice = it.filter(Char::isDigit) }, Modifier.weight(1f), singleLine = true,
                        label = { Text("Đến") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                OutlinedTextField(district, { district = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Quận / huyện") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(typeId == null, { typeId = null }, { Text("Tất cả loại") })
                    types.forEach { t -> FilterChip(typeId == t.id, { typeId = t.id }, { Text(t.name) }) }
                }
                Button(onClick = { load(true) }, Modifier.fillMaxWidth()) { Text("Áp dụng") }
            }
        }
        LoadState(loading, error) { load(true) }
        if (!loading && error == null) Text("$total phòng còn trống", style = MaterialTheme.typography.bodySmall)
        if (showMap && items.isNotEmpty()) {
            val c = point ?: SearchPoint(items[0].latitude, items[0].longitude, "")
            PinsMap(items.map { MapPin(it.id, it.latitude, it.longitude, "${it.title} · ${vnd(it.price)}") }, c.lat, c.lng,
                Modifier.fillMaxWidth().height(320.dp), onOpen)
        }
        items.forEach { r -> RoomCard(r, onClick = { onOpen(r.id) }) }
        if (!loading && error == null && items.isEmpty()) Text("Không tìm thấy phòng phù hợp. Thử bỏ bớt bộ lọc.")
        if (items.size < total) OutlinedButton(enabled = !loading, onClick = { load(false) }, modifier = Modifier.fillMaxWidth()) { Text("Xem thêm") }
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

    ScreenColumn("Chi tiết phòng", onBack) {
        LoadState(loading, error, ::load)
        val r = room ?: return@ScreenColumn
        if (r.images.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            r.images.forEach { FoodPhoto(0, it, r.title, Modifier.size(260.dp, 180.dp)) }
        }
        Text(r.title, style = MaterialTheme.typography.headlineSmall)
        Text("${vnd(r.price)}/tháng", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stars(r.ratingAvg, r.ratingCount)
            Spacer(Modifier.weight(1f))
            if (!r.isMine && !isLandlord) TextButton(onClick = {
                scope.launch {
                    val res = if (r.isFavorite) api { removeFavorite(r.id) } else api { addFavorite(r.id) }
                    res.onSuccess { room = r.copy(isFavorite = it.isFavorite) }.onFailure { toast(it.message) }
                }
            }) { Text(if (r.isFavorite) "♥ Đã lưu" else "♡ Lưu phòng") }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Loại phòng", r.roomType)
                InfoRow("Diện tích", "%.0f m²".format(r.area))
                InfoRow("Tối đa", "${r.maxPeople} người")
                InfoRow("Tiền điện", if (r.electricityPrice > 0) "${vnd(r.electricityPrice)}/kWh" else "Theo giá nhà nước")
                InfoRow("Tiền nước", if (r.waterPrice > 0) vnd(r.waterPrice) else "Miễn phí / theo thực tế")
                InfoRow("Địa chỉ", listOfNotNull(r.house.addressDetail, r.house.street, r.house.ward, r.house.district).joinToString(", "))
                if (r.house.addressDetail == null) Text("Số nhà và số điện thoại hiện sau khi chủ trọ xác nhận lịch hẹn.", style = MaterialTheme.typography.bodySmall)
                r.house.contactPhone?.let { InfoRow("Liên hệ", it) }
            }
        }
        if (r.amenities.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            r.amenities.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
        }
        if (r.description.isNotBlank()) Text(r.description)
        PinsMap(listOf(MapPin(r.id, r.house.latitude, r.house.longitude, r.house.name)), r.house.latitude, r.house.longitude,
            Modifier.fillMaxWidth().height(200.dp)) {}

        SectionTitle("Chủ trọ")
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(r.landlord.name, style = MaterialTheme.typography.titleMedium)
                Text("${r.landlord.completedViewings} lượt xem đã hoàn tất · ${r.landlord.listedRooms} phòng đang đăng")
                Stars(r.landlord.ratingAvg, r.landlord.ratingCount)
                Text("Tham gia từ ${shortDate(r.landlord.joinedAt)}", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (r.isMine) {
            SectionTitle("Phòng của bạn")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onEdit(r.id) }) { Text("Sửa phòng") }
                OutlinedButton(onClick = { onSlots(r.id) }) { Text("Khung giờ xem") }
            }
        } else if (!isLandlord) {
            SectionTitle("Đặt lịch xem phòng")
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
                }) { Text(if (busy) "Đang gửi..." else "Đặt lịch xem") }
            }
        }

        SectionTitle("Đánh giá từ người đã xem (${reviews.size})")
        if (reviews.isEmpty()) Text("Chưa có đánh giá.")
        reviews.forEach { v ->
            Column {
                Text("${"★".repeat(v.stars)}${"☆".repeat(5 - v.stars)}  ${v.userName}", style = MaterialTheme.typography.labelLarge)
                if (v.comment.isNotBlank()) Text(v.comment)
                Text(shortDate(v.createdAt), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ───────────────────────────────────────────── UC10/UC17: danh sách lịch hẹn (khách và chủ trọ)

@Composable
internal fun AppointmentsScreen(forLandlord: Boolean, initialStatus: String?, onOpen: (Long) -> Unit) {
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
    ScreenColumn(if (forLandlord) "Lịch hẹn của khách" else "Lịch hẹn của tôi") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(status == null, { status = null }, { Text("Tất cả") })
            APPT_STATUS.forEach { (k, v) -> FilterChip(status == k, { status = k }, { Text(v) }) }
        }
        LoadState(loading, error, ::load)
        if (!loading && error == null && list.isEmpty()) Text(if (forLandlord) "Chưa có lịch hẹn." else "Bạn chưa có lịch hẹn. Tìm phòng và đặt lịch xem nhé.")
        list.forEach { AppointmentCard(it, forLandlord) { onOpen(it.id) } }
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
                FoodPhoto(0, x.room.coverUrl, x.room.title, Modifier.size(72.dp))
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
internal fun FavoritesScreen(onOpen: (Long) -> Unit, toast: (String?) -> Unit) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(emptyList<RoomCardDto>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun load() {
        loading = true; error = null
        scope.launch { api { favorites() }.onSuccess { list = it }.onFailure { error = it.message }; loading = false }
    }
    LaunchedEffect(Unit) { load() }
    ScreenColumn("Phòng đã lưu") {
        LoadState(loading, error, ::load)
        if (!loading && error == null && list.isEmpty()) Text("Chưa lưu phòng nào. Bấm ♡ ở trang chi tiết phòng để lưu.")
        list.forEach { r ->
            RoomCard(r, onClick = { onOpen(r.id) }) {
                TextButton(onClick = {
                    scope.launch { api { removeFavorite(r.id) }.onSuccess { list = list - r }.onFailure { toast(it.message) } }
                }) { Text("Bỏ lưu") }
            }
        }
    }
}
