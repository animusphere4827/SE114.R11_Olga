package com.example.ophelia_phamrsolone.api;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Quản lý lưu trữ Token đăng nhập và thông tin người dùng trong SharedPreferences.
 */
public final class TokenManager {

    private static final String PREF_NAME = "crypter_food_auth_pref";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_FCM_TOKEN = "fcm_token";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_ROLE = "user_role";
    private static final String KEY_PHONE = "user_phone";

    private static TokenManager instance;
    private final SharedPreferences prefs;

    private TokenManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized void init(Context context) {
        if (instance == null) {
            instance = new TokenManager(context);
        }
    }

    public static synchronized TokenManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("TokenManager chưa được khởi tạo. Hãy gọi TokenManager.init(context) trong Application/MainActivity.");
        }
        return instance;
    }

    public void saveToken(String token) {
        prefs.edit().putString(KEY_AUTH_TOKEN, token).apply();
    }

    public String getToken() {
        return prefs.getString(KEY_AUTH_TOKEN, null);
    }

    public boolean hasToken() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public void saveUserInfo(String name, String role, String phone) {
        prefs.edit()
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_ROLE, role)
                .putString(KEY_PHONE, phone)
                .apply();
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public String getUserRole() {
        return prefs.getString(KEY_USER_ROLE, "User");
    }

    public String getUserPhone() {
        return prefs.getString(KEY_PHONE, "");
    }

    public void saveFcmToken(String fcmToken) {
        prefs.edit().putString(KEY_FCM_TOKEN, fcmToken).apply();
    }

    public String getFcmToken() {
        return prefs.getString(KEY_FCM_TOKEN, null);
    }

    /** Xóa toàn bộ thông tin đăng nhập khi logout hoặc token hết hạn (401) */
    public void clear() {
        prefs.edit()
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_ROLE)
                .remove(KEY_PHONE)
                .apply();
    }
}
