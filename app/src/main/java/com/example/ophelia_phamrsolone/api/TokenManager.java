package com.example.ophelia_phamrsolone.api;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.ophelia_phamrsolone.api.dto.AuthSessionDto;

/**
 * Quản lý lưu trữ Token đăng nhập và thông tin người dùng trong SharedPreferences.
 */
public final class TokenManager {

    private static final String PREF_NAME = "crypter_food_auth_pref";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_LAST_NOTIFICATION = "last_notification_id";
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

    /** Ghi đồng bộ: refresh token cũ đã mất hiệu lực, app bị tắt trước khi ghi xong sẽ mất phiên. */
    public synchronized void saveSession(AuthSessionDto session) {
        prefs.edit()
                .putString(KEY_AUTH_TOKEN, session.accessToken)
                .putString(KEY_REFRESH_TOKEN, session.refreshToken)
                .putLong(KEY_EXPIRES_AT, session.expiresAt)
                .commit();
    }

    /** Lưu phiên vừa làm mới, trừ khi người dùng đã đăng xuất hoặc đăng nhập lại trong lúc chờ. */
    public synchronized void replaceSession(String usedRefreshToken, AuthSessionDto session) {
        if (usedRefreshToken.equals(getRefreshToken())) saveSession(session);
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    /** Có phiên đăng nhập và access token đã hoặc sắp hết hạn. */
    public boolean expiresWithin(long seconds) {
        return getRefreshToken() != null
                && prefs.getLong(KEY_EXPIRES_AT, 0) - System.currentTimeMillis() / 1000 <= seconds;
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

    public void saveLastNotificationId(long id) {
        prefs.edit().putLong(KEY_LAST_NOTIFICATION, id).apply();
    }

    /** Id thông báo mới nhất đã xử lý; -1 nếu chưa tải lần nào kể từ khi đăng nhập. */
    public long getLastNotificationId() {
        return prefs.getLong(KEY_LAST_NOTIFICATION, -1);
    }

    /** Xóa toàn bộ thông tin đăng nhập khi logout hoặc token hết hạn (401) */
    public synchronized void clear() {
        prefs.edit()
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_REFRESH_TOKEN)
                .remove(KEY_EXPIRES_AT)
                .remove(KEY_LAST_NOTIFICATION)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_ROLE)
                .remove(KEY_PHONE)
                .apply();
    }
}
