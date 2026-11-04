package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.dto.FoodItemDetailDto;
import com.example.ophelia_phamrsolone.api.dto.FoodNearbyDto;
import com.example.ophelia_phamrsolone.api.dto.FoodRatingDto;
import com.example.ophelia_phamrsolone.api.dto.RatingSummaryDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * FoodRepository: Tầng dữ liệu trung gian xử lý các nghiệp vụ liên quan đến món ăn.
 */
public class FoodRepository {

    public interface CallbackList<T> {
        void onSuccess(List<T> data);
        void onError(String message);
    }

    public interface CallbackItem<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private static FoodRepository instance;

    public static FoodRepository getInstance() {
        if (instance == null) instance = new FoodRepository();
        return instance;
    }

    /** Lấy danh sách món gợi ý theo vị trí người dùng */
    public void getRecommendedByLocation(Double lng, Double lat, CallbackList<FoodNearbyDto> cb) {
        ApiClient.getInstance().getFoodApi().getRecommendedByLocation(lng, lat).enqueue(new Callback<List<FoodNearbyDto>>() {
            @Override
            public void onResponse(Call<List<FoodNearbyDto>> call, Response<List<FoodNearbyDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi tải món theo vị trí: " + res.code());
            }
            @Override
            public void onFailure(Call<List<FoodNearbyDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy danh sách món bán chạy nhất */
    public void getRecommendedBySoldAmount(CallbackList<FoodNearbyDto> cb) {
        ApiClient.getInstance().getFoodApi().getRecommendedBySoldAmount().enqueue(new Callback<List<FoodNearbyDto>>() {
            @Override
            public void onResponse(Call<List<FoodNearbyDto>> call, Response<List<FoodNearbyDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi tải món bán chạy: " + res.code());
            }
            @Override
            public void onFailure(Call<List<FoodNearbyDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy danh sách món có đánh giá cao */
    public void getRecommendedByRating(CallbackList<FoodNearbyDto> cb) {
        ApiClient.getInstance().getFoodApi().getRecommendedByRating().enqueue(new Callback<List<FoodNearbyDto>>() {
            @Override
            public void onResponse(Call<List<FoodNearbyDto>> call, Response<List<FoodNearbyDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi tải món đánh giá cao: " + res.code());
            }
            @Override
            public void onFailure(Call<List<FoodNearbyDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy chi tiết món ăn */
    public void getFoodById(long foodId, CallbackItem<FoodItemDetailDto> cb) {
        ApiClient.getInstance().getFoodApi().getFoodById(foodId).enqueue(new Callback<FoodItemDetailDto>() {
            @Override
            public void onResponse(Call<FoodItemDetailDto> call, Response<FoodItemDetailDto> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Không tìm thấy món (HTTP " + res.code() + ")");
            }
            @Override
            public void onFailure(Call<FoodItemDetailDto> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy danh sách đánh giá của món */
    public void getFoodRatings(long foodId, CallbackList<FoodRatingDto> cb) {
        ApiClient.getInstance().getFoodApi().getFoodRatings(foodId).enqueue(new Callback<List<FoodRatingDto>>() {
            @Override
            public void onResponse(Call<List<FoodRatingDto>> call, Response<List<FoodRatingDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi tải đánh giá: " + res.code());
            }
            @Override
            public void onFailure(Call<List<FoodRatingDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy tóm tắt điểm đánh giá của món */
    public void getFoodRatingSummary(long foodId, CallbackItem<RatingSummaryDto> cb) {
        ApiClient.getInstance().getFoodApi().getFoodRatingSummary(foodId).enqueue(new Callback<RatingSummaryDto>() {
            @Override
            public void onResponse(Call<RatingSummaryDto> call, Response<RatingSummaryDto> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi tải tổng kết đánh giá: " + res.code());
            }
            @Override
            public void onFailure(Call<RatingSummaryDto> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}
