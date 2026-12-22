package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.FoodApiService;
import com.example.ophelia_phamrsolone.api.dto.FoodItemDetailDto;
import com.example.ophelia_phamrsolone.api.dto.FoodNearbyDto;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ResultCallback;
import java.util.List;

public final class FoodRepository {
    private FoodRepository() {}

    private static FoodApiService api() {
        return ApiClient.getInstance().getFoodApi();
    }

    public static void bestSellers(int page, int size, ResultCallback<List<FoodNearbyDto>> cb) {
        ApiCalls.request(api().getRecommendedBySoldAmount(page, size), "Không thể tải món bán chạy", cb);
    }

    public static void menu(int page, int size, Long restaurantId, ResultCallback<List<FoodItemDetailDto>> cb) {
        ApiCalls.request(api().list(page, size, restaurantId), "Không thể tải thực đơn", cb);
    }

    public static void getFoodById(long foodId, ResultCallback<FoodItemDetailDto> cb) {
        ApiCalls.request(api().getFoodById(foodId), "Không thể tải món ăn", cb);
    }
}
