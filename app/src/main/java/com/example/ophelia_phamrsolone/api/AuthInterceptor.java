package com.example.ophelia_phamrsolone.api;

import androidx.annotation.NonNull;
import com.example.ophelia_phamrsolone.api.dto.AuthRequestDto;
import com.example.ophelia_phamrsolone.api.dto.AuthSessionDto;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Gắn access token vào request và tự làm mới khi token sắp hết hạn. */
public class AuthInterceptor implements Interceptor {
    private static final long REFRESH_BEFORE_SECONDS = 60;
    /** Refresh token chỉ dùng được một lần nên mỗi lúc chỉ một request được làm mới. */
    private static final Object REFRESH_LOCK = new Object();

    private final AuthApiService authApi;

    public AuthInterceptor(AuthApiService authApi) {
        this.authApi = authApi;
    }

    @NonNull @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request.Builder request = chain.request().newBuilder().header("Accept", "application/json");
        String token = validToken();
        if (token != null) request.header("Authorization", "Bearer " + token);
        return chain.proceed(request.build());
    }

    private String validToken() throws IOException {
        TokenManager session = TokenManager.getInstance();
        if (!session.expiresWithin(REFRESH_BEFORE_SECONDS)) return session.getToken();
        synchronized (REFRESH_LOCK) {
            // Request khác có thể vừa làm mới, hoặc người dùng vừa đăng xuất, trong lúc chờ khóa
            if (!session.expiresWithin(REFRESH_BEFORE_SECONDS)) return session.getToken();
            String refreshToken = session.getRefreshToken();
            if (refreshToken == null) return session.getToken();

            retrofit2.Response<AuthSessionDto> response = authApi.refresh(AuthRequestDto.refresh(refreshToken)).execute();
            if (response.isSuccessful() && response.body() != null) {
                session.replaceSession(refreshToken, response.body());
            } else if (response.code() != 401) {
                throw new IOException("Không thể làm mới phiên đăng nhập. Vui lòng thử lại.");
            }
            // 401: phiên đã bị thu hồi. Gửi tiếp token cũ để ErrorInterceptor xử lý đăng xuất.
            return session.getToken();
        }
    }
}
