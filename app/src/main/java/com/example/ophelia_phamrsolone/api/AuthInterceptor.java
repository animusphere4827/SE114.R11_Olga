package com.example.ophelia_phamrsolone.api;

import androidx.annotation.NonNull;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Interceptor tự động đính kèm Bearer Token vào header Authorization cho mọi request gọi lên Backend.
 */
public class AuthInterceptor implements Interceptor {

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        Request.Builder builder = original.newBuilder()
                .header("Accept", "application/json");

        try {
            TokenManager tokenManager = TokenManager.getInstance();
            if (tokenManager != null && tokenManager.hasToken()) {
                builder.header("Authorization", "Bearer " + tokenManager.getToken());
            }
        } catch (IllegalStateException ignored) {
            // TokenManager chưa init, tiếp tục gửi request public
        }

        return chain.proceed(builder.build());
    }
}
