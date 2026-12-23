package com.example.ophelia_phamrsolone.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import retrofit2.Response;

/** Đọc câu báo lỗi backend trả về ({message: "..."} hoặc {message: ["...", ...]}) để hiện cho người dùng. */
public final class ApiErrors {
    private ApiErrors() {}

    public static String messageOf(Response<?> res, String fallback) {
        try {
            if (res.errorBody() == null) return fallback + " (HTTP " + res.code() + ")";
            JsonObject body = JsonParser.parseString(res.errorBody().string()).getAsJsonObject();
            JsonElement message = body.get("message");
            if (message != null && message.isJsonArray() && message.getAsJsonArray().size() > 0) {
                return message.getAsJsonArray().get(0).getAsString();
            }
            if (message != null && message.isJsonPrimitive()) return message.getAsString();
        } catch (Exception ignored) {
            // Body không phải JSON: dùng câu mặc định
        }
        return fallback + " (HTTP " + res.code() + ")";
    }
}
