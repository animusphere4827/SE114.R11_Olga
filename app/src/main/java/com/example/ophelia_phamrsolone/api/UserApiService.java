package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.NotificationDto;
import com.example.ophelia_phamrsolone.api.dto.RegisterUserRequestDto;
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * Retrofit interface tương ứng với UsersController (users) và NotificationsController của backend NestJS.
 */
public interface UserApiService {

    /** Đăng ký tài khoản lần đầu sau khi xác thực OTP: POST /api/users/register */
    @POST("users/register")
    Call<UserInfoDto> register(@Body RegisterUserRequestDto body);

    /** Lấy thông tin user và role: GET /api/users/info */
    @GET("users/info")
    Call<UserInfoDto> getUserInfo();

    /** F20: Lấy danh sách thông báo của user: GET /api/users/notifications */
    @GET("users/notifications")
    Call<List<NotificationDto>> getNotifications();

    /** F20: Đánh dấu đã đọc & lấy chi tiết thông báo: GET /api/users/notifications/{id} */
    @GET("users/notifications/{id}")
    Call<NotificationDto> markNotificationAsRead(@Path("id") long id);
}
