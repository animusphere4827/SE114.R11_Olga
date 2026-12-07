package com.example.ophelia_phamrsolone.zalopay

import android.app.Activity
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentDialog
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.NumberFormat
import java.util.Locale

internal object SandboxCheckout {
    @JvmStatic
    fun show(activity: Activity, url: String?, transaction: String?, amount: Long, listener: ZaloPayHelper.ZaloPayPaymentListener?) {
        val dialog = ComponentDialog(activity)
        fun finish(success: Boolean) {
            if (!dialog.isShowing) return
            dialog.dismiss()
            if (success) listener?.onPaymentSuccess(transaction) else listener?.onPaymentCanceled()
        }
        dialog.setCancelable(false)
        val checkout = ComposeView(activity)
        dialog.setContentView(checkout)
        checkout.setContent {
            MaterialTheme {
                Surface {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Thanh toán ZaloPay", style = MaterialTheme.typography.titleLarge)
                        Text("Mã giao dịch: " + transaction.orEmpty())
                        Text(NumberFormat.getNumberInstance(Locale("vi", "VN")).format(amount) + " ₫")
                        if (!url.isNullOrBlank()) {
                            var loading by remember { mutableStateOf(true) }
                            if (loading) LinearProgressIndicator()
                            AndroidView(modifier = Modifier.fillMaxWidth().height(280.dp), factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) { loading = false }
                                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                            val uri = request.url
                                            if (request.isForMainFrame && uri.scheme.equals("demozpdk", true) && uri.host.equals("app", true)) {
                                                when (uri.getQueryParameter("status")) {
                                                    "1", "success" -> finish(true)
                                                    "4", "cancel" -> finish(false)
                                                    else -> {
                                                        dialog.dismiss()
                                                        listener?.onPaymentError(uri.getQueryParameter("error") ?: "Thanh toán thất bại")
                                                    }
                                                }
                                                return true
                                            }
                                            return uri.scheme !in listOf("https", "http")
                                        }
                                    }
                                    loadUrl(url)
                                }
                            }, onRelease = { it.destroy() })
                        }
                        TextButton(onClick = { finish(false) }) { Text("Hủy giao dịch") }
                    }
                }
            }
        }
        dialog.show()
    }
}
