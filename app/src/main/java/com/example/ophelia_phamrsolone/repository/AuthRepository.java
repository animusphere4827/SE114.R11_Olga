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

/** Đăng nhập / đăng ký bằng email + mật khẩu và tải tài khoản từ backend. */
public class AuthRepository {
    private static final String NETWORK_ERROR = "Không thể kết nối máy chủ. Vui lòng thử lại.";
    private static final String EMAIL_PATTERN = "[^\\s@]+@[^\\s@]+\\.[^\\s@]+";

    public interface AuthCallback {
        void onSuccess(UserInfoDto info);
        void onError(String message);
    }
    public interface SimpleCallback { void onDone(); }

    private static AuthRepository instance;
    public static synchronized AuthRepository getInstance() {
        if (instance == null) instance = new AuthRepository();
        return instance;
    }

    public String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    /** "+84 912-345-678" → "0912345678". Trả null nếu không phải SĐT Việt Nam hợp lệ. */
    public String normalizePhoneNumber(String phone) {
        String value = phone == null ? "" : phone.trim().replaceAll("[\\s.-]", "");
        if (value.startsWith("+84")) value = "0" + value.substring(3);
        else if (value.startsWith("84") && value.length() >= 11) value = "0" + value.substring(2);
        return value.matches("0[0-9]{9,10}") ? value : null;
    }

    /** Trả thông báo lỗi nếu email / mật khẩu không hợp lệ, null nếu hợp lệ. */
    String validate(String email, String password) {
        if (email.length() > 254 || !email.matches(EMAIL_PATTERN)) return "Email không hợp lệ";
        if (password == null || password.length() < 6) return "Mật khẩu phải có ít nhất 6 ký tự";
        if (password.length() > 72) return "Mật khẩu tối đa 72 ký tự";
        return null;
    }

    public static boolean isOwnerRole(String role) {
        return "Owner".equalsIgnoreCase(role) || "Admin".equalsIgnoreCase(role);
    }

    static boolean isKnownRole(String role) {
        return "User".equalsIgnoreCase(role) || isOwnerRole(role);
    }

    /** requestedRole != null khi đang đăng ký: hồ sơ có sẵn mang vai trò khác thì không cho vào. */
    private AuthCallback sessionCallback(AuthCallback callback, String requestedRole) {
        return new AuthCallback() {
            @Override public void onSuccess(UserInfoDto info) {
                if (requestedRole != null && !requestedRole.equalsIgnoreCase(info.role)) {
                    onError("Email này đã có tài khoản. Vui lòng đăng nhập.");
                    return;
                }
                callback.onSuccess(info);
            }

            @Override public void onError(String message) {
                // Không để phiên chưa xác nhận được tự đăng nhập khi mở lại ứng dụng.
                TokenManager.getInstance().clear();
                callback.onError(message);
            }
        };
    }

    public void login(String email, String password, AuthCallback callback) {
        String normalized = normalizeEmail(email);
        String invalid = validate(normalized, password);
        if (invalid != null) { callback.onError(invalid); return; }
        signIn(normalized, password, callback, () -> fetchUserInfo(sessionCallback(callback, null)));
    }

    /**
     * Tạo tài khoản Supabase rồi tạo hồ sơ trong backend.
     * Nếu email đã có tài khoản Supabase nhưng chưa có hồ sơ (lần trước đăng ký dở) thì đăng nhập lại và tạo hồ sơ tiếp.
     */
    public void register(String email, String password, String name, String phone, AuthCallback callback) {
        register(email, password, name, phone, "User", callback);
    }

