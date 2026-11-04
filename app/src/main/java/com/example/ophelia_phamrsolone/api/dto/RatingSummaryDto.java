package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class RatingSummaryDto {
    @SerializedName("avgRating")
    public Double avgRating;

    @SerializedName("number")
    public Integer number;
}
