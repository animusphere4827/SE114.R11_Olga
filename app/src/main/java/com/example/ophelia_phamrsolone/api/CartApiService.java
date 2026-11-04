package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.CartItemDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit interface tương ứng với CartController (cart) của backend NestJS.
 */
public interface CartApiService {

    /** Lấy toàn bộ các giỏ hàng của user: GET /api/cart */
    @GET("cart")
    Call<List<CartItemDto>> getAllCarts();

    /** Lấy giỏ hàng theo nhà hàng: GET /api/cart/{restaurantId} */
    @GET("cart/{restaurantId}")
    Call<CartItemDto> getCartByRestaurant(@Path("restaurantId") long restaurantId);

    /**
     * Thêm món vào giỏ: POST /api/cart?foodItemId={id}&amount={n}
     * amount = 0: tăng thêm 1; amount > 0: set số lượng chính xác
     */
    @POST("cart")
    Call<Void> addToCart(
            @Query("foodItemId") long foodItemId,
            @Query("amount") int amount
    );

    /** Bỏ một món khỏi giỏ: DELETE /api/cart/item?foodItemId={id} */
    @DELETE("cart/item")
    Call<Void> removeCartItem(@Query("foodItemId") long foodItemId);

    /** Xóa cả giỏ của quán sau khi đặt xong: DELETE /api/cart/ordered?restaurantId={id} */
    @DELETE("cart/ordered")
    Call<Void> clearCart(@Query("restaurantId") long restaurantId);
}