    /** role: "User" (người thuê) hoặc "Owner" (chủ trọ). */
    public void register(String email, String password, String name, String phone, String role, AuthCallback callback) {
        if (!isKnownRole(role) || "Admin".equalsIgnoreCase(role)) { callback.onError("Vai trò không hợp lệ"); return; }
        String normalized = normalizeEmail(email);
        String invalid = validate(normalized, password);
        if (invalid != null) { callback.onError(invalid); return; }
        if (name == null || name.trim().isEmpty()) { callback.onError("Vui lòng nhập họ và tên"); return; }
        String phoneNumber = normalizePhoneNumber(phone);
        if (phoneNumber == null) { callback.onError("Nhập số điện thoại Việt Nam gồm 10 hoặc 11 chữ số, bắt đầu bằng 0 hoặc dùng +84."); return; }

        Runnable createProfile = () -> createProfile(name.trim(), phoneNumber, role, sessionCallback(callback, role));
        ApiClient.getInstance().getAuthApi().signUp(AuthRequestDto.credentials(normalized, password))
            .enqueue(new Callback<AuthSessionDto>() {
                @Override public void onResponse(Call<AuthSessionDto> call, Response<AuthSessionDto> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        TokenManager.getInstance().saveSession(response.body());
                        createProfile.run();
                    } else if (response.code() == 409) {
                        signIn(normalized, password, callback, createProfile);
                    } else if (response.code() == 400) {
                        callback.onError("Không tạo được tài khoản. Hãy kiểm tra email và mật khẩu.");
                    } else {
                        callback.onError(authError(response.code(), "Đăng ký thất bại"));
                    }
                }
                @Override public void onFailure(Call<AuthSessionDto> call, Throwable error) { callback.onError(NETWORK_ERROR); }
            });
    }

    private static String authError(int code, String message) {
        if (code == 429) return "Bạn thao tác quá nhanh. Vui lòng thử lại sau.";
        if (code >= 500) return "Dịch vụ tài khoản đang gián đoạn. Vui lòng thử lại sau.";
        return message + " (HTTP " + code + ")";
    }

    private void signIn(String email, String password, AuthCallback errors, Runnable signedIn) {
        ApiClient.getInstance().getAuthApi().login(AuthRequestDto.credentials(email, password))
            .enqueue(new Callback<AuthSessionDto>() {
                @Override public void onResponse(Call<AuthSessionDto> call, Response<AuthSessionDto> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        TokenManager.getInstance().saveSession(response.body());
                        signedIn.run();
                    } else if (response.code() == 401) {
                        errors.onError("Email hoặc mật khẩu không đúng");
                    } else {
                        errors.onError(authError(response.code(), "Không thể đăng nhập"));
                    }
                }
                @Override public void onFailure(Call<AuthSessionDto> call, Throwable error) { errors.onError(NETWORK_ERROR); }
            });
    }

    private void createProfile(String name, String phone, String role, AuthCallback callback) {
        ApiClient.getInstance().getUserApi().register(new RegisterUserRequestDto(name, phone, role))
            .enqueue(new Callback<UserInfoDto>() {
                @Override public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                    // Response đăng ký không có role, nên tải lại thông tin đầy đủ.
                    // 409 "Tài khoản đã đăng ký": chỉ vào ứng dụng nếu hồ sơ thuộc khách hàng.
                    if (response.isSuccessful()) fetchUserInfo(callback);
                    else if (response.code() == 409) fetchUserInfo(callback, "Số điện thoại đã được dùng cho tài khoản khác");
                    else if (response.code() == 400) callback.onError("Thông tin đăng ký không hợp lệ");
                    else callback.onError(authError(response.code(), "Đăng ký thất bại"));
                }
                @Override public void onFailure(Call<UserInfoDto> call, Throwable error) { callback.onError(NETWORK_ERROR); }
            });
    }

    public void fetchUserInfo(AuthCallback callback) {
        fetchUserInfo(callback, "Hồ sơ chưa hoàn tất. Chọn Đăng ký và dùng lại email cùng mật khẩu này.");
    }

    /** notRegistered: thông báo khi backend trả 403 (tài khoản Supabase chưa có hồ sơ trong bảng users). */
    private void fetchUserInfo(AuthCallback callback, String notRegistered) {
        ApiClient.getInstance().getUserApi().getUserInfo().enqueue(new Callback<UserInfoDto>() {
            @Override public void onResponse(Call<UserInfoDto> call, Response<UserInfoDto> response) {
                if (response.isSuccessful() && response.body() != null) saveUser(response.body(), callback);
                else callback.onError(response.code() == 403 ? notRegistered :
                    authError(response.code(), "Không thể tải tài khoản"));
            }
            @Override public void onFailure(Call<UserInfoDto> call, Throwable error) { callback.onError(NETWORK_ERROR); }
        });
    }

    private void saveUser(UserInfoDto info, AuthCallback callback) {
        if (!isKnownRole(info.role)) {
            TokenManager.getInstance().clear();
            callback.onError("Không xác định được quyền tài khoản. Vui lòng đăng nhập lại.");
            return;
        }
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
        TokenManager.getInstance().clear();
        ApiClient.reset();
        if (callback != null) callback.onDone();
    }
}
