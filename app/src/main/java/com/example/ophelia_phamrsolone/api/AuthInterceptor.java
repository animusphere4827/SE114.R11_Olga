package com.example.ophelia_phamrsolone.api;

import androidx.annotation.NonNull;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {
    @NonNull @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request.Builder request = chain.request().newBuilder().header("Accept", "application/json");
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            try {
                String token = Tasks.await(user.getIdToken(false), 15, TimeUnit.SECONDS).getToken();
                if (token == null) throw new IOException("Không lấy được token Firebase");
                TokenManager.getInstance().saveToken(token);
                request.header("Authorization", "Bearer " + token);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IOException("Đã hủy xác thực", error);
            } catch (Exception error) {
                throw new IOException("Không thể làm mới phiên đăng nhập. Vui lòng thử lại.", error);
            }
        }
        return chain.proceed(request.build());
    }
}
