package com.example.ophelia_phamrsolone.api;

import com.google.gson.annotations.SerializedName;

/** Phản hồi từ POST /orders */
public class OrderResponse {
    @SerializedName("order_id")
    public String orderId;

    @SerializedName("status")
    public String status;

    @SerializedName("message")
    public String message;
}
