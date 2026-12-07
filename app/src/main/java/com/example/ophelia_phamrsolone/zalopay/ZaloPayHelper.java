package com.example.ophelia_phamrsolone.zalopay;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.util.Log;
import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayResponseDto;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Mọi giao dịch được tạo cho đơn đã lưu trên backend. */
public final class ZaloPayHelper {
    private static ZaloPayHelper instance;
    private ZaloPayPaymentListener activePaymentListener;
    private String currentAppTransId;

    public interface ZaloPayOrderCallback {
        void onSuccess(String token, String url, String transaction);
        void onError(String message);
    }
    public interface ZaloPayPaymentListener {
        void onPaymentSuccess(String transaction);
        void onPaymentCanceled();
        void onPaymentError(String message);
    }
    private ZaloPayHelper() {}
    public static synchronized ZaloPayHelper getInstance() {
        if (instance == null) instance = new ZaloPayHelper();
        return instance;
    }

    public static String generateAppTransId(long orderId) {
        String day = new SimpleDateFormat("yyMMdd", Locale.US).format(new Date());
        return String.format(Locale.US, "%s_%d_%06d", day, orderId, System.currentTimeMillis() % 1000000);
    }

    public void createOrder(long id, long amount, String description, ZaloPayOrderCallback callback) {
        ApiClient.getInstance().getPaymentApi().createZaloPayOrder(new CreateZaloPayRequestDto(id))
            .enqueue(new retrofit2.Callback<CreateZaloPayResponseDto>() {
                @Override public void onResponse(retrofit2.Call<CreateZaloPayResponseDto> call,
                                                  retrofit2.Response<CreateZaloPayResponseDto> response) {
                    CreateZaloPayResponseDto dto = response.body();
                    if (response.isSuccessful() && dto != null && dto.zpTransToken != null && !dto.zpTransToken.isEmpty()) {
                        currentAppTransId = dto.appTransId;
                        callback.onSuccess(dto.zpTransToken, dto.orderUrl, dto.appTransId);
                    } else callback.onError("Không thể mở thanh toán (HTTP " + response.code() + "). Đơn đã lưu, bạn có thể thử lại.");
                }
                @Override public void onFailure(retrofit2.Call<CreateZaloPayResponseDto> call, Throwable error) {
                    callback.onError("Mất kết nối khi tạo thanh toán. Vui lòng thử lại từ chi tiết đơn.");
                }
            });
    }

    public void startPayment(Activity activity, String token, String url, String transaction,
                             long amount, ZaloPayPaymentListener listener) {
        activePaymentListener = listener;
        currentAppTransId = transaction;
        if (isZaloPayInstalled(activity)) {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("zalopay://launch/payment").buildUpon().appendQueryParameter("token", token).build()));
                return;
            } catch (Exception error) {
                Log.w("ZaloPay", "Không mở được ứng dụng thanh toán", error);
            }
        }
        if (url == null || !url.startsWith("https://")) {
            listener.onPaymentError("Máy chủ chưa trả đường dẫn thanh toán hợp lệ");
            return;
        }
        SandboxCheckout.show(activity, url, transaction, amount, listener);
    }

    public static boolean isZaloPayInstalled(Context context) {
        for (String name : new String[] {"com.vng.zalopay", "com.vng.zalopay.sb"}) {
            try { context.getPackageManager().getPackageInfo(name, 0); return true; }
            catch (PackageManager.NameNotFoundException ignored) {}
        }
        return false;
    }

    public boolean handleDeepLink(Intent intent, ZaloPayPaymentListener listener) {
        Uri data = intent == null ? null : intent.getData();
        if (data == null || !"demozpdk".equalsIgnoreCase(data.getScheme())) return false;
        ZaloPayPaymentListener target = activePaymentListener != null ? activePaymentListener : listener;
        if (target == null) return true;
        String transaction = data.getQueryParameter("apptransid");
        if (transaction != null && !transaction.equals(currentAppTransId)) return true;
        String status = data.getQueryParameter("status");
        activePaymentListener = null;
        if ("1".equals(status) || "success".equalsIgnoreCase(status)) target.onPaymentSuccess(currentAppTransId);
        else if ("4".equals(status) || "cancel".equalsIgnoreCase(status)) target.onPaymentCanceled();
        else target.onPaymentError(data.getQueryParameter("error") == null ? "Thanh toán chưa hoàn tất" : data.getQueryParameter("error"));
        return true;
    }
}
