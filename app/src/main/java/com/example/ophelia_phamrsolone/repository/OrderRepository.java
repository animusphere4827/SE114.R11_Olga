package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.OrderApiService;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderResponseDto;
import com.example.ophelia_phamrsolone.api.dto.RatingSubmitRequestDto;
import com.example.ophelia_phamrsolone.api.dto.ShippingInfoDto;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ActionCallback;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ResultCallback;
import java.util.List;
import retrofit2.Call;

public final class OrderRepository {
    private OrderRepository() {}

    private static OrderApiService api() {
        return ApiClient.getInstance().getOrderApi();
    }

    public static void createOrder(CreateOrderRequestDto request, ResultCallback<CreateOrderResponseDto> cb) {
        ApiCalls.request(api().createOrder(request), "Đặt hàng thất bại", cb);
    }

    public static void getAllOrders(ResultCallback<List<ShippingInfoDto>> cb) {
        ApiCalls.request(api().getAllOrders(), "Không thể tải danh sách đơn", cb);
    }

    public static void getOrdersByStatus(String status, ResultCallback<List<ShippingInfoDto>> cb) {
        ApiCalls.request(api().getOrdersByStatus(status), "Không thể tải đơn theo trạng thái", cb);
    }

    public static void getOwnerOrdersByStatus(String status, ResultCallback<List<ShippingInfoDto>> cb) {
        ApiCalls.request(api().getOwnerOrdersByStatus(status), "Không thể tải đơn của quán", cb);
    }

    public static void getOrderDetail(long orderId, ResultCallback<ShippingInfoDto> cb) {
        ApiCalls.request(api().getOrderDetail(orderId), "Không thể tải chi tiết đơn", cb);
    }

    public static void updateOwnerOrder(long orderId, String nextStatus, ActionCallback cb) {
        Call<Void> call;
        if ("Approved".equals(nextStatus)) call = api().approveOrder(orderId);
        else if ("Delivering".equals(nextStatus)) call = api().deliverOrder(orderId);
        else if ("Delivered".equals(nextStatus)) call = api().setDelivered(orderId);
        else {
            cb.onError("Trạng thái không hợp lệ");
            return;
        }
        ApiCalls.action(call, "Không thể cập nhật đơn", cb);
    }

    public static void setCompleted(long orderId, ActionCallback cb) {
        ApiCalls.action(api().setCompleted(orderId), "Không thể xác nhận hoàn thành", cb);
    }

    public static void rateOrder(long orderId, int star, String comment, ActionCallback cb) {
        RatingSubmitRequestDto rating = new RatingSubmitRequestDto(star, comment);
        ApiCalls.action(api().rateOrder(orderId, rating), "Gửi đánh giá thất bại", cb);
    }
}
