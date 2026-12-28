package com.example.ophelia_phamrsolone.ui

import android.location.Address
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal fun AddressScreen(
    address: String, latitude: Double, longitude: Double, html: String,
    title: String = "Chọn địa chỉ",
    presets: List<Triple<String, Double, Double>> = emptyList(),
    confirmLabel: String = "Xác nhận địa chỉ",
    onBack: () -> Unit, onGps: () -> Unit, onSelect: (String?, Double, Double) -> Unit,
    onSearch: (String, (Address?) -> Unit) -> Unit, onConfirm: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    var query by rememberSaveable { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var map by remember { mutableStateOf<WebView?>(null) }
    val select by rememberUpdatedState(onSelect)
    var active by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        onDispose { active = false; map?.removeJavascriptInterface("AndroidMapBridge"); map?.destroy() }
    }
    val search = {
        if (query.isNotBlank() && !searching) {
            searching = true
            onSearch(query.trim()) { place ->
                if (active) {
                    searching = false
                    error = place == null
                    if (place != null) select(place.getAddressLine(0), place.latitude, place.longitude)
                }
            }
        }
    }
    // Không đặt WebView trong cột cuộn: WebView lồng trong vùng cuộn của Compose vẽ sai (phủ trắng cả màn).
    // Bản đồ chiếm phần còn trống giữa ô tìm kiếm và phần thông tin bên dưới.
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnButton("Quay lại", onBack)
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Row {
            OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Tìm địa chỉ") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { search() }))
            TextButton(enabled = !searching, onClick = search) { Text("Tìm") }
        }
        if (error) Text("Không tìm thấy địa chỉ")
        AndroidView(modifier = Modifier.fillMaxWidth().weight(1f), factory = { context ->
            WebView(context).apply {
                // Chiều cao MATCH_PARENT: để mặc định (wrap content) thì khung nhìn của trang cao 0 và bản đồ trắng
                layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                map = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                val view = this
                addJavascriptInterface(object {
                    @JavascriptInterface fun onLocationSelected(lat: Double, lng: Double) {
                        view.post { if (active && lat in -90.0..90.0 && lng in -180.0..180.0) select(null, lat, lng) }
                    }
                }, "AndroidMapBridge")
                // Ghi lỗi JavaScript của trang bản đồ ra logcat (thẻ RoomCyMap) để dễ tìm lỗi
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                        Log.d("RoomCyMap", "${m.message()} (${m.sourceId()}:${m.lineNumber()})"); return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        loaded = true
                    }
                }
                loadDataWithBaseURL("https://roomcy.app", html, "text/html", "UTF-8", null)
            }
        })
        LaunchedEffect(loaded, latitude, longitude) {
            if (loaded) map?.evaluateJavascript("if(window.updateMarker){updateMarker($latitude,$longitude)}", null)
        }
        if (!loaded || searching) LinearProgressIndicator()
        Text(address)
        Text(String.format(locale, "GPS %.4f°, %.4f°", latitude, longitude))
        // Vị trí hiện tại và các điểm gợi ý xếp thành một hàng cuộn ngang cho gọn
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = onGps, label = { Text("Vị trí hiện tại") })
            presets.forEach { (label, lat, lng) ->
                AssistChip(onClick = { select(label, lat, lng) }, label = { Text(label) })
            }
        }
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) { Text(confirmLabel) }
    }
}
