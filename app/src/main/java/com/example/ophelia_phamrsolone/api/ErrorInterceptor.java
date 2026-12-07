package com.example.ophelia_phamrsolone.api;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Interceptor xử lý lỗi HTTP chung:
 * - 401 Unauthorized: Hết hạn token, tự động xóa phiên đăng nhập
 * - 403 Forbidden: Không có quyền truy cập
 * - 404 Not Found: Tài nguyên không tồn tại
 * - 500+ Internal Server Error: Lỗi server phía Azure
 */
public class ErrorInterceptor implements Interceptor {

    private static final String TAG = "ErrorInterceptor";

    public interface OnSessionExpiredListener {
        void onSessionExpired();
    }

    private static OnSessionExpiredListener sessionExpiredListener;

    public static void setOnSessionExpiredListener(OnSessionExpiredListener listener) {
        sessionExpiredListener = listener;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        Response response;

        try {
            response = chain.proceed(request);
        } catch (IOException e) {
            Log.e(TAG, "Lỗi kết nối mạng: " + e.getMessage());
            throw new IOException("Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối mạng.", e);
        }

        int code = response.code();
        if (code == 401 && request.header("Authorization") != null
                && request.header("Authorization").equals("Bearer " + TokenManager.getInstance().getToken())) {
            Log.w(TAG, "401 Unauthorized: Phiên làm việc đã hết hạn hoặc chưa đăng nhập.");
            try {
                TokenManager.getInstance().clear();
                com.google.firebase.auth.FirebaseAuth.getInstance().signOut();
            } catch (Exception ignored) {}

            if (sessionExpiredListener != null) {
                new Handler(Looper.getMainLooper()).post(() -> sessionExpiredListener.onSessionExpired());
            }
        } else if (code == 403) {
            Log.w(TAG, "403 Forbidden: Bạn không có quyền thực hiện thao tác này.");
        } else if (code >= 500) {
            Log.e(TAG, "Lỗi máy chủ " + code + ": Server Azure đang gặp sự cố.");
        }

        return response;
    }
}
