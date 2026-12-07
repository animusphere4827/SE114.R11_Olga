package com.example.ophelia_phamrsolone.repository;

import android.app.Activity;
import androidx.annotation.NonNull;
import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.TokenManager;
import com.example.ophelia_phamrsolone.api.dto.DeviceTokenRequestDto;
import com.example.ophelia_phamrsolone.api.dto.RegisterUserRequestDto;
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.messaging.FirebaseMessaging;
import java.util.concurrent.TimeUnit;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Xác thực số điện thoại bằng Firebase và tải tài khoản từ backend. */
public class AuthRepository {
    public interface AuthCallback {
        void onSuccess(UserInfoDto info);
        void onError(String message);
    }
    public interface OtpCallback {
        void onCodeSent(String verificationId);
        void onVerificationSuccess(FirebaseUser user);
        void onError(String message);
    }
    public interface SimpleCallback { void onDone(); }

    private static AuthRepository instance;
    public static synchronized AuthRepository getInstance() {
        if (instance == null) instance = new AuthRepository();
        return instance;
    }

    public String normalizePhoneNumber(String phone) {
        String value = phone == null ? "" : phone.trim().replaceAll("[\\s-]", "");
        if (value.startsWith("0")) return "+84" + value.substring(1);
        return value.startsWith("+") ? value : "+84" + value;
    }

    public void sendVerificationCode(Activity activity, String phone, OtpCallback callback) {
        String normalized = normalizePhoneNumber(phone);
        if (!normalized.matches("\\+[1-9][0-9]{8,14}")) {
            callback.onError("Số điện thoại không hợp lệ");
            return;
        }
        try {
            PhoneAuthProvider.verifyPhoneNumber(PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                .setPhoneNumber(normalized)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        FirebaseAuth.getInstance().signInWithCredential(credential)
                            .addOnCompleteListener(activity, task -> {
                                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                                if (task.isSuccessful() && user != null) callback.onVerificationSuccess(user);
                                else callback.onError("Không thể xác thực số điện thoại");
                            });
                    }
                    @Override public void onVerificationFailed(@NonNull FirebaseException error) {
                        callback.onError(error.getLocalizedMessage());
                    }
                    @Override public void onCodeSent(@NonNull String id, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        callback.onCodeSent(id);
                    }
                }).build());
        } catch (Exception error) {
            callback.onError(error.getLocalizedMessage());
        }
    }

    private interface VerifiedCallback { void onVerified(FirebaseUser user); }

    private void verify(Activity activity, String id, String otp, String phone, AuthCallback errors, VerifiedCallback verified) {
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (id == null && current != null && normalizePhoneNumber(phone).equals(current.getPhoneNumber())) {
            verified.onVerified(current);
            return;
        }
        if (id == null || otp == null || !otp.matches("[0-9]{6}")) {
            errors.onError("Vui lòng gửi và nhập mã OTP gồm 6 chữ số");
            return;
        }
        try {
            PhoneAuthCredential credential = PhoneAuthProvider.getCredential(id, otp);
            FirebaseAuth.getInstance().signInWithCredential(credential).addOnCompleteListener(activity, task -> {
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (task.isSuccessful() && user != null) verified.onVerified(user);
                else errors.onError("OTP không chính xác hoặc đã hết hạn");
            });
        } catch (Exception error) {
            errors.onError(error.getLocalizedMessage());
        }
    }

    public void completeSignIn(FirebaseUser user, AuthCallback callback) {
        user.getIdToken(true).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null || task.getResult().getToken() == null) {
                callback.onError("Không lấy được token Firebase");
                return;
            }
            TokenManager.getInstance().saveToken(task.getResult().getToken());
            fetchUserInfo(callback);
        });
    }

    public void verifyOtpAndLogin(Activity activity, String id, String otp, String phone, AuthCallback callback) {
        verify(activity, id, otp, phone, callback, user -> completeSignIn(user, callback));
    }

    public void verifyOtpAndRegister(Activity activity, String id, String otp, String name, String role, String phone, AuthCallback callback) {
        verify(activity, id, otp, phone, callback, user -> {
            user.getIdToken(true).addOnCompleteListener(task -> {
                if (!task.isSuccessful() || task.getResult() == null || task.getResult().getToken() == null) {
                    callback.onError("Không lấy được token Firebase");
                    return;
                }
                TokenManager.getInstance().saveToken(task.getResult().getToken());
                ApiClient.getInstance().getUserApi().register(new RegisterUserRequestDto(name, role))
                    .enqueue(new Callback<UserInfoDto>() {
                        @Override public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                            if (response.isSuccessful() && response.body() != null) saveUser(response.body(), callback);
                            else callback.onError("Đăng ký thất bại (HTTP " + response.code() + ")");
                        }
                        @Override public void onFailure(Call<UserInfoDto> call, Throwable error) {
                            callback.onError("Không thể kết nối máy chủ. Vui lòng thử lại.");
                        }
                    });
            });
        });
    }

    public void fetchUserInfo(AuthCallback callback) {
        ApiClient.getInstance().getUserApi().getUserInfo().enqueue(new Callback<UserInfoDto>() {
            @Override public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                if (response.isSuccessful() && response.body() != null) saveUser(response.body(), callback);
                else callback.onError(response.code() == 404 ? "Số điện thoại chưa đăng ký tài khoản" :
                    "Không thể tải tài khoản (HTTP " + response.code() + ")");
            }
            @Override public void onFailure(Call<UserInfoDto> call, Throwable error) {
                callback.onError("Không thể kết nối máy chủ. Vui lòng thử lại.");
            }
        });
    }

    private void saveUser(UserInfoDto info, AuthCallback callback) {
        TokenManager.getInstance().saveUserInfo(info.name, info.role, info.phoneNumber);
        registerDeviceToken();
        callback.onSuccess(info);
    }

    public void registerDeviceToken() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            TokenManager.getInstance().saveFcmToken(token);
            ApiClient.getInstance().getUserApi().addDeviceToken(new DeviceTokenRequestDto(token))
                .enqueue(new Callback<Void>() {
                    @Override public void onResponse(Call<Void> call, Response<Void> response) {}
                    @Override public void onFailure(Call<Void> call, Throwable error) {}
                });
        });
    }

    public void logout(SimpleCallback callback) {
        String token = TokenManager.getInstance().getFcmToken();
        if (token == null || token.isEmpty()) {
            finishLogout(callback);
            return;
        }
        ApiClient.getInstance().getUserApi().removeDeviceToken(token).enqueue(new Callback<Void>() {
            @Override public void onResponse(Call<Void> call, Response<Void> response) { finishLogout(callback); }
            @Override public void onFailure(Call<Void> call, Throwable error) { finishLogout(callback); }
        });
    }

    private void finishLogout(SimpleCallback callback) {
        FirebaseAuth.getInstance().signOut();
        TokenManager.getInstance().clear();
        ApiClient.reset();
        if (callback != null) callback.onDone();
    }
}
