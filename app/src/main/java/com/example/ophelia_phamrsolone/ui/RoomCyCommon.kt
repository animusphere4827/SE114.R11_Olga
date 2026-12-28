package com.example.ophelia_phamrsolone.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ophelia_phamrsolone.api.AppointmentDto
import com.example.ophelia_phamrsolone.api.RoomCardDto
import com.example.ophelia_phamrsolone.util.Money
import org.json.JSONArray
import org.json.JSONObject

/** "2026-12-24T09:30:00" -> "09:30 24/12" */
internal fun shortTime(s: String): String = if (s.length >= 16) "${s.substring(11, 16)} ${s.substring(8, 10)}/${s.substring(5, 7)}" else s

/** "2026-12-24T09:30:00" -> "24/12/2026" */
internal fun shortDate(s: String): String = if (s.length >= 10) "${s.substring(8, 10)}/${s.substring(5, 7)}/${s.substring(0, 4)}" else s

internal fun vnd(n: Long): String = Money.vnd(n)

internal val APPT_STATUS = listOf(
    "Pending" to "Chờ xác nhận",
    "Confirmed" to "Đã xác nhận",
    "Completed" to "Đã xem",
    "NoShow" to "Không đến",
    "Cancelled" to "Đã hủy",
    "Rejected" to "Bị từ chối",
    "Expired" to "Hết hạn",
)

internal fun statusLabel(s: String?): String = APPT_STATUS.firstOrNull { it.first == s }?.second ?: s.orEmpty()

