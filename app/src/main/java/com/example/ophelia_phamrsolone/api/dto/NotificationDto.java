package com.example.ophelia_phamrsolone.api.dto;

import com.google.gson.annotations.SerializedName;

public class NotificationDto {
    @SerializedName("id")
    public Long id;

    @SerializedName("title")
    public String title;

    @SerializedName("content")
    public String content;

    @SerializedName("dateTime")
    public String dateTime;

    @SerializedName("isRead")
    public Boolean isRead;

    public NotificationDto() {}

    public NotificationDto(Long id, String title, String content, String dateTime, Boolean isRead) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.dateTime = dateTime;
        this.isRead = isRead;
    }
}
