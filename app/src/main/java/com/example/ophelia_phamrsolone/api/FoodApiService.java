package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.FoodItemDetailDto;
import com.example.ophelia_phamrsolone.api.dto.FoodNearbyDto;
import com.example.ophelia_phamrsolone.api.dto.FoodRatingDto;
import com.example.ophelia_phamrsolone.api.dto.RatingSummaryDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit interface tương ứng với FoodItemsController (fooditems) của backend NestJS.
 */
public interface FoodApiService {

    /** Lấy danh sách món ăn: GET /api/fooditems */
    @GET("fooditems")
    Call<List<FoodItemDetailDto>> list();

    @GET("fooditems")
    Call<List<FoodItemDetailDto>> list(@Query("pageNumber") int page, @Query("pageSize") int size,
                                      @Query("nameContains") String keyword);

    @GET("fooditems/recommended/bylocation")
    Call<List<FoodNearbyDto>> getRecommendedByLocation(@Query("longitude") Double longitude,
        @Query("latitude") Double latitude, @Query("pageNumber") int page, @Query("pageSize") int size);

    @GET("fooditems/recommended/bysoldamount")
    Call<List<FoodNearbyDto>> getRecommendedBySoldAmount(@Query("pageNumber") int page, @Query("pageSize") int size);

    @GET("fooditems/recommended/byrating")
    Call<List<FoodNearbyDto>> getRecommendedByRating(@Query("pageNumber") int page, @Query("pageSize") int size);

    /** Lấy danh sách món gần bạn: GET /api/fooditems/recommended/bylocation */
    @GET("fooditems/recommended/bylocation")
    Call<List<FoodNearbyDto>> getRecommendedByLocation(
            @Query("longitude") Double longitude,
            @Query("latitude") Double latitude
    );

    /** Lấy danh sách món bán chạy nhất: GET /api/fooditems/recommended/bysoldamount */
    @GET("fooditems/recommended/bysoldamount")
    Call<List<FoodNearbyDto>> getRecommendedBySoldAmount();

    /** Lấy danh sách món có rating cao nhất: GET /api/fooditems/recommended/byrating */
    @GET("fooditems/recommended/byrating")
    Call<List<FoodNearbyDto>> getRecommendedByRating();

    /** Lấy thông tin chi tiết một món: GET /api/fooditems/{id} */
    @GET("fooditems/{id}")
    Call<FoodItemDetailDto> getFoodById(@Path("id") long id);

    /** Lấy danh sách đánh giá của một món: GET /api/fooditems/{id}/ratings */
    @GET("fooditems/{id}/ratings")
    Call<List<FoodRatingDto>> getFoodRatings(@Path("id") long id);

    /** Lấy tổng kết điểm đánh giá: GET /api/fooditems/{id}/ratings/summary */
    @GET("fooditems/{id}/ratings/summary")
    Call<RatingSummaryDto> getFoodRatingSummary(@Path("id") long id);

    // ─────────────────────────────────────────────────────────────────────────
    // Tương thích ngược với MainActivity hiện tại trước khi refactor F04
    // ─────────────────────────────────────────────────────────────────────────

    @GET("fooditems")
    Call<List<FoodDto>> getFoods();

    @POST("shippinginfo/order")
    Call<OrderResponse> placeOrder(@Body OrderRequest request);

    @POST("users/register")
    Call<AuthResponse> login(@Body AuthRequest request);
}
