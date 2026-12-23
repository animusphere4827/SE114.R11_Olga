package com.example.ophelia_phamrsolone.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
internal fun RoomCard(r: RoomCardDto, onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(96.dp)) {
                FoodPhoto(r.coverUrl, r.title, Modifier.fillMaxSize())
                if (r.coverUrl.isNullOrBlank()) Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Box(contentAlignment = Alignment.Center) { Text("Chưa có ảnh", style = MaterialTheme.typography.labelSmall) }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${vnd(r.price)}/tháng · ${"%.0f".format(r.area)} m²", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("${r.roomType} · ${r.street}, ${r.ward}, ${r.district}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stars(r.ratingAvg, r.ratingCount)
                    r.distanceKm?.let { Text("· %.1f km".format(it), style = MaterialTheme.typography.bodySmall) }
                }
                if (r.isRented) Text("Đã cho thuê", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                else if (!r.isListed) Text("Đã hạ tin", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                trailing?.invoke()
            }
        }
    }
}

@Composable
internal fun AppointmentCard(a: AppointmentDto, forLandlord: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(shortTime(a.startTime), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusBadge(a.status)
            }
            Text(a.room.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (forLandlord) "Khách: ${a.tenant?.name.orEmpty()} · ${a.partySize} người"
                else "${a.house.name} · ${a.house.street}, ${a.house.district}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
internal fun LoadState(loading: Boolean, error: String?, onRetry: () -> Unit) {
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (error != null) Row(verticalAlignment = Alignment.CenterVertically) {
        Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
        TextButton(onClick = onRetry) { Text("Thử lại") }
    }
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
            "<style>body{margin:0}#map{width:100%;height:100vh}</style></head><body><div id='map'></div><script>" +
            "var map=L.map('map').setView([$centerLat,$centerLng],14);" +
            "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);" +
            "L.circleMarker([$centerLat,$centerLng],{radius:6,color:'#1452B7'}).addTo(map);" +
            "var pins=$data;var b=[];pins.forEach(function(p){var m=L.marker([p.lat,p.lng]).addTo(map);" +
            "m.bindTooltip(p.label);m.on('click',function(){AndroidMapBridge.onPick(p.id)});b.push([p.lat,p.lng]);});" +
            "if(b.length>0){b.push([$centerLat,$centerLng]);map.fitBounds(b,{padding:[30,30],maxZoom:16});}" +
            "</script></body></html>"
    }
    var view by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) { onDispose { view?.removeJavascriptInterface("AndroidMapBridge"); view?.destroy() } }
    AndroidView(modifier = modifier, factory = { ctx ->
        WebView(ctx).apply {
            view = this
            settings.javaScriptEnabled = true
            webViewClient = WebViewClient()
            val self = this
            addJavascriptInterface(object {
                @JavascriptInterface fun onPick(id: Long) { self.post { pick(id) } }
            }, "AndroidMapBridge")
        }
    }, update = { it.loadDataWithBaseURL("https://openstreetmap.org", html, "text/html", "UTF-8", null) })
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
