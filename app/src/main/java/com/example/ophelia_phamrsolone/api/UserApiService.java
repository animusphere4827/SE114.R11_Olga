package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.DeviceTokenRequestDto;
import com.example.ophelia_phamrsolone.api.dto.RegisterUserRequestDto;
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit interface tương ứng với UsersController (users) của backend NestJS.
 */
public interface UserApiService {

    /** Đăng ký tài khoản lần đầu sau khi xác thực Firebase: POST /api/users/register */
    @POST("users/register")
    Call<UserInfoDto> register(@Body RegisterUserRequestDto body);

    /** Lấy thông tin user và role: GET /api/users/info */
    @GET("users/info")
    Call<UserInfoDto> getUserInfo();

    /** Đăng ký FCM device token: POST /api/users/device-token */
    @POST("users/device-token")
    Call<Void> addDeviceToken(@Body DeviceTokenRequestDto body);

    /** Xóa FCM device token khi đăng xuất: DELETE /api/users/device-token */
    @DELETE("users/device-token")
    Call<Void> removeDeviceToken(@Query("deviceToken") String deviceToken);
}
