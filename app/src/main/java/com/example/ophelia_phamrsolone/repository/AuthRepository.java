package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.TokenManager;
import com.example.ophelia_phamrsolone.api.dto.AuthRequestDto;
import com.example.ophelia_phamrsolone.api.dto.AuthSessionDto;
import com.example.ophelia_phamrsolone.api.dto.RegisterUserRequestDto;
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Xác thực số điện thoại bằng OTP và tải tài khoản từ backend. */
public class AuthRepository {
    private static final String NETWORK_ERROR = "Không thể kết nối máy chủ. Vui lòng thử lại.";

    public interface AuthCallback {
        void onSuccess(UserInfoDto info);
        void onError(String message);
    }
    public interface OtpCallback {
        void onCodeSent();
        void onError(String message);
    }
    public interface SimpleCallback { void onDone(); }

    private static AuthRepository instance;
    public static synchronized AuthRepository getInstance() {
        if (instance == null) instance = new AuthRepository();
        return instance;
    }

    /** Số đã đổi OTP lấy phiên. Mã chỉ dùng được một lần, nên khi đăng ký lỗi và thử lại thì không xác thực lại. */
    private String verifiedPhone;

    public String normalizePhoneNumber(String phone) {
        String value = phone == null ? "" : phone.trim().replaceAll("[\\s-]", "");
        if (value.startsWith("0")) return "+84" + value.substring(1);
        return value.startsWith("+") ? value : "+84" + value;
    }

    public void sendVerificationCode(String phone, OtpCallback callback) {
        String normalized = normalizePhoneNumber(phone);
        if (!normalized.matches("\\+[1-9][0-9]{8,14}")) {
            callback.onError("Số điện thoại không hợp lệ");
            return;
        }
        ApiClient.getInstance().getAuthApi().sendOtp(AuthRequestDto.otp(normalized, null)).enqueue(new Callback<Void>() {
            @Override public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) callback.onCodeSent();
                else if (response.code() == 429) callback.onError("Bạn yêu cầu mã quá nhanh. Vui lòng thử lại sau.");
                else callback.onError("Không gửi được mã OTP (HTTP " + response.code() + ")");
            }
            @Override public void onFailure(Call<Void> call, Throwable error) { callback.onError(NETWORK_ERROR); }
        });
    }

    private void verify(String phone, String otp, AuthCallback errors, Runnable verified) {
        String normalized = normalizePhoneNumber(phone);
        if (normalized.equals(verifiedPhone) && TokenManager.getInstance().hasToken()) {
            verified.run();
            return;
        }
        if (otp == null || !otp.matches("[0-9]{6}")) {
            errors.onError("Vui lòng nhập mã OTP gồm 6 chữ số");
            return;
        }
        ApiClient.getInstance().getAuthApi().verifyOtp(AuthRequestDto.otp(normalized, otp)).enqueue(new Callback<AuthSessionDto>() {
            @Override public void onResponse(Call<AuthSessionDto> call, Response<AuthSessionDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    TokenManager.getInstance().saveSession(response.body());
                    verifiedPhone = normalized;
                    verified.run();
                } else if (response.code() == 400) {
                    errors.onError("OTP không chính xác hoặc đã hết hạn");
                } else {
                    errors.onError("Không thể xác thực OTP (HTTP " + response.code() + ")");
                }
            }
            @Override public void onFailure(Call<AuthSessionDto> call, Throwable error) { errors.onError(NETWORK_ERROR); }
        });
    }

    public void verifyOtpAndLogin(String otp, String phone, AuthCallback callback) {
        verify(phone, otp, callback, () -> fetchUserInfo(callback));
    }

    public void verifyOtpAndRegister(String otp, String name, String role, String phone, AuthCallback callback) {
        verify(phone, otp, callback, () ->
            ApiClient.getInstance().getUserApi().register(new RegisterUserRequestDto(name, role))
                .enqueue(new Callback<UserInfoDto>() {
                    @Override public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                        // Response đăng ký không có role, nên tải lại thông tin đầy đủ
                        if (response.isSuccessful()) fetchUserInfo(callback);
                        else if (response.code() == 409) callback.onError("Số điện thoại đã được đăng ký. Hãy đăng nhập.");
                        else callback.onError("Đăng ký thất bại (HTTP " + response.code() + ")");
                    }
                    @Override public void onFailure(Call<UserInfoDto> call, Throwable error) { callback.onError(NETWORK_ERROR); }
                }));
    }

    public void fetchUserInfo(AuthCallback callback) {
        ApiClient.getInstance().getUserApi().getUserInfo().enqueue(new Callback<UserInfoDto>() {
            @Override public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                if (response.isSuccessful() && response.body() != null) saveUser(response.body(), callback);
                else callback.onError(response.code() == 403 ? "Số điện thoại chưa đăng ký tài khoản" :
                    "Không thể tải tài khoản (HTTP " + response.code() + ")");
            }
            @Override public void onFailure(Call<UserInfoDto> call, Throwable error) { callback.onError(NETWORK_ERROR); }
        });
    }

    private void saveUser(UserInfoDto info, AuthCallback callback) {
        TokenManager.getInstance().saveUserInfo(info.name, info.role, info.phoneNumber);
        callback.onSuccess(info);
    }

    /** Đăng xuất trên máy ngay; việc thu hồi phiên phía máy chủ không chặn người dùng. */
    public void logout(SimpleCallback callback) {
        String token = TokenManager.getInstance().getToken();
        if (token != null) {
            ApiClient.getInstance().getAuthApi().logout("Bearer " + token).enqueue(new Callback<Void>() {
                @Override public void onResponse(Call<Void> call, Response<Void> response) {}
                @Override public void onFailure(Call<Void> call, Throwable error) {}
            });
        }
        verifiedPhone = null;
        TokenManager.getInstance().clear();
        ApiClient.reset();
        if (callback != null) callback.onDone();
    }
}
