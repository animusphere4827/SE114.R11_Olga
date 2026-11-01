package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.BuildConfig;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.util.concurrent.TimeUnit;

/** Singleton khởi tạo Retrofit client, sử dụng API_BASE_URL từ BuildConfig */
public final class ApiClient {

    private static ApiClient instance;
    private final FoodApiService service;

    private ApiClient() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        // Chỉ log body khi build debug
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BODY
                : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)   // http://10.0.2.2:3000/ (debug)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        service = retrofit.create(FoodApiService.class);
    }

    public static synchronized ApiClient getInstance() {
        if (instance == null) instance = new ApiClient();
        return instance;
    }

    public FoodApiService getService() {
        return service;
    }
}
