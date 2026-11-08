package com.example.ophelia_phamrsolone.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Collection;

/**
 * R11: Trạng thái chung của một màn hình/danh sách: LOADING → SUCCESS | EMPTY | ERROR.
 * Dùng cùng {@link StateView} để mọi màn hiển thị loading/empty/error giống nhau,
 * và sau này dùng làm giá trị của LiveData trong ViewModel (R27).
 */
public final class UiState<T> {

    public enum Status { LOADING, SUCCESS, EMPTY, ERROR }

    @NonNull public final Status status;
    @Nullable public final T data;
    @Nullable public final String message;

    private UiState(@NonNull Status status, @Nullable T data, @Nullable String message) {
        this.status = status;
        this.data = data;
        this.message = message;
    }

    public static <T> UiState<T> loading() {
        return new UiState<>(Status.LOADING, null, null);
    }

    /** Danh sách rỗng / null tự chuyển thành EMPTY. */
    public static <T> UiState<T> success(@Nullable T data) {
        boolean empty = data == null
                || (data instanceof Collection && ((Collection<?>) data).isEmpty());
        return new UiState<>(empty ? Status.EMPTY : Status.SUCCESS, data, null);
    }

    public static <T> UiState<T> empty(@Nullable String message) {
        return new UiState<>(Status.EMPTY, null, message);
    }

    public static <T> UiState<T> error(@Nullable String message) {
        return new UiState<>(Status.ERROR, null,
                message == null || message.trim().isEmpty() ? "Đã có lỗi xảy ra, vui lòng thử lại" : message);
    }

    public boolean isLoading() { return status == Status.LOADING; }
    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isEmpty()   { return status == Status.EMPTY; }
    public boolean isError()   { return status == Status.ERROR; }

    @NonNull
    @Override
    public String toString() {
        return "UiState{" + status + (message != null ? ", " + message : "") + "}";
    }
}
