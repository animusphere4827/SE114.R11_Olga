package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RatingSubmitRequestDto {
    @SerializedName("star")
    public Integer star;

    @SerializedName("comment")
    public String comment;

    public RatingSubmitRequestDto() {}

    public RatingSubmitRequestDto(Integer star, String comment) {
        this.star = star;
        this.comment = comment;
    }
}
