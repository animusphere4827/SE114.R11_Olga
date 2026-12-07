package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.CreateOrderRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderResponseDto;
import com.example.ophelia_phamrsolone.api.dto.RatingSubmitRequestDto;
import com.example.ophelia_phamrsolone.api.dto.ShippingInfoDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * Retrofit interface tương ứng với ShippingInfoController (shippinginfo) của backend NestJS.
 */
public interface OrderApiService {

    /** Tạo đơn hàng mới: POST /api/shippinginfo/order */
    @POST("shippinginfo/order")
    Call<CreateOrderResponseDto> createOrder(@Body CreateOrderRequestDto body);

    /** Lấy danh sách toàn bộ đơn hàng của khách: GET /api/shippinginfo */
    @GET("shippinginfo")
    Call<List<ShippingInfoDto>> getAllOrders();

    /** Lấy chi tiết một đơn hàng: GET /api/shippinginfo/detail/{id} */
    @GET("shippinginfo/detail/{id}")
    Call<ShippingInfoDto> getOrderDetail(@Path("id") long id);

    /** Chủ quán: đơn theo trạng thái, scope tại backend theo quán sở hữu. */
    @GET("shippinginfo/owner/{status}")
    Call<List<ShippingInfoDto>> getOwnerOrdersByStatus(@Path("status") String status);

    @POST("shippinginfo/{id}/approve")
    Call<Void> approveOrder(@Path("id") long id);

    @POST("shippinginfo/{id}/deliver")
    Call<Void> deliverOrder(@Path("id") long id);

    @POST("shippinginfo/{id}/setdelivered")
    Call<Void> setDelivered(@Path("id") long id);

    /** Lấy đơn hàng theo trạng thái cho khách */
    @GET("shippinginfo/{status}")
    Call<List<ShippingInfoDto>> getOrdersByStatus(@Path("status") String status);

    /** Khách hàng xác nhận đã hoàn tất đơn: POST /api/shippinginfo/{id}/setcompleted */
    @POST("shippinginfo/{id}/setcompleted")
    Call<Void> setCompleted(@Path("id") long id);

    /** Đánh giá đơn hàng: POST /api/shippinginfo/{id}/rating */
    @POST("shippinginfo/{id}/rating")
    Call<Void> rateOrder(@Path("id") long id, @Body RatingSubmitRequestDto body);
}
