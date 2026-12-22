package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.CartApiService;
import com.example.ophelia_phamrsolone.api.dto.CartItemDto;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ActionCallback;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ResultCallback;
import java.util.List;

public final class CartRepository {
    private CartRepository() {}

    private static CartApiService api() {
        return ApiClient.getInstance().getCartApi();
    }

    public static void getAllCarts(ResultCallback<List<CartItemDto>> cb) {
        ApiCalls.request(api().getAllCarts(), "Không thể tải giỏ hàng", cb);
    }

    public static void getCartByRestaurant(long restaurantId, ResultCallback<CartItemDto> cb) {
        ApiCalls.request(api().getCartByRestaurant(restaurantId), "Không thể tải giỏ hàng của quán", cb);
    }

    /** amount = 0 tăng một phần, amount > 0 đặt số lượng cụ thể. */
    public static void addToCart(long foodItemId, int amount, ActionCallback cb) {
        ApiCalls.action(api().addToCart(foodItemId, amount), "Không thể thêm vào giỏ", cb);
    }

    public static void removeCartItem(long foodItemId, ActionCallback cb) {
        ApiCalls.action(api().removeCartItem(foodItemId), "Không thể xóa món", cb);
    }

    public static void clearCart(long restaurantId, ActionCallback cb) {
        ApiCalls.action(api().clearCart(restaurantId), "Không thể làm rỗng giỏ", cb);
    }
}
