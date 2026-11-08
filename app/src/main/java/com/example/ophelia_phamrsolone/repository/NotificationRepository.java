package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.dto.NotificationDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * F20: NotificationRepository – Xử lý danh sách thông báo và cập nhật trạng thái đọc.
 */
public class NotificationRepository {

    public interface NotificationCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private static NotificationRepository instance;

    public static synchronized NotificationRepository getInstance() {
        if (instance == null) instance = new NotificationRepository();
        return instance;
    }

    /** Lấy danh sách thông báo */
    public void getNotifications(NotificationCallback<List<NotificationDto>> callback) {
        ApiClient.getInstance().getUserApi().getNotifications().enqueue(new Callback<List<NotificationDto>>() {
            @Override
            public void onResponse(Call<List<NotificationDto>> call, Response<List<NotificationDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không thể tải thông báo (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<NotificationDto>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    /** Đánh dấu một thông báo đã đọc */
    public void markAsRead(long id, NotificationCallback<NotificationDto> callback) {
        ApiClient.getInstance().getUserApi().markNotificationAsRead(id).enqueue(new Callback<NotificationDto>() {
            @Override
            public void onResponse(Call<NotificationDto> call, Response<NotificationDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (callback != null) callback.onSuccess(response.body());
                } else {
                    if (callback != null) callback.onError("Lỗi cập nhật thông báo");
                }
            }

            @Override
            public void onFailure(Call<NotificationDto> call, Throwable t) {
                if (callback != null) callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}
