package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.AuthRequestDto;
import com.example.ophelia_phamrsolone.api.dto.AuthSessionDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

/** Đăng nhập bằng email + mật khẩu qua backend (backend gọi Supabase Auth). */
public interface AuthApiService {
    @POST("auth/signup")
    Call<AuthSessionDto> signUp(@Body AuthRequestDto body);

    @POST("auth/login")
    Call<AuthSessionDto> login(@Body AuthRequestDto body);

    @POST("auth/refresh")
    Call<AuthSessionDto> refresh(@Body AuthRequestDto body);

    @POST("auth/logout")
    Call<Void> logout(@Header("Authorization") String authorization);
}
