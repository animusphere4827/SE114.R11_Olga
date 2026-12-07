package com.example.ophelia_phamrsolone.ui

import android.location.Address
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnButton("Quay lại", onBack)
        Text("Chọn địa chỉ giao hàng", style = MaterialTheme.typography.headlineSmall)
        Row {
            OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Tìm địa chỉ") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { search() }))
            TextButton(enabled = !searching, onClick = search) { Text("Tìm") }
        }
        if (error) Text("Không tìm thấy địa chỉ")
        AndroidView(modifier = Modifier.fillMaxWidth().height(280.dp), factory = { context ->
            WebView(context).apply {
                map = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                val view = this
                addJavascriptInterface(object {
                    @JavascriptInterface fun onLocationSelected(lat: Double, lng: Double) {
                        view.post { if (active && lat in -90.0..90.0 && lng in -180.0..180.0) select(null, lat, lng) }
                    }
                }, "AndroidMapBridge")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) { loaded = true }
                }
                loadDataWithBaseURL("https://openstreetmap.org", html, "text/html", "UTF-8", null)
            }
        })
        LaunchedEffect(loaded, latitude, longitude) {
            if (loaded) map?.evaluateJavascript("if(window.updateMarker){updateMarker($latitude,$longitude)}", null)
        }
        if (!loaded || searching) LinearProgressIndicator()
        Text(address)
        Text(String.format(locale, "GPS %.4f°, %.4f°", latitude, longitude))
        TextButton(onClick = onGps) { Text("Dùng vị trí hiện tại") }
        listOf(Triple("12 Nguyễn Văn Bảo, P.4, Gò Vấp, TP.HCM", 10.8222, 106.6875),
            Triple("227 Nguyễn Văn Cừ, P.4, Q.5, TP.HCM", 10.7626, 106.6823),
            Triple("45 Phan Văn Trị, P.7, Gò Vấp, TP.HCM", 10.8285, 106.6890)).forEach { (label, lat, lng) ->
            TextButton(onClick = { select(label, lat, lng) }) { Text(label) }
        }
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) { Text("Xác nhận địa chỉ") }
    }
}
