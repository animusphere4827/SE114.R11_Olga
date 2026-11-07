package com.example.ophelia_phamrsolone.zalopay;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.example.ophelia_phamrsolone.R;
import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayResponseDto;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * F16: ZaloPayHelper – Tích hợp ZaloPay Sandbox:
 * 1. Tạo đơn giao dịch ZaloPay (Backend live / Client Sandbox fallback).
 * 2. Mở App ZaloPay Sandbox hoặc Web Checkout trực tiếp.
 * 3. Bắt Deep Link demozpdk://app khi thanh toán hoàn tất.
 */
public final class ZaloPayHelper {

    private static final String TAG = "ZaloPayHelper";
    private static ZaloPayHelper instance;

    private ZaloPayPaymentListener activePaymentListener;
    private String currentAppTransId;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    public interface ZaloPayOrderCallback {
        void onSuccess(String zpTransToken, String orderUrl, String appTransId);
        void onError(String message);
    }

    public interface ZaloPayPaymentListener {
        void onPaymentSuccess(String appTransId);
        void onPaymentCanceled();
        void onPaymentError(String message);
    }

    private ZaloPayHelper() {}

    public static synchronized ZaloPayHelper getInstance() {
        if (instance == null) instance = new ZaloPayHelper();
        return instance;
    }

