package com.example.ophelia_phamrsolone.api;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

/** Định nghĩa các endpoint của REST API */
public interface FoodApiService {

    /** Lấy danh sách món ăn: GET /foods */
    @GET("foods")
    Call<List<FoodDto>> getFoods();

    /** Đặt hàng: POST /orders */
    @POST("orders")
    Call<OrderResponse> placeOrder(@Body OrderRequest request);

    /** Đăng nhập bằng số điện thoại: POST /auth/login */
    @POST("auth/login")
    Call<AuthResponse> login(@Body AuthRequest request);
}
