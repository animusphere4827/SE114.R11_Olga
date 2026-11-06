package com.example.ophelia_phamrsolone.util;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.util.Log;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * F10: LocationHelper – Quản lý quyền vị trí và FusedLocationProviderClient.
 * Lấy tọa độ GPS thời gian thực và chuyển đổi thành địa chỉ có thể đọc được bằng Geocoder.
 */
public final class LocationHelper {

    private static final String TAG = "LocationHelper";
    public static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    public interface LocationResultCallback {
        void onLocationFound(String address, double latitude, double longitude);
        void onError(String errorMessage);
    }

    /** Kiểm tra xem ứng dụng đã được cấp quyền vị trí hay chưa */
    public static boolean hasLocationPermission(Context context) {
        int fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION);
        int coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION);
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED;
    }

    /** Yêu cầu người dùng cấp quyền vị trí */
    public static void requestLocationPermission(Activity activity) {
        ActivityCompat.requestPermissions(
                activity,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                LOCATION_PERMISSION_REQUEST_CODE
        );
    }

    /**
     * Lấy vị trí thời gian thực từ FusedLocationProviderClient và dịch sang tên địa chỉ tiếng Việt.
     */
    public static void fetchCurrentLocation(Activity activity, LocationResultCallback callback) {
        if (!hasLocationPermission(activity)) {
            callback.onError("Chưa được cấp quyền truy cập vị trí");
            return;
        }

        try {
            FusedLocationProviderClient fusedClient = LocationServices.getFusedLocationProviderClient(activity);
            CancellationTokenSource cts = new CancellationTokenSource();

            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                    .addOnSuccessListener(activity, location -> {
                        if (location != null) {
                            String address = reverseGeocode(activity, location.getLatitude(), location.getLongitude());
                            callback.onLocationFound(address, location.getLatitude(), location.getLongitude());
                        } else {
                            // Fallback lấy last location
                            fusedClient.getLastLocation().addOnSuccessListener(activity, lastLoc -> {
                                if (lastLoc != null) {
                                    String address = reverseGeocode(activity, lastLoc.getLatitude(), lastLoc.getLongitude());
                                    callback.onLocationFound(address, lastLoc.getLatitude(), lastLoc.getLongitude());
                                } else {
                                    callback.onError("Không lấy được tín hiệu GPS");
                                }
                            }).addOnFailureListener(e -> callback.onError("Lỗi định vị: " + e.getMessage()));
                        }
                    })
                    .addOnFailureListener(activity, e -> {
                        Log.e(TAG, "Lỗi khi lấy vị trí", e);
                        callback.onError("Lỗi khi lấy vị trí: " + e.getMessage());
                    });
        } catch (SecurityException se) {
            callback.onError("Thiếu quyền bảo mật truy cập vị trí");
        }
    }

    /**
     * Chuyển đổi tọa độ (Latitude, Longitude) thành địa chỉ dễ hiểu
     */
    public static String reverseGeocode(Context context, double lat, double lng) {
        Geocoder geocoder = new Geocoder(context, new Locale("vi", "VN"));
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address a = addresses.get(0);
                StringBuilder sb = new StringBuilder();

                // Số nhà và đường
                if (a.getThoroughfare() != null) {
                    if (a.getSubThoroughfare() != null) {
                        sb.append(a.getSubThoroughfare()).append(" ");
                    }
                    sb.append(a.getThoroughfare());
                } else if (a.getFeatureName() != null && !a.getFeatureName().equals(a.getCountryName())) {
                    sb.append(a.getFeatureName());
                }

                // Phường / Xã
                if (a.getSubLocality() != null) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(a.getSubLocality());
                }

                // Quận / Huyện
                if (a.getSubAdminArea() != null) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(a.getSubAdminArea());
                } else if (a.getLocality() != null) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(a.getLocality());
                }

                // Thành phố
                if (a.getAdminArea() != null && !sb.toString().contains(a.getAdminArea())) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(a.getAdminArea());
                }

                if (sb.length() > 0) {
                    return sb.toString();
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Geocoder reverse fail: " + e.getMessage());
        }

        // Tọa độ làm fallback
        return String.format(Locale.getDefault(), "Tọa độ: %.4f, %.4f", lat, lng);
    }
}
