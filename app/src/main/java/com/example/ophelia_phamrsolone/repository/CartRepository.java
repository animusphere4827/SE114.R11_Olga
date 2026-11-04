package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.dto.CartItemDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * CartRepository: Quản lý giỏ hàng với Backend Azure.
 */
public class CartRepository {

    public interface CartCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public interface ActionCallback {
        void onSuccess();
        void onError(String message);
    }

    private static CartRepository instance;

    public static CartRepository getInstance() {
        if (instance == null) instance = new CartRepository();
        return instance;
    }

    /** Lấy toàn bộ danh sách giỏ hàng của user */
    public void getAllCarts(CartCallback<List<CartItemDto>> cb) {
        ApiClient.getInstance().getCartApi().getAllCarts().enqueue(new Callback<List<CartItemDto>>() {
            @Override
            public void onResponse(Call<List<CartItemDto>> call, Response<List<CartItemDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi tải giỏ hàng: " + res.code());
            }
            @Override
            public void onFailure(Call<List<CartItemDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy giỏ hàng theo nhà hàng */
    public void getCartByRestaurant(long restaurantId, CartCallback<CartItemDto> cb) {
        ApiClient.getInstance().getCartApi().getCartByRestaurant(restaurantId).enqueue(new Callback<CartItemDto>() {
            @Override
            public void onResponse(Call<CartItemDto> call, Response<CartItemDto> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Giỏ hàng của quán đang trống");
            }
            @Override
            public void onFailure(Call<CartItemDto> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Thêm món vào giỏ: amount = 0 để tăng 1, amount > 0 để gán số lượng */
    public void addToCart(long foodItemId, int amount, ActionCallback cb) {
        ApiClient.getInstance().getCartApi().addToCart(foodItemId, amount).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> res) {
                if (res.isSuccessful()) cb.onSuccess();
                else cb.onError("Không thể thêm vào giỏ: " + res.code());
            }
            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Xóa một món khỏi giỏ hàng */
    public void removeCartItem(long foodItemId, ActionCallback cb) {
        ApiClient.getInstance().getCartApi().removeCartItem(foodItemId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> res) {
                if (res.isSuccessful()) cb.onSuccess();
                else cb.onError("Không thể xóa món: " + res.code());
            }
            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Xóa toàn bộ giỏ hàng của một quán sau khi hoàn tất đặt đơn */
    public void clearCart(long restaurantId, ActionCallback cb) {
        ApiClient.getInstance().getCartApi().clearCart(restaurantId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> res) {
                if (res.isSuccessful()) cb.onSuccess();
                else cb.onError("Lỗi làm rỗng giỏ: " + res.code());
            }
            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}
