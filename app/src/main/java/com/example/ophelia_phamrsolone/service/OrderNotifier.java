package com.example.ophelia_phamrsolone.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import androidx.core.app.NotificationCompat;
import com.example.ophelia_phamrsolone.MainActivity;
import com.example.ophelia_phamrsolone.R;
import com.example.ophelia_phamrsolone.api.TokenManager;
import com.example.ophelia_phamrsolone.api.dto.NotificationDto;
import com.example.ophelia_phamrsolone.repository.NotificationRepository;
import com.example.ophelia_phamrsolone.repository.ApiCalls.ResultCallback;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * F19: Khi app đang mở, định kỳ tải thông báo từ backend và hiện thông báo trên máy cho mục mới.
 * App đã đóng thì không nhận được gì; các mục bị lỡ sẽ hiện ở lần mở app tiếp theo.
 */
public class OrderNotifier {
    public static final String EXTRA_ORDER_ID = "extra_order_id";
    public static final String EXTRA_TARGET_SCREEN = "extra_target_screen";
    private static final String CHANNEL_ID = "crypter_food_orders";
    private static final long INTERVAL_MS = 15_000;
    /** Mở app sau thời gian dài thì chỉ báo vài mục mới nhất, phần còn lại xem trong hộp thông báo. */
    private static final int MAX_SHOWN = 3;
    private static final Pattern ORDER_ID = Pattern.compile("đơn[^\\d]*(\\d+)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = this::poll;
    /** Tăng mỗi lần start/stop để bỏ qua response của lượt cũ (ví dụ trước khi đăng xuất). */
    private int generation;

    public OrderNotifier(Context context) {
        this.context = context.getApplicationContext();
    }

    public void start() {
        stop();
        poll();
    }

    public void stop() {
        generation++;
        handler.removeCallbacks(poll);
    }

    private void poll() {
        int current = generation;
        NotificationRepository.getNotifications(new ResultCallback<List<NotificationDto>>() {
            @Override public void onSuccess(List<NotificationDto> list) {
                if (current != generation) return;
                showNew(list);
                handler.postDelayed(poll, INTERVAL_MS);
            }
            @Override public void onError(String message) {
                if (current == generation) handler.postDelayed(poll, INTERVAL_MS);
            }
        });
    }

    /** Backend trả danh sách mới nhất trước. */
    private void showNew(List<NotificationDto> list) {
        TokenManager session = TokenManager.getInstance();
        long lastSeen = session.getLastNotificationId();
        long newest = Math.max(lastSeen, 0);
        int shown = 0;
        for (NotificationDto n : list) {
            if (n.id == null) continue;
            newest = Math.max(newest, n.id);
            // lastSeen < 0: lần đầu sau khi đăng nhập, không báo lại các mục cũ
            if (lastSeen >= 0 && n.id > lastSeen && !Boolean.TRUE.equals(n.isRead) && shown < MAX_SHOWN) {
                show(n);
                shown++;
            }
        }
        if (newest != lastSeen) session.saveLastNotificationId(newest);
    }

    private void show(NotificationDto n) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Thông báo đơn hàng Kryptchi",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Cập nhật trạng thái đơn hàng");
            manager.createNotificationChannel(channel);
        }

        String content = n.content == null ? "" : n.content;
        Intent intent = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Matcher order = ORDER_ID.matcher(content);
        if (order.find()) {
            intent.putExtra(EXTRA_ORDER_ID, order.group(1));
            intent.putExtra(EXTRA_TARGET_SCREEN, "ORDER_DETAIL");
        } else {
            intent.putExtra(EXTRA_TARGET_SCREEN, "NOTIFICATIONS");
        }
        int id = n.id.hashCode();
        PendingIntent open = PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        manager.notify(id, new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(n.title)
                .setContentText(content)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(content))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(open)
                .build());
    }
}
