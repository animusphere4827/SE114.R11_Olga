package com.example.ophelia_phamrsolone.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.example.ophelia_phamrsolone.MainActivity;
import com.example.ophelia_phamrsolone.R;
import com.example.ophelia_phamrsolone.repository.AuthRepository;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * F19: PushNotificationService – Firebase Cloud Messaging Service
 * Nhận thông báo từ backend khi trạng thái đơn hàng thay đổi (Pending -> Approved -> Delivering -> Delivered -> Completed)
 * và mở trực tiếp chi tiết đơn hàng tương ứng khi người dùng click vào thông báo.
 */
public class AppFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "AppFCMService";
    public static final String CHANNEL_ID = "crypter_food_orders";
    public static final String EXTRA_ORDER_ID = "extra_order_id";
    public static final String EXTRA_TARGET_SCREEN = "extra_target_screen";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "FCM Device Token updated: " + token);
        // Tự động đăng ký lại device token mới với backend nếu người dùng đang đăng nhập
        try {
            AuthRepository.getInstance().registerDeviceToken();
        } catch (Exception e) {
            Log.w(TAG, "Không thể đăng ký device token mới: " + e.getMessage());
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title = "CrypterFood";
        String body = "";
        String orderId = null;
        String type = "order";

        if (remoteMessage.getData().size() > 0) {
            if (remoteMessage.getData().containsKey("title")) {
                title = remoteMessage.getData().get("title");
            }
            if (remoteMessage.getData().containsKey("body")) {
                body = remoteMessage.getData().get("body");
            }
            if (remoteMessage.getData().containsKey("orderId")) {
                orderId = remoteMessage.getData().get("orderId");
            }
            if (remoteMessage.getData().containsKey("type")) {
                type = remoteMessage.getData().get("type");
            }
        }

        if (remoteMessage.getNotification() != null) {
            if (remoteMessage.getNotification().getTitle() != null) {
                title = remoteMessage.getNotification().getTitle();
            }
            if (remoteMessage.getNotification().getBody() != null) {
                body = remoteMessage.getNotification().getBody();
            }
        }

        showNotification(title, body, orderId, type);
    }

    private void showNotification(String title, String body, String orderId, String type) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Thông báo đơn hàng CrypterFood",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Cập nhật trạng thái đơn hàng và tin khuyến mãi");
            channel.enableVibration(true);
            manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (orderId != null && !orderId.isEmpty()) {
            intent.putExtra(EXTRA_ORDER_ID, orderId);
            intent.putExtra(EXTRA_TARGET_SCREEN, "ORDER_DETAIL");
        } else {
            intent.putExtra(EXTRA_TARGET_SCREEN, "NOTIFICATIONS");
        }

        int requestCode = (int) (System.currentTimeMillis() % 100000);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, requestCode, intent,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                        ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                        : PendingIntent.FLAG_UPDATE_CURRENT
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent);

        manager.notify((int) System.currentTimeMillis(), builder.build());
    }
}
