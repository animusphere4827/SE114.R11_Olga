package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.BuildConfig;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.util.concurrent.TimeUnit;

public final class ApiClient {

    private static ApiClient instance;
    private final UserApiService userApiService;
    private final AuthApiService authApiService;
    private final RoomCyApi roomCyApi;

    private ApiClient() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BASIC
                : HttpLoggingInterceptor.Level.NONE);

        // Client riêng cho đăng nhập: không qua AuthInterceptor (tránh lặp khi làm mới token) và không ghi log token
        OkHttpClient authClient = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build();
        authApiService = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(authClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(AuthApiService.class);

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .addInterceptor(new AuthInterceptor(authApiService)) // F03: Tự động gắn Bearer Token
                .addInterceptor(new ErrorInterceptor())   // F03: Xử lý lỗi 401/403/500
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        userApiService    = retrofit.create(UserApiService.class);
        roomCyApi         = retrofit.create(RoomCyApi.class);
    }

    public static synchronized ApiClient getInstance() {
        if (instance == null) instance = new ApiClient();
        return instance;
    }

    /** Gọi khi token thay đổi (đăng nhập / đăng xuất) để tạo lại Retrofit client mới */
    public static synchronized void reset() {
        instance = null;
    }

    public UserApiService getUserApi()       { return userApiService; }
    public AuthApiService getAuthApi()       { return authApiService; }
    public RoomCyApi getRoomCyApi()          { return roomCyApi; }
}