    /**
     * Tạo mã app_trans_id hợp lệ theo định dạng ZaloPay v2: yymmdd_orderId_xxx
     */
    public static String generateAppTransId(long orderId) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyMMdd", Locale.getDefault());
        String datePrefix = sdf.format(new Date());
        long randomSuffix = System.currentTimeMillis() % 1_000_000;
        return String.format(Locale.getDefault(), "%s_%d_%06d", datePrefix, orderId, randomSuffix);
    }

    /**
     * Bước 1: Yêu cầu tạo mã thanh toán ZaloPay Sandbox (Thử qua Backend trước, fallback Client)
     */
    public void createOrder(long shippingInfoId, long amount, String description, ZaloPayOrderCallback callback) {
        // Thử gọi qua Backend trước
        ApiClient.getInstance().getPaymentApi()
                .createZaloPayOrder(new CreateZaloPayRequestDto(shippingInfoId))
                .enqueue(new retrofit2.Callback<CreateZaloPayResponseDto>() {
                    @Override
                    public void onResponse(retrofit2.Call<CreateZaloPayResponseDto> call,
                                           retrofit2.Response<CreateZaloPayResponseDto> response) {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().zpTransToken != null
                                && !response.body().zpTransToken.isEmpty()) {
                            CreateZaloPayResponseDto dto = response.body();
                            currentAppTransId = dto.appTransId;
                            callback.onSuccess(dto.zpTransToken, dto.orderUrl, dto.appTransId);
                        } else {
                            // Fallback sang tạo đơn trực tiếp từ Client Sandbox
                            createOrderDirectSandbox(shippingInfoId, amount, description, callback);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<CreateZaloPayResponseDto> call, Throwable t) {
                        Log.w(TAG, "Backend ZaloPay create error, falling back to direct sandbox: " + t.getMessage());
                        createOrderDirectSandbox(shippingInfoId, amount, description, callback);
                    }
                });
    }

    /**
     * Tạo đơn trực tiếp lên ZaloPay Sandbox API v2 (UC06 trong WORKFLOW)
     */
    private void createOrderDirectSandbox(long orderId, long amount, String description, ZaloPayOrderCallback callback) {
        long appTime = System.currentTimeMillis();
        String appTransId = generateAppTransId(orderId);
        currentAppTransId = appTransId;
        String appUser = "CrypterFood_User";
        String embedData = "{\"shippingInfoId\":" + orderId + "}";
        String items = "[{\"id\":" + orderId + ",\"name\":\"Don hang CrypterFood #" + orderId + "\"}]";

        // Chuỗi ký MAC v2: appid|app_trans_id|appuser|amount|apptime|embeddata|item
        String macData = AppInfo.APP_ID + "|" + appTransId + "|" + appUser + "|" + amount + "|"
                + appTime + "|" + embedData + "|" + items;
        String mac = HMacUtil.hmacSHA256Hex(AppInfo.KEY1, macData);

        FormBody formBody = new FormBody.Builder()
                .add("app_id", String.valueOf(AppInfo.APP_ID))
                .add("app_user", appUser)
                .add("app_time", String.valueOf(appTime))
                .add("amount", String.valueOf(amount))
                .add("app_trans_id", appTransId)
                .add("embed_data", embedData)
                .add("item", items)
                .add("description", description != null ? description : "CrypterFood - Thanh toan don hang #" + orderId)
                .add("bank_code", "")
                .add("mac", mac)
                .build();

        Request request = new Request.Builder()
                .url(AppInfo.URL_CREATE_ORDER)
                .post(formBody)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mainHandler.post(() -> callback.onError("Lỗi kết nối ZaloPay Sandbox: " + e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    mainHandler.post(() -> callback.onError("ZaloPay phản hồi HTTP " + response.code()));
                    return;
                }
                String respBody = response.body() != null ? response.body().string() : "";
                try {
                    JSONObject json = new JSONObject(respBody);
                    int returnCode = json.optInt("return_code", -1);
                    if (returnCode == 1) {
                        String zpTransToken = json.optString("zp_trans_token", "");
                        String orderUrl = json.optString("order_url", "");
                        mainHandler.post(() -> callback.onSuccess(zpTransToken, orderUrl, appTransId));
                    } else {
                        String errMsg = json.optString("return_message", "Giao dịch không thành công");
                        String subMsg = json.optString("sub_return_message", "");
                        mainHandler.post(() -> callback.onError("ZaloPay: " + (subMsg.isEmpty() ? errMsg : subMsg)));
                    }
                } catch (Exception e) {
                    mainHandler.post(() -> callback.onError("Lỗi phân tích phản hồi ZaloPay: " + e.getMessage()));
                }
            }
        });
    }

    /**
     * Bước 2: Khởi chạy thanh toán (Mở App ZaloPay nếu có hoặc mở Web Dialog Sandbox)
     */
    public void startPayment(Activity activity, String zpTransToken, String orderUrl,
                             String appTransId, long amount, ZaloPayPaymentListener listener) {
        this.activePaymentListener = listener;
        this.currentAppTransId = appTransId;

        boolean appInstalled = isZaloPayInstalled(activity);
        if (appInstalled) {
            // Mở App ZaloPay qua Deeplink chính thức
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("zalopay://launch/payment?token=" + zpTransToken));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(intent);
                return;
            } catch (Exception e) {
                Log.w(TAG, "Không mở được App ZaloPay, chuyển sang Web Checkout", e);
            }
        }

        // Nếu không có App hoặc đang chạy trên máy ảo: hiển thị Dialog Sandbox Gateway
        showSandboxPaymentDialog(activity, zpTransToken, orderUrl, appTransId, amount, listener);
    }

    /** Kiểm tra thiết bị có cài ZaloPay hoặc ZaloPay Sandbox */
    public static boolean isZaloPayInstalled(Context context) {
        PackageManager pm = context.getPackageManager();
        try {
            pm.getPackageInfo("com.vng.zalopay", 0);
            return true;
        } catch (PackageManager.NameNotFoundException ignored) {}
        try {
            pm.getPackageInfo("com.vng.zalopay.sb", 0);
            return true;
        } catch (PackageManager.NameNotFoundException ignored) {}
        try {
            pm.getPackageInfo("com.zing.zalo", 0);
            return true;
        } catch (PackageManager.NameNotFoundException ignored) {}
        return false;
    }

    /**
     * Hiển thị Hộp thoại Thanh toán ZaloPay Sandbox (WebView Checkout + Giả lập Test 1-Chạm)
     */
    private void showSandboxPaymentDialog(Activity activity, String zpTransToken, String orderUrl,
                                          String appTransId, long amount, ZaloPayPaymentListener listener) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_zalopay_sandbox);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView tvTitle = dialog.findViewById(R.id.tv_zalopay_trans_id);
        TextView tvAmount = dialog.findViewById(R.id.tv_zalopay_amount);
        WebView webView = dialog.findViewById(R.id.wv_zalopay_gateway);
        ProgressBar progressBar = dialog.findViewById(R.id.pb_zalopay_loading);
        Button btnSimulateSuccess = dialog.findViewById(R.id.btn_zalopay_simulate_success);
        Button btnCancel = dialog.findViewById(R.id.btn_zalopay_cancel);

        if (tvTitle != null) tvTitle.setText("Mã giao dịch: " + appTransId);
        if (tvAmount != null) tvAmount.setText(String.format(Locale.getDefault(), "%,d ₫", amount));

        // Cấu hình WebView hiển thị cổng thanh toán Sandbox nếu có orderUrl
        if (webView != null && orderUrl != null && !orderUrl.isEmpty()) {
            WebSettings webSettings = webView.getSettings();
            webSettings.setJavaScriptEnabled(true);
            webSettings.setDomStorageEnabled(true);
            webView.setVisibility(View.VISIBLE);

            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                }

                @Override
                public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                    Uri uri = request.getUrl();
                    if (uri != null && uri.getScheme() != null) {
                        if (uri.getScheme().equalsIgnoreCase("demozpdk")
                                || uri.toString().contains("zalopay://")) {
                            dialog.dismiss();
                            handlePaymentSuccess(appTransId, listener);
                            return true;
                        }
                    }
                    return false;
                }
            });
            webView.loadUrl(orderUrl);
        } else {
            if (progressBar != null) progressBar.setVisibility(View.GONE);
        }

        // Nút giả lập thanh toán Sandbox (Dành cho máy ảo hoặc kiểm thử nhanh)
        if (btnSimulateSuccess != null) {
            btnSimulateSuccess.setOnClickListener(v -> {
                dialog.dismiss();
                handlePaymentSuccess(appTransId, listener);
            });
        }

        // Nút hủy thanh toán
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                dialog.dismiss();
                if (listener != null) listener.onPaymentCanceled();
            });
        }

        dialog.setCancelable(false);
        dialog.show();
    }

    private void handlePaymentSuccess(String transId, ZaloPayPaymentListener listener) {
        if (listener != null) {
            listener.onPaymentSuccess(transId);
        }
    }

    /**
     * Bước 3: Xử lý Deep Link khi ZaloPay app trả về app qua demozpdk://app
     */
    public boolean handleDeepLink(Intent intent, ZaloPayPaymentListener listener) {
        if (intent == null || intent.getData() == null) return false;
        Uri data = intent.getData();
        if ("demozpdk".equalsIgnoreCase(data.getScheme())) {
            String status = data.getQueryParameter("status");
            String appTransId = data.getQueryParameter("apptransid");
            if (appTransId == null || appTransId.isEmpty()) {
                appTransId = currentAppTransId;
            }

            if ("1".equals(status) || "success".equalsIgnoreCase(status)) {
                if (listener != null) listener.onPaymentSuccess(appTransId);
                else if (activePaymentListener != null) activePaymentListener.onPaymentSuccess(appTransId);
            } else if ("4".equals(status) || "cancel".equalsIgnoreCase(status)) {
                if (listener != null) listener.onPaymentCanceled();
                else if (activePaymentListener != null) activePaymentListener.onPaymentCanceled();
            } else {
                String error = data.getQueryParameter("error");
                if (listener != null) listener.onPaymentError(error != null ? error : "Thanh toán thất bại");
                else if (activePaymentListener != null) activePaymentListener.onPaymentError(error != null ? error : "Thanh toán thất bại");
            }
            return true;
        }
        return false;
    }
}
