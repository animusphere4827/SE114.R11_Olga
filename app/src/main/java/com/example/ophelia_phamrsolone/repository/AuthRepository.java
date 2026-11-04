package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.TokenManager;
import com.example.ophelia_phamrsolone.api.dto.RegisterUserRequestDto;
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * AuthRepository: Xử lý toàn bộ luồng xác thực với Firebase + Backend Azure.
 *
 * Luồng đăng nhập thực tế:
 * 1. App xác thực số điện thoại qua Firebase OTP.
 * 2. Firebase trả về FirebaseUser và idToken.
 * 3. App gọi users/register (tạo tài khoản lần đầu) hoặc users/info (đăng nhập lại).
 * 4. Backend trả về UserInfo (name, role, phoneNumber).
 * 5. TokenManager lưu idToken để gắn vào mọi request tiếp theo.
 */
public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(UserInfoDto userInfo);
        void onError(String errorMessage);
    }

    private static AuthRepository instance;

    public static AuthRepository getInstance() {
        if (instance == null) instance = new AuthRepository();
        return instance;
    }

    /**
     * Lấy Firebase ID Token hiện tại và lưu vào TokenManager.
     * Sau đó gọi /api/users/info để lấy thông tin user đã đăng ký.
     */
    public void fetchUserInfo(AuthCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onError("Chưa đăng nhập Firebase");
            return;
        }

        user.getIdToken(true).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                callback.onError("Không lấy được Firebase ID Token");
                return;
            }

            String idToken = task.getResult().getToken();
            TokenManager.getInstance().saveToken(idToken);
            ApiClient.reset(); // Reset để ApiClient dùng token mới

            ApiClient.getInstance().getUserApi()
                    .getUserInfo()
                    .enqueue(new Callback<UserInfoDto>() {
                        @Override
                        public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                            if (response.isSuccessful() && response.body() != null) {
                                UserInfoDto info = response.body();
                                TokenManager.getInstance().saveUserInfo(
                                        info.name, info.role, info.phoneNumber);
                                callback.onSuccess(info);
                            } else if (response.code() == 404 || response.code() == 403) {
                                callback.onError("Tài khoản chưa đăng ký. Vui lòng đăng ký mới.");
                            } else {
                                callback.onError("Không lấy được thông tin tài khoản (HTTP " + response.code() + ")");
                            }
                        }

                        @Override
                        public void onFailure(Call<UserInfoDto> call, Throwable t) {
                            callback.onError("Lỗi kết nối: " + t.getMessage());
                        }
                    });
        });
    }

    /**
     * Đăng ký tài khoản mới sau khi xác thực Firebase OTP thành công.
     */
    public void register(String name, String role, AuthCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onError("Chưa xác thực Firebase OTP");
            return;
        }

        user.getIdToken(true).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                callback.onError("Không lấy được Firebase ID Token");
                return;
            }

            String idToken = task.getResult().getToken();
            TokenManager.getInstance().saveToken(idToken);
            ApiClient.reset();

            ApiClient.getInstance().getUserApi()
                    .register(new RegisterUserRequestDto(name, role))
                    .enqueue(new Callback<UserInfoDto>() {
                        @Override
                        public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                            if (response.isSuccessful() && response.body() != null) {
                                UserInfoDto info = response.body();
                                TokenManager.getInstance().saveUserInfo(
                                        info.name, info.role, info.phoneNumber);
                                callback.onSuccess(info);
                            } else if (response.code() == 409) {
                                callback.onError("Số điện thoại đã được đăng ký.");
                            } else {
                                callback.onError("Đăng ký thất bại (HTTP " + response.code() + ")");
                            }
                        }

                        @Override
                        public void onFailure(Call<UserInfoDto> call, Throwable t) {
                            callback.onError("Lỗi kết nối: " + t.getMessage());
                        }
                    });
        });
    }

    /** Đăng xuất: Xóa token và phiên Firebase */
    public void logout() {
        TokenManager.getInstance().clear();
        ApiClient.reset();
        FirebaseAuth.getInstance().signOut();
    }
}
