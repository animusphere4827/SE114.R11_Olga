package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.BuildConfig;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.util.concurrent.TimeUnit;

/** Singleton Retrofit client, kết nối đến Azure Backend, tích hợp AuthInterceptor & ErrorInterceptor */
public final class ApiClient {

    private static ApiClient instance;
    private final Retrofit retrofit;
    private final FoodApiService foodApiService;
    private final CartApiService cartApiService;
    private final OrderApiService orderApiService;
    private final UserApiService userApiService;
    private final PaymentApiService paymentApiService;
    private final AuthApiService authApiService;
    private final RoomCyApi roomCyApi;

    private ApiClient() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BODY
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

        retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        foodApiService    = retrofit.create(FoodApiService.class);
        cartApiService    = retrofit.create(CartApiService.class);
        orderApiService   = retrofit.create(OrderApiService.class);
        userApiService    = retrofit.create(UserApiService.class);
        paymentApiService = retrofit.create(PaymentApiService.class);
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

    public FoodApiService getFoodApi()       { return foodApiService; }
    public CartApiService getCartApi()       { return cartApiService; }
    public OrderApiService getOrderApi()     { return orderApiService; }
    public UserApiService getUserApi()       { return userApiService; }
    public PaymentApiService getPaymentApi() { return paymentApiService; }
    public AuthApiService getAuthApi()       { return authApiService; }
    public RoomCyApi getRoomCyApi()          { return roomCyApi; }

    /** Giữ lại để tương thích ngược với code cũ */
    public FoodApiService getService() { return foodApiService; }
}
