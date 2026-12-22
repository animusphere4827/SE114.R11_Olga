package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.FoodItemDetailDto;
import com.example.ophelia_phamrsolone.api.dto.FoodNearbyDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit interface tương ứng với FoodItemsController (fooditems) của backend NestJS.
 */
public interface FoodApiService {

    @GET("fooditems")
    Call<List<FoodItemDetailDto>> list(@Query("pageNumber") int page, @Query("pageSize") int size,
                                      @Query("restaurantId") Long restaurantId);

    @GET("fooditems/recommended/bysoldamount")
    Call<List<FoodNearbyDto>> getRecommendedBySoldAmount(@Query("pageNumber") int page, @Query("pageSize") int size);

    /** Lấy thông tin chi tiết một món: GET /api/fooditems/{id} */
    @GET("fooditems/{id}")
    Call<FoodItemDetailDto> getFoodById(@Path("id") long id);
}
