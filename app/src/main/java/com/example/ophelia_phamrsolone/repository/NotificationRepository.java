package com.example.ophelia_phamrsolone.repository;

import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.UserApiService;
import com.example.ophelia_phamrsolone.api.dto.NotificationDto;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ActionCallback;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ResultCallback;
import java.util.List;

public final class NotificationRepository {
    private NotificationRepository() {}

    private static UserApiService api() {
        return ApiClient.getInstance().getUserApi();
    }

    public static void getNotifications(ResultCallback<List<NotificationDto>> cb) {
        ApiCalls.request(api().getNotifications(), "Không thể tải thông báo", cb);
    }

    public static void markAsRead(long id, ActionCallback cb) {
        ApiCalls.action(api().markNotificationAsRead(id), "Không thể cập nhật thông báo", cb);
    }
}
