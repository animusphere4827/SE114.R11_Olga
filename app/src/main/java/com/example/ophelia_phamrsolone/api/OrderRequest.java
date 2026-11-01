package com.example.ophelia_phamrsolone.api;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** Body gửi lên POST /orders */
public class OrderRequest {

    @SerializedName("items")
    public List<OrderItemDto> items;

    @SerializedName("address")
    public String address;

    @SerializedName("payment_method")
    public String paymentMethod; // "COD" hoặc "WALLET"

    public static class OrderItemDto {
        @SerializedName("food_id")
        public String foodId;

        @SerializedName("quantity")
        public int quantity;

        @SerializedName("note")
        public String note;

        public OrderItemDto(String foodId, int quantity, String note) {
            this.foodId = foodId;
            this.quantity = quantity;
            this.note = note;
        }
    }
}
