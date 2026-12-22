package com.example.ophelia_phamrsolone.repository;

import androidx.annotation.NonNull;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class ApiCalls {
    private static final String NETWORK_ERROR = "Không thể kết nối máy chủ. Vui lòng thử lại.";

    private ApiCalls() {}

    public interface ResultCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public interface ActionCallback {
        void onSuccess();
        void onError(String message);
    }

    static <T> void request(Call<T> call, String error, ResultCallback<T> callback) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(error + " (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable cause) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }

    // Thao tác chỉ cần mã HTTP thành công, kể cả khi server trả 204.
    static <T> void action(Call<T> call, String error, ActionCallback callback) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                if (response.isSuccessful()) callback.onSuccess();
                else callback.onError(error + " (HTTP " + response.code() + ")");
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable cause) {
                callback.onError(NETWORK_ERROR);
            }
        });
    }
}