@Composable
internal fun StatusBadge(status: String) {
    val c = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        "Pending" -> c.tertiaryContainer to c.onTertiaryContainer
        "Confirmed" -> c.primaryContainer to c.onPrimaryContainer
        "Completed" -> c.secondaryContainer to c.onSecondaryContainer
        else -> c.surfaceVariant to c.onSurfaceVariant
    }
    Surface(color = bg, contentColor = fg, shape = MaterialTheme.shapes.small) {
        Text(statusLabel(status), Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun Stars(avg: Double, count: Int) {
    if (count == 0) Text("Chưa có đánh giá", style = MaterialTheme.typography.bodySmall)
    else Text("★ %.1f (%d đánh giá)".format(avg, count), style = MaterialTheme.typography.bodySmall)
}

/**
 * Thẻ phòng trong danh sách (dạng ngang): ảnh vuông bên trái, thông tin bên phải.
 * Thứ tự đọc: tên phòng → giá → khu vực → diện tích, loại phòng, đánh giá, khoảng cách.
 * [trailing] để màn hình gọi chèn thêm nút riêng (ví dụ "Bỏ lưu").
 */
@Composable
internal fun RoomCard(r: RoomCardDto, onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    OutlinedCard(
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = c.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant),
    ) {
        Row(Modifier.padding(Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            // Ảnh bìa, phòng không còn nhận khách thì có nhãn ngay trên ảnh (không chỉ dựa vào màu)
            Box(Modifier.size(116.dp).clip(MaterialTheme.shapes.small).background(c.surfaceVariant)) {
                FoodPhoto(r.coverUrl, r.title, Modifier.fillMaxSize())
                if (r.coverUrl.isNullOrBlank()) Text("Chưa có ảnh", Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                val blocked = when { r.isRented -> "Đã cho thuê"; !r.isListed -> "Đã hạ tin"; else -> null }
                if (blocked != null) Surface(color = c.error, contentColor = c.onError, shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.align(Alignment.TopStart).padding(Space.xs)) {
                    Text(blocked, Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(r.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${vnd(r.price)}/tháng", style = MaterialTheme.typography.titleSmall, color = c.primary, fontWeight = FontWeight.Bold)
                IconText(com.example.ophelia_phamrsolone.R.drawable.ic_ui_location, "${r.ward}, ${r.district}")
                Row(horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
                    IconText(com.example.ophelia_phamrsolone.R.drawable.ic_ui_area, "${"%.0f".format(r.area)} m²")
                    IconText(com.example.ophelia_phamrsolone.R.drawable.ic_nav_home, r.roomType)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
                    RatingLine(r.ratingAvg, r.ratingCount)
                    r.distanceKm?.let { Text("· ${formatKm(it)}", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant) }
                }
                trailing?.invoke()
            }
        }
    }
}

/** Một dòng chữ nhỏ có icon xám phía trước, dùng cho địa chỉ, diện tích... */
@Composable
internal fun IconText(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        UiIcon(icon, null, size = 14.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Khoảng cách dễ đọc: dưới 1 km ghi theo mét, quá xa (trên 100 km) thì ghi gọn. */
internal fun formatKm(km: Double): String = when {
    km < 1 -> "${(km * 1000).toInt()} m"
    km > 100 -> ">100 km"
    else -> "%.1f km".format(km)
}

/**
 * Thẻ lịch hẹn: khối ngày tháng nổi bật bên trái, bên phải là giờ, trạng thái, tên phòng và địa chỉ
 * (chủ trọ thì thấy tên khách và số người đi xem).
 */
@Composable
internal fun AppointmentCard(a: AppointmentDto, forLandlord: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = c.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.padding(Space.md), horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
            // Khối ngày: "24" to, "Th12" nhỏ
            Column(Modifier.size(60.dp).clip(MaterialTheme.shapes.small).background(c.primaryContainer),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(a.startTime.substring(8, 10), style = MaterialTheme.typography.headlineSmall, color = c.primary, fontWeight = FontWeight.Bold)
                Text("Th" + a.startTime.substring(5, 7).trimStart('0'), style = MaterialTheme.typography.labelMedium, color = c.onPrimaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.startTime.substring(11, 16) + " – " + a.endTime.substring(11, 16), style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusBadge(a.status)
                }
                Text(a.room.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconText(
                    if (forLandlord) com.example.ophelia_phamrsolone.R.drawable.ic_ui_people else com.example.ophelia_phamrsolone.R.drawable.ic_ui_location,
                    if (forLandlord) "${a.tenant?.name.orEmpty()} · ${a.partySize} người" else "${a.house.street}, ${a.house.district}",
                )
            }
        }
    }
}

/** Thanh tải mảnh ở đầu danh sách + khung lỗi có nút thử lại (dùng cho các màn hình đơn giản). */
@Composable
internal fun LoadState(loading: Boolean, error: String?, onRetry: () -> Unit) {
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (error != null) ErrorState(error, onRetry)
}

@Composable
internal fun FormField(
    value: String, onChange: (String) -> Unit, label: String,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text(label) },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType))
}

@Composable
internal fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(0.4f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(0.6f))
    }
}

/** Điểm trên bản đồ Leaflet; bấm marker gọi onPick(id). */
internal data class MapPin(val id: Long, val lat: Double, val lng: Double, val label: String)

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PinsMap(pins: List<MapPin>, centerLat: Double, centerLng: Double, modifier: Modifier, onPick: (Long) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    val data = remember(pins) {
        JSONArray(pins.map { JSONObject().put("id", it.id).put("lat", it.lat).put("lng", it.lng).put("label", it.label) }).toString()
    }
    val html = remember(data, centerLat, centerLng) {
        "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width, initial-scale=1.0'/>" +
            "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>" +
            "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>" +
            "<style>html,body{height:100%;margin:0;padding:0} #map{position:absolute;top:0;right:0;bottom:0;left:0}</style></head><body><div id='map'></div><script>" +
            "var map=L.map('map').setView([$centerLat,$centerLng],14);window.addEventListener('resize',function(){map.invalidateSize()});" +
            "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap'}).addTo(map);" +
            "L.circleMarker([$centerLat,$centerLng],{radius:6,color:'#1976D2'}).addTo(map);" +
            "var pins=$data;var b=[];pins.forEach(function(p){var m=L.marker([p.lat,p.lng]).addTo(map);" +
            "m.bindTooltip(p.label);m.on('click',function(){AndroidMapBridge.onPick(p.id)});b.push([p.lat,p.lng]);});" +
            "if(b.length>0){b.push([$centerLat,$centerLng]);map.fitBounds(b,{padding:[30,30],maxZoom:16});}" +
            "</script></body></html>"
    }
    var view by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) { onDispose { view?.removeJavascriptInterface("AndroidMapBridge"); view?.destroy() } }
    AndroidView(modifier = modifier, factory = { ctx ->
        WebView(ctx).apply {
                // Chiều cao MATCH_PARENT: để mặc định (wrap content) thì khung nhìn của trang cao 0 và bản đồ trắng
                layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
            view = this
            settings.javaScriptEnabled = true
            webViewClient = WebViewClient()
            val self = this
            addJavascriptInterface(object {
                @JavascriptInterface fun onPick(id: Long) { self.post { pick(id) } }
            }, "AndroidMapBridge")
        }
    }, update = { it.loadDataWithBaseURL("https://roomcy.app", html, "text/html", "UTF-8", null) })
}

@Composable
internal fun ReasonDialog(title: String, required: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(reason, { reason = it.take(500) }, label = { Text(if (required) "Lý do (bắt buộc)" else "Lý do (không bắt buộc)") })
        },
        confirmButton = { TextButton(enabled = !required || reason.isNotBlank(), onClick = { onConfirm(reason.trim()) }) { Text("Xác nhận") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } },
    )
}

internal val Warning = Color(0xFFB3261E)
