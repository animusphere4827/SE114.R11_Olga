package com.example.ophelia_phamrsolone.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.ophelia_phamrsolone.R;

/**
 * R11: View trạng thái dùng chung (loading / empty / error + nút Thử lại).
 *
 * Cách dùng trong layout:
 * <pre>
 * &lt;com.example.ophelia_phamrsolone.ui.StateView
 *     android:id="@+id/state_view"
 *     android:layout_width="match_parent"
 *     android:layout_height="match_parent" /&gt;
 * </pre>
 * Trong code:
 * <pre>
 * stateView.setOnRetryListener(v -> load());
 * stateView.render(UiState.loading());
 * repo.getX(new Callback() {
 *     onSuccess(list) { stateView.render(UiState.success(list)); adapter.submit(list); }
 *     onError(msg)    { stateView.render(UiState.error(msg)); }
 * });
 * </pre>
 * Khi trạng thái là SUCCESS, StateView tự ẩn để nội dung bên dưới hiện ra.
 */
public class StateView extends FrameLayout {

    private ProgressBar progress;
    private TextView message;
    private Button retry;
    private String emptyText;

    public StateView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public StateView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        LayoutInflater.from(context).inflate(R.layout.view_state, this, true);
        progress = findViewById(R.id.state_progress);
        message = findViewById(R.id.state_message);
        retry = findViewById(R.id.state_retry);
        emptyText = context.getString(R.string.state_empty_default);
        setVisibility(GONE);
    }

    /** Câu hiển thị khi danh sách rỗng, ví dụ "Chưa có đơn hàng nào". */
    public void setEmptyText(@Nullable String text) {
        if (text != null) emptyText = text;
    }

    public void setOnRetryListener(@Nullable View.OnClickListener listener) {
        retry.setOnClickListener(listener);
    }

    public void render(@NonNull UiState<?> state) {
        switch (state.status) {
            case LOADING:
                setVisibility(VISIBLE);
                progress.setVisibility(VISIBLE);
                message.setVisibility(GONE);
                retry.setVisibility(GONE);
                break;
            case EMPTY:
                setVisibility(VISIBLE);
                progress.setVisibility(GONE);
                message.setVisibility(VISIBLE);
                message.setText(state.message != null ? state.message : emptyText);
                retry.setVisibility(GONE);
                break;
            case ERROR:
                setVisibility(VISIBLE);
                progress.setVisibility(GONE);
                message.setVisibility(VISIBLE);
                message.setText(state.message);
                retry.setVisibility(retry.hasOnClickListeners() ? VISIBLE : GONE);
                break;
            case SUCCESS:
            default:
                setVisibility(GONE);
                break;
        }
    }
}
