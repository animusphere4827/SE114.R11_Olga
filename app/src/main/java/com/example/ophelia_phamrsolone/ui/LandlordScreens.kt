package com.example.ophelia_phamrsolone.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ophelia_phamrsolone.api.*
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ───────────────────────────────────────────── UC12: kênh chủ trọ

@Composable
internal fun LandlordDashboardScreen(name: String, onOpenAppointment: (Long) -> Unit, onPending: () -> Unit, onRooms: () -> Unit) {
    val scope = rememberCoroutineScope()
    var d by remember { mutableStateOf<DashboardDto?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun load() {
        loading = true; error = null
        scope.launch { api { dashboard() }.onSuccess { d = it }.onFailure { error = it.message }; loading = false }
    }
    LaunchedEffect(Unit) { load() }
    ScreenColumn("Kênh chủ trọ") {
        Text("Xin chào ${name.ifBlank { "chủ trọ" }}", style = MaterialTheme.typography.bodyLarge)
        LoadState(loading, error, ::load)
        val x = d ?: return@ScreenColumn
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Chờ xác nhận", "${x.pendingCount}", Modifier.weight(1f), onPending)
            StatCard("Phòng trống", "${x.vacantRooms}/${x.totalRooms}", Modifier.weight(1f), onRooms)
        }
        SectionTitle("Lịch xem hôm nay")
        if (x.today.isEmpty()) Text("Hôm nay chưa có lịch xem.")
        x.today.forEach { AppointmentCard(it, forLandlord = true) { onOpenAppointment(it.id) } }
        if (x.totalRooms == 0) {
            Text("Bạn chưa đăng phòng nào. Thêm nhà trọ rồi đăng phòng để khách đặt lịch xem.")
            Button(onClick = onRooms) { Text("Đăng phòng") }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ───────────────────────────────────────────── UC13/UC14/UC15: nhà trọ và phòng

@Composable
internal fun MyRoomsScreen(
    onNewHouse: () -> Unit,
    onEditHouse: (HouseDto) -> Unit,
    onNewRoom: () -> Unit,
    onOpenRoom: (Long) -> Unit,
    onEditRoom: (Long) -> Unit,
    onSlots: (Long) -> Unit,
    toast: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var houses by remember { mutableStateOf(emptyList<HouseDto>()) }
    var rooms by remember { mutableStateOf(emptyList<RoomCardDto>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun load() {
        loading = true; error = null
        scope.launch {
            api { myHouses() }.onSuccess { houses = it }.onFailure { error = it.message }
            api { myRooms() }.onSuccess { rooms = it }.onFailure { error = it.message }
            loading = false
        }
    }
    fun flag(r: RoomCardDto, call: suspend RoomCyApi.() -> RoomDetailDto) {
        busy = true
        scope.launch {
            api(call).onSuccess {
                val n = it.cancelledAppointments ?: 0
                toast(if (n > 0) "Đã cập nhật, hủy $n lịch hẹn đang chờ" else "Đã cập nhật")
                load()
            }.onFailure { toast(it.message) }
            busy = false
        }
    }
    LaunchedEffect(Unit) { load() }

    // Xóa phòng: hỏi lại trước khi xóa vì không hoàn tác được. Phòng đã có lịch hẹn thì backend từ chối (409).
    var deleting by remember { mutableStateOf<RoomCardDto?>(null) }
    deleting?.let { r ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xóa phòng \"${r.title}\"?") },
            text = { Text("Phòng, ảnh và khung giờ của phòng sẽ bị xóa hẳn, không khôi phục được. Phòng đã có lịch hẹn thì không xóa được, hãy dùng Hạ tin.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        api { deleteRoom(r.id) }.onSuccess { toast("Đã xóa phòng"); load() }.onFailure { toast(it.message) }
                        busy = false; deleting = null
                    }
                }) { Text("Xóa phòng", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Giữ lại") } },
        )
    }

    ScreenColumn("Nhà trọ và phòng") {
        LoadState(loading, error, ::load)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onNewHouse) { Text("+ Nhà trọ") }
            Button(enabled = houses.isNotEmpty(), onClick = onNewRoom) { Text("+ Đăng phòng") }
        }
        if (!loading && houses.isEmpty()) Text("Bước 1: thêm nhà trọ (địa chỉ, vị trí). Bước 2: đăng phòng trong nhà trọ đó.")
        houses.forEach { h ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(h.name, style = MaterialTheme.typography.titleMedium)
                            Text("${h.addressDetail} ${h.street}, ${h.ward}, ${h.district}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onEditHouse(h) }) { Text("Sửa") }
                    }
                    val mine = rooms.filter { it.houseId == h.id }
                    if (mine.isEmpty()) Text("Chưa có phòng.", style = MaterialTheme.typography.bodySmall)
                    mine.forEach { r ->
                        RoomCard(r, onClick = { onOpenRoom(r.id) }) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onEditRoom(r.id) }) { Text("Sửa") }
                                TextButton(onClick = { onSlots(r.id) }) { Text("Khung giờ") }
                                TextButton(enabled = !busy, onClick = { flag(r) { setListed(r.id, FlagBody(!r.isListed)) } }) {
                                    Text(if (r.isListed) "Hạ tin" else "Hiện lại")
                                }
                                TextButton(enabled = !busy, onClick = { flag(r) { setRented(r.id, FlagBody(!r.isRented)) } }) {
                                    Text(if (r.isRented) "Trống lại" else "Đã cho thuê")
                                }
                                TextButton(enabled = !busy, onClick = { deleting = r }) {
                                    Text("Xóa", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────────────────────────── UC13: form nhà trọ

@Composable
internal fun HouseFormScreen(
    house: HouseDto?,
    gps: Pair<Double, Double>?,
    onUseGps: () -> Unit,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    toast: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(house?.name.orEmpty()) }
    var detail by rememberSaveable { mutableStateOf(house?.addressDetail.orEmpty()) }
    var street by rememberSaveable { mutableStateOf(house?.street.orEmpty()) }
    var ward by rememberSaveable { mutableStateOf(house?.ward.orEmpty()) }
    var district by rememberSaveable { mutableStateOf(house?.district.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(house?.contactPhone.orEmpty()) }
    var lat by rememberSaveable { mutableDoubleStateOf(house?.latitude ?: gps?.first ?: 10.8700) }
    var lng by rememberSaveable { mutableDoubleStateOf(house?.longitude ?: gps?.second ?: 106.8030) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(gps) { if (gps != null && house == null) { lat = gps.first; lng = gps.second } }
    val valid = listOf(name, detail, street, ward, district).all { it.isNotBlank() } && Regex("^0\\d{9,10}$").matches(phone.trim())

    ScreenColumn(if (house == null) "Thêm nhà trọ" else "Sửa nhà trọ", onBack) {
        FormField(name, { name = it }, "Tên nhà trọ")
        FormField(detail, { detail = it }, "Số nhà, hẻm (chỉ hiện cho khách đã được xác nhận)")
        FormField(street, { street = it }, "Tên đường")
        FormField(ward, { ward = it }, "Phường / xã")
        FormField(district, { district = it }, "Quận / huyện")
        FormField(phone, { phone = it }, "Số điện thoại liên hệ", KeyboardType.Phone)
        SectionTitle("Vị trí trên bản đồ")
        Text("Chạm vào bản đồ hoặc kéo ghim để đặt vị trí nhà trọ.", style = MaterialTheme.typography.bodySmall)
        PickMap(lat, lng, Modifier.fillMaxWidth().height(260.dp)) { a, b -> lat = a; lng = b }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("%.5f, %.5f".format(lat, lng), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onUseGps) { Text("Dùng vị trí hiện tại") }
        }
        Button(enabled = valid && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            val body = HouseBody(name.trim(), detail.trim(), street.trim(), ward.trim(), district.trim(), lat, lng, phone.trim())
            scope.launch {
                val r = if (house == null) api { createHouse(body) } else api { updateHouse(house.id, body) }
                r.onSuccess { toast("Đã lưu nhà trọ"); onSaved() }.onFailure { toast(it.message); busy = false }
            }
        }) { Text(if (busy) "Đang lưu..." else "Lưu nhà trọ") }
    }
}

/** Bản đồ chọn một điểm (chạm hoặc kéo ghim). */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PickMap(lat: Double, lng: Double, modifier: Modifier, onPick: (Double, Double) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    var view by remember { mutableStateOf<WebView?>(null) }
    var loaded by remember { mutableStateOf(false) }
    val start = remember { lat to lng }
    DisposableEffect(Unit) { onDispose { view?.removeJavascriptInterface("AndroidMapBridge"); view?.destroy() } }
    AndroidView(modifier = modifier, factory = { ctx ->
        WebView(ctx).apply {
                // Chiều cao MATCH_PARENT: để mặc định (wrap content) thì khung nhìn của trang cao 0 và bản đồ trắng
                layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
            view = this
            settings.javaScriptEnabled = true
            val self = this
            addJavascriptInterface(object {
                @JavascriptInterface fun onLocationSelected(a: Double, b: Double) {
                    self.post { if (a in -90.0..90.0 && b in -180.0..180.0) pick(a, b) }
                }
            }, "AndroidMapBridge")
            webViewClient = object : WebViewClient() { override fun onPageFinished(v: WebView?, url: String?) { loaded = true } }
            loadDataWithBaseURL("https://roomcy.app",
                "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width, initial-scale=1.0'/>" +
                    "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>" +
                    "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>" +
                    "<style>html,body{height:100%;margin:0;padding:0} #map{position:absolute;top:0;right:0;bottom:0;left:0}</style></head><body><div id='map'></div><script>" +
                    "var map=L.map('map').setView([${start.first},${start.second}],16);window.addEventListener('resize',function(){map.invalidateSize()});" +
                    "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap'}).addTo(map);" +
                    "var m=L.marker([${start.first},${start.second}],{draggable:true}).addTo(map);" +
                    "function send(p){AndroidMapBridge.onLocationSelected(p.lat,p.lng)}" +
                    "m.on('dragend',function(){send(m.getLatLng())});" +
                    "map.on('click',function(e){m.setLatLng(e.latlng);send(e.latlng)});" +
                    "window.moveTo=function(a,b){m.setLatLng([a,b]);map.setView([a,b],16)};" +
                    "</script></body></html>", "text/html", "UTF-8", null)
        }
    })
    LaunchedEffect(loaded, lat, lng) { if (loaded) view?.evaluateJavascript("if(window.moveTo){var p=m.getLatLng();if(Math.abs(p.lat-$lat)>1e-7||Math.abs(p.lng-$lng)>1e-7)moveTo($lat,$lng)}", null) }
}

// ───────────────────────────────────────────── UC14: form phòng

private val AMENITIES = listOf("Máy lạnh", "WC riêng", "Gác lửng", "Bếp", "Máy giặt", "Tủ lạnh", "Ban công", "Giờ giấc tự do", "Chỗ để xe", "Wifi", "Nội thất")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoomFormScreen(
    roomId: Long?,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    pickImage: ((ByteArray, String) -> Unit) -> Unit,
    toast: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var houses by remember { mutableStateOf(emptyList<HouseDto>()) }
    var types by remember { mutableStateOf(emptyList<RoomTypeDto>()) }
    var houseId by rememberSaveable { mutableStateOf<Long?>(null) }
    var typeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var elec by rememberSaveable { mutableStateOf("3500") }
    var water by rememberSaveable { mutableStateOf("100000") }
    var people by rememberSaveable { mutableStateOf("2") }
    val amenities = remember { mutableStateListOf<String>() }
    val images = remember { mutableStateListOf<String>() }
    var loading by remember { mutableStateOf(true) }
    var uploading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(roomId) {
        api { myHouses() }.onSuccess { houses = it; if (houseId == null) houseId = it.firstOrNull()?.id }
        api { roomTypes() }.onSuccess { types = it; if (typeId == null) typeId = it.firstOrNull()?.id }
        if (roomId != null) api { room(roomId) }.onSuccess { r ->
            houseId = r.houseId; typeId = r.roomTypeId; title = r.title; description = r.description
            price = "${r.price}"; area = "%.0f".format(r.area); elec = "${r.electricityPrice}"; water = "${r.waterPrice}"
            people = "${r.maxPeople}"; amenities.clear(); amenities.addAll(r.amenities); images.clear(); images.addAll(r.images)
        }.onFailure { toast(it.message) }
        loading = false
    }
    val valid = houseId != null && typeId != null && title.isNotBlank() && (price.toLongOrNull() ?: 0) > 0 &&
        (area.toDoubleOrNull() ?: 0.0) > 0 && (people.toIntOrNull() ?: 0) >= 1

    ScreenColumn(if (roomId == null) "Đăng phòng" else "Sửa phòng", onBack) {
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("Nhà trọ", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            houses.forEach { h -> FilterChip(houseId == h.id, { if (roomId == null) houseId = h.id }, { Text(h.name) }, enabled = roomId == null || houseId == h.id) }
        }
        Text("Loại phòng", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            types.forEach { t -> FilterChip(typeId == t.id, { typeId = t.id }, { Text(t.name) }) }
        }
        FormField(title, { title = it.take(150) }, "Tiêu đề, ví dụ: Phòng có gác 20m² gần ĐHQG")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(price, { price = it }, "Giá thuê/tháng (đ)", Modifier.weight(1f))
            NumField(area, { area = it }, "Diện tích (m²)", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(elec, { elec = it }, "Điện (đ/kWh)", Modifier.weight(1f))
            NumField(water, { water = it }, "Nước (đ/người)", Modifier.weight(1f))
            NumField(people, { people = it }, "Tối đa (người)", Modifier.weight(1f))
        }
        OutlinedTextField(description, { description = it.take(2000) }, Modifier.fillMaxWidth(), minLines = 3, label = { Text("Mô tả") })
        Text("Tiện ích", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (AMENITIES + amenities.filter { it !in AMENITIES }).forEach { a ->
                FilterChip(a in amenities, { if (a in amenities) amenities.remove(a) else amenities.add(a) }, { Text(a) })
            }
        }
        Text("Ảnh (${images.size}/10)", style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            images.forEachIndexed { i, url ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FoodPhoto(url, "Ảnh ${i + 1}", Modifier.size(110.dp, 80.dp))
                    TextButton(onClick = { images.removeAt(i) }) { Text("Xóa") }
                }
            }
        }
        OutlinedButton(enabled = images.size < 10 && !uploading, onClick = {
            pickImage { bytes, mime ->
                uploading = true
                scope.launch {
                    val part = MultipartBody.Part.createFormData("file", "room.jpg", bytes.toRequestBody(mime.toMediaTypeOrNull()))
                    api { uploadRoomImage(part) }.onSuccess { images.add(it.url) }.onFailure { toast(it.message) }
                    uploading = false
                }
            }
        }) { Text(if (uploading) "Đang tải ảnh..." else "+ Thêm ảnh") }
        Button(enabled = valid && !busy && !uploading, modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            val body = RoomBody(houseId!!, typeId!!, title.trim(), description.trim(), price.toLong(), area.toDouble(),
                elec.toLongOrNull() ?: 0, water.toLongOrNull() ?: 0, people.toInt(), amenities.toList(), images.toList())
            scope.launch {
                val r = if (roomId == null) api { createRoom(body) } else api { updateRoom(roomId, body) }
                r.onSuccess { toast("Đã lưu phòng"); onSaved(it.id) }.onFailure { toast(it.message); busy = false }
            }
        }) { Text(if (busy) "Đang lưu..." else if (roomId == null) "Đăng phòng" else "Lưu thay đổi") }
    }
}

@Composable
private fun NumField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(value, { v -> onChange(v.filter { it.isDigit() || it == '.' }.take(12)) }, modifier, singleLine = true,
        label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

// ───────────────────────────────────────────── UC16: khung giờ cho xem

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SlotsScreen(roomId: Long, onBack: () -> Unit, onOpenAppointment: (Long) -> Unit, toast: (String?) -> Unit) {
    val scope = rememberCoroutineScope()
    // 14 ngày tới: (yyyy-MM-dd, "T5 26/12")
    val days = remember {
        val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val label = SimpleDateFormat("EEE dd/MM", Locale("vi", "VN"))
        (0..13).map { i -> Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, i) }.time.let { iso.format(it) to label.format(it) } }
    }
    var day by rememberSaveable { mutableStateOf(days[1].first) }
    val picked = remember { mutableStateListOf<String>() }
    var slots by remember { mutableStateOf(emptyList<OwnerSlotDto>()) }
    var loading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val times = remember { (7..21).flatMap { h -> listOf("%02d:00".format(h), "%02d:30".format(h)) } }
    fun load() {
        loading = true
        scope.launch { api { slots(roomId) }.onSuccess { slots = it }.onFailure { toast(it.message) }; loading = false }
    }
    LaunchedEffect(roomId) { load() }
    val taken = slots.filter { it.startTime.startsWith(day) }.map { it.startTime.substring(11, 16) }.toSet()

    ScreenColumn("Khung giờ cho xem", onBack) {
        Text("Chọn ngày rồi chọn các giờ khách có thể đến xem (mỗi khung 30 phút).", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { (iso, label) ->
                FilterChip(day == iso, { day = iso; picked.clear() }, { Text(label) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            times.forEach { t ->
                val exists = t in taken
                FilterChip(exists || t in picked, { if (t in picked) picked.remove(t) else picked.add(t) }, { Text(t) }, enabled = !exists)
            }
        }
        Button(enabled = picked.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                api { createSlots(roomId, SlotsBody(day, picked.sorted())) }
                    .onSuccess { slots = it.slots; picked.clear(); toast("Đã mở ${it.created} khung giờ") }
                    .onFailure { toast(it.message) }
                busy = false
            }
        }) { Text("Mở ${picked.size} khung giờ") }

        SectionTitle("Khung giờ đã mở")
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!loading && slots.isEmpty()) Text("Chưa có khung giờ nào.")
        slots.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(shortTime(s.startTime))
                    if (s.appointmentStatus != null) Text("${statusLabel(s.appointmentStatus)} · ${s.tenantName.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                    else Text("Còn trống", style = MaterialTheme.typography.bodySmall)
                }
                if (s.appointmentId != null) TextButton(onClick = { onOpenAppointment(s.appointmentId) }) { Text("Xem lịch") }
                else TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        api { deleteSlot(s.id) }.onSuccess { slots = slots - s }.onFailure { toast(it.message) }
                        busy = false
                    }
                }) { Text("Xóa") }
            }
        }
    }
}
