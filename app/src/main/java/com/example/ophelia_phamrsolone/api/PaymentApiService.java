package com.example.ophelia_phamrsolone.api;

import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateZaloPayResponseDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * Retrofit interface tương ứng với PaymentsController (payments) của backend NestJS.
 */
public interface PaymentApiService {

    /** Tạo đơn thanh toán ZaloPay: POST /api/payments/zalopay/create */
    @POST("payments/zalopay/create")
    Call<CreateZaloPayResponseDto> createZaloPayOrder(@Body CreateZaloPayRequestDto body);
}
