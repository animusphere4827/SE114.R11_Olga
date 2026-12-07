package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderResponseDto;
import com.example.ophelia_phamrsolone.api.dto.RatingSubmitRequestDto;
import com.example.ophelia_phamrsolone.api.dto.ShippingInfoDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * OrderRepository: Xử lý đặt đơn, tra cứu lịch sử, chi tiết đơn và gửi đánh giá sao.
 */
public class OrderRepository {

    public interface OrderCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    private static OrderRepository instance;

    public static OrderRepository getInstance() {
        if (instance == null) instance = new OrderRepository();
        return instance;
    }

    /** Tạo đơn hàng mới */
    public void createOrder(CreateOrderRequestDto request, OrderCallback<CreateOrderResponseDto> cb) {
        ApiClient.getInstance().getOrderApi().createOrder(request).enqueue(new Callback<CreateOrderResponseDto>() {
            @Override
            public void onResponse(Call<CreateOrderResponseDto> call, Response<CreateOrderResponseDto> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Đặt hàng thất bại (HTTP " + res.code() + ")");
            }
            @Override
            public void onFailure(Call<CreateOrderResponseDto> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Lấy danh sách toàn bộ đơn hàng của khách */
    public void getAllOrders(OrderCallback<List<ShippingInfoDto>> cb) {
        ApiClient.getInstance().getOrderApi().getAllOrders().enqueue(new Callback<List<ShippingInfoDto>>() {
            @Override
            public void onResponse(Call<List<ShippingInfoDto>> call, Response<List<ShippingInfoDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi lấy danh sách đơn (HTTP " + res.code() + ")");
            }
            @Override
            public void onFailure(Call<List<ShippingInfoDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Đơn theo trạng thái của chính quán chủ sở hữu; quyền sở hữu được backend xác thực. */
    public void getOwnerOrdersByStatus(String status, OrderCallback<List<ShippingInfoDto>> cb) {
        ApiClient.getInstance().getOrderApi().getOwnerOrdersByStatus(status).enqueue(new Callback<List<ShippingInfoDto>>() {
            @Override public void onResponse(Call<List<ShippingInfoDto>> call, Response<List<ShippingInfoDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Không thể tải đơn của quán (HTTP " + res.code() + ")");
            }
            @Override public void onFailure(Call<List<ShippingInfoDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void updateOwnerOrder(long orderId, String nextStatus, SimpleCallback cb) {
        Call<Void> call;
        if ("Approved".equals(nextStatus)) call = ApiClient.getInstance().getOrderApi().approveOrder(orderId);
        else if ("Delivering".equals(nextStatus)) call = ApiClient.getInstance().getOrderApi().deliverOrder(orderId);
        else if ("Delivered".equals(nextStatus)) call = ApiClient.getInstance().getOrderApi().setDelivered(orderId);
        else { cb.onError("Trạng thái không hợp lệ"); return; }
        call.enqueue(new Callback<Void>() {
            @Override public void onResponse(Call<Void> c, Response<Void> res) {
                if (res.isSuccessful()) cb.onSuccess();
                else cb.onError("Không thể cập nhật đơn (HTTP " + res.code() + ")");
            }
            @Override public void onFailure(Call<Void> c, Throwable t) { cb.onError("Lỗi kết nối: " + t.getMessage()); }
        });
    }

    /** Lấy đơn hàng lọc theo trạng thái cho khách hàng. */
    public void getOrdersByStatus(String status, OrderCallback<List<ShippingInfoDto>> cb) {
        ApiClient.getInstance().getOrderApi().getOrdersByStatus(status).enqueue(new Callback<List<ShippingInfoDto>>() {
            @Override
            public void onResponse(Call<List<ShippingInfoDto>> call, Response<List<ShippingInfoDto>> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Lỗi lấy đơn trạng thái " + status + ": " + res.code());
            }
            @Override
            public void onFailure(Call<List<ShippingInfoDto>> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Xem chi tiết một đơn hàng */
    public void getOrderDetail(long orderId, OrderCallback<ShippingInfoDto> cb) {
        ApiClient.getInstance().getOrderApi().getOrderDetail(orderId).enqueue(new Callback<ShippingInfoDto>() {
            @Override
            public void onResponse(Call<ShippingInfoDto> call, Response<ShippingInfoDto> res) {
                if (res.isSuccessful() && res.body() != null) cb.onSuccess(res.body());
                else cb.onError("Không tìm thấy đơn hàng (HTTP " + res.code() + ")");
            }
            @Override
            public void onFailure(Call<ShippingInfoDto> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Khách hàng xác nhận đã nhận đơn hoàn tất */
    public void setCompleted(long orderId, SimpleCallback cb) {
        ApiClient.getInstance().getOrderApi().setCompleted(orderId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> res) {
                if (res.isSuccessful()) cb.onSuccess();
                else cb.onError("Không thể xác nhận hoàn thành: " + res.code());
            }
            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Gửi đánh giá sao & nhận xét cho đơn hàng */
    public void rateOrder(long orderId, int star, String comment, SimpleCallback cb) {
        ApiClient.getInstance().getOrderApi().rateOrder(orderId, new RatingSubmitRequestDto(star, comment)).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> res) {
                if (res.isSuccessful()) cb.onSuccess();
                else cb.onError("Gửi đánh giá thất bại (HTTP " + res.code() + ")");
            }
            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cb.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}
