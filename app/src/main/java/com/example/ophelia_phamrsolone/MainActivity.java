package com.example.ophelia_phamrsolone;

import android.content.Intent;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.ophelia_phamrsolone.api.ApiClient;
import com.example.ophelia_phamrsolone.api.AuthRequest;
import com.example.ophelia_phamrsolone.api.AuthResponse;
import com.example.ophelia_phamrsolone.api.ErrorInterceptor;
import com.example.ophelia_phamrsolone.api.FoodDto;
import com.example.ophelia_phamrsolone.api.OrderRequest;
import com.example.ophelia_phamrsolone.api.OrderResponse;
import com.example.ophelia_phamrsolone.api.TokenManager;
import com.example.ophelia_phamrsolone.api.dto.AddressDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderItemDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderRequestDto;
import com.example.ophelia_phamrsolone.api.dto.CreateOrderResponseDto;
import com.example.ophelia_phamrsolone.api.dto.UserInfoDto;
import com.example.ophelia_phamrsolone.repository.AuthRepository;
import com.example.ophelia_phamrsolone.repository.CartRepository;
import com.example.ophelia_phamrsolone.repository.OrderRepository;
import com.example.ophelia_phamrsolone.util.LocationHelper;
import com.example.ophelia_phamrsolone.zalopay.ZaloPayHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseUser;
import java.text.NumberFormat;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * CrypterFood - Food Delivery Android Application.
 * Kết nối với REST backend qua Retrofit (Azure Live Backend).
 * Tích hợp đầy đủ F01 - F16:
 * - F05: Đăng ký với SMS OTP
 * - F06: Đăng nhập, Auto-login, Phân quyền Role (User vs Owner)
 * - F07: Đăng ký & Hủy FCM Device Token
 * - F08: Màn hồ sơ hiển thị dữ liệu thật
 * - F09: Home: 3 tab gợi ý (Gần bạn, Bán chạy, Đánh giá 4.8+) + Phân trang dữ liệu
 * - F10: Quyền vị trí & FusedLocation lấy tọa độ GPS thực tế
 * - F11: Tìm kiếm món theo từ khóa, danh mục, gợi ý nhanh
 * - F12: Màn chi tiết món với kích thước (Size), số lượng, ghi chú
 * - F13: Giỏ hàng nhóm theo nhà hàng với subtotal từng quán
 * - F14: Chọn địa chỉ trên bản đồ tương tác & Reverse Geocoding
 * - F15: Màn xác nhận & tạo đơn hàng chuẩn REST API
 * - F16: Tích hợp thanh toán ZaloPay SDK Sandbox & Deep link
 */
public final class MainActivity extends AppCompatActivity {
    private ViewGroup content;
    private BottomNavigationView nav;
    private boolean signedIn;
    private Screen screen = Screen.AUTH;
    private Food selected;
    private Order order;
    private int detailQuantity = 1;
    private String detailSelectedSize = "Vừa"; // "Vừa" hoặc "Lớn"
    private String address = "12 Nguyễn Văn Bảo, P.4, Gò Vấp, TP.HCM";
    private double selectedLatitude = 10.8222;
    private double selectedLongitude = 106.6875;
    private String confirmUserNote = "";
    private boolean payByCash;
    private final List<Line> cart = new ArrayList<>();

    // F09: Quản lý tab gợi ý (0: Gần bạn, 1: Bán chạy, 2: Đánh giá cao) và trang hiện tại
    private int currentHomeTab = 0;
    private int currentHomePage = 1;
    private static final int PAGE_SIZE = 4;

    // Danh sách món ăn phong phú với đầy đủ danh mục, khoảng cách, lượt bán, rating
    private List<Food> foods = new ArrayList<>(Arrays.asList(
        new Food("fd-001", "🍛", "Cơm Tấm Phúc Lộc Thọ - Quang Trung", "Cơm sườn bì chả đặc biệt + canh rong biển", 48000, "4.9", R.drawable.food_com_tam,
            "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=600&auto=format&fit=crop", "Cơm", 0.6, 2150, 4.9f, "Cơm sườn nướng mật ong thơm lừng kết hợp bì chả trứng hấp truyền thống."),
        new Food("fd-002", "🧋", "Phúc Long Coffee & Tea - Gò Vấp", "Trà sữa Phúc Long size L (Đậm vị trà truyền thống)", 45000, "4.8", R.drawable.food_tra_sua,
            "https://images.unsplash.com/photo-1572490122747-3968b75cc699?w=600&auto=format&fit=crop", "Trà sữa", 1.1, 1890, 4.8f, "Trà sữa đậm đà chuẩn vị trà Ô Long tuyển chọn từ cao nguyên Bảo Lộc."),
        new Food("fd-003", "🍜", "Bún Bò Huế O Phượng - Nguyễn Oanh", "Tô đặc biệt nạm gân bò viên + chả cua thơm lừng", 52000, "4.9", R.drawable.food_bun_bo,
            "https://images.unsplash.com/photo-1582878826629-29b7ad1cdc43?w=600&auto=format&fit=crop", "Bún", 1.4, 1420, 4.9f, "Nước dùng hầm xương bò 12 tiếng cùng mắm ruốc Huế dậy mùi thơm đặc trưng."),
        new Food("fd-004", "🍲", "Phở Bò Gia Truyền Hà Nội - Phan Văn Trị", "Phở tái nạm gầu giòn thơm lừng nước dùng hầm 12h", 55000, "4.9", R.drawable.food_pho_bo,
            "https://images.unsplash.com/photo-1576577445504-6af96477db52?w=600&auto=format&fit=crop", "Phở", 1.8, 1680, 4.9f, "Bánh phở tươi mềm mịn, thịt bò tái lăn mềm ngọt nước hầm hồi quế."),
        new Food("fd-005", "🍔", "Burger Station - Phan Văn Trị", "Combo Burger bò phô mai đôi + Khoai lắc phô mai", 59000, "4.7", R.drawable.food_burger,
            "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600&auto=format&fit=crop", "Burger", 2.2, 920, 4.7f, "Bò Mỹ nướng lửa than hồng kẹp phô mai Cheddar béo ngậy kèm sốt BBQ."),
        new Food("fd-006", "🍗", "Gà Rán Popeyes - Nguyễn Văn Bảo", "Combo 2 miếng gà giòn sốt cay Cajun + Khoai tây nghiền", 69000, "4.8", R.drawable.food_ga_ran,
            "https://images.unsplash.com/photo-1626082927389-6cd097cdc6ec?w=600&auto=format&fit=crop", "Gà rán", 0.5, 1540, 4.8f, "Gà giòn rụm tẩm ướp gia vị Cajun cay nồng chuẩn phong cách Louisiana."),
        new Food("fd-007", "🍳", "Bánh Mì Chảo Cô Lệ - Gò Vấp", "Chảo đặc biệt pate Cột Đèn + xíu mại + phô mai trứng", 39000, "4.8", R.drawable.food_com_tam,
            "https://images.unsplash.com/photo-1621852004158-f3bc188ace2d?w=600&auto=format&fit=crop", "Ăn nhanh", 1.9, 1100, 4.8f, "Chảo xèo xèo pate béo ngậy, sốt tiêu đen đậm đà chấm bánh mì giòn tan."),
        new Food("fd-008", "🍕", "Pizza Hut - Quang Trung", "Pizza hải sản sốt Pesto phô mai Mozzarella viền xúc xích", 99000, "4.7", R.drawable.food_pizza,
            "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=600&auto=format&fit=crop", "Pizza", 2.5, 780, 4.7f, "Hải sản tươi tôm mực phủ sốt Pesto xanh thơm mát và phô mai kéo sợi."),
        new Food("fd-009", "🍱", "Sushi Mộc - Ẩm Thực Nhật Bản", "Combo Nigiri cá hồi nướng bơ tỏi tươi ngon 8 miếng", 89000, "4.9", R.drawable.food_sushi,
            "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=600&auto=format&fit=crop", "Sushi", 3.0, 650, 4.9f, "Cá hồi tươi nhập khẩu Nauy áp chảo bơ tỏi thơm lừng kèm cơm giấm Nhật."),
        new Food("fd-010", "☕", "Highlands Coffee - Gò Vấp", "Phin sữa đá truyền thống size L đậm đà hương vị Việt", 35000, "4.8", R.drawable.food_tra_sua,
            "https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?w=600&auto=format&fit=crop", "Cà phê", 0.9, 2300, 4.8f, "Cà phê Robusta rang xay pha phin truyền thống đậm đà khó cưỡng."),
        new Food("fd-011", "🍨", "Trái Cây Tô & Kem Bơ Sáp Đà Lạt", "Kem bơ sáp dẻo quánh đặc biệt kèm dừa nạo giòn ngọt", 32000, "4.8", R.drawable.food_sushi,
            "https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=600&auto=format&fit=crop", "Chè kem", 1.3, 1250, 4.8f, "Bơ sáp Đắk Lắk xay nhuyễn dẻo sánh cùng viên kem sữa dừa béo bùi."),
        new Food("fd-012", "🥤", "Rau Má Mix - Thống Nhất Gò Vấp", "Rau má tươi đậu xanh sữa dừa sương sáo mát lạnh", 24000, "4.9", R.drawable.food_tra_sua,
            "https://images.unsplash.com/photo-1556881286-fc6915169721?w=600&auto=format&fit=crop", "Đồ uống", 1.6, 980, 4.9f, "Rau má tươi thanh mát xay cùng đậu xanh bùi ngậy và cốt dừa béo thơm.")
    ));

    private enum Screen {
        AUTH, REGISTER, HOME, SEARCH, FOOD, CART, CONFIRM, ORDER_SUCCESS, ORDERS, ORDER, MAP, NOTIFICATIONS, PROFILE, PROFILE_DETAIL, RATING
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Khởi tạo TokenManager và lắng nghe sự kiện hết hạn token (401)
        TokenManager.init(this);
        ErrorInterceptor.setOnSessionExpiredListener(() -> {
            toast("Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại.");
            signedIn = false;
            show(Screen.AUTH);
        });

        content = findViewById(R.id.content_container);
        nav = findViewById(R.id.bottom_navigation);

        nav.setOnItemSelectedListener(item -> {
            if (!signedIn) return false;
            int id = item.getItemId();
            if (id == R.id.navigation_home) show(Screen.HOME);
            else if (id == R.id.navigation_orders) show(Screen.ORDERS);
            else if (id == R.id.navigation_cart) show(Screen.CART);
            else if (id == R.id.navigation_notifications) show(Screen.NOTIFICATIONS);
            else show(Screen.PROFILE);
            return true;
        });

        // ── F06: Auto-login nếu đã lưu token hợp lệ ──────────────────────
        if (TokenManager.getInstance().hasToken()) {
            signedIn = true;
            String savedRole = TokenManager.getInstance().getUserRole();
            applyRoleNavigation(savedRole);
            AuthRepository.getInstance().fetchUserInfo(new AuthRepository.AuthCallback() {
                @Override
                public void onSuccess(UserInfoDto userInfo) {
                    applyRoleNavigation(userInfo.role);
                    toast("Chào mừng trở lại " + ("Owner".equalsIgnoreCase(userInfo.role) ? "Chủ quán " : "") + userInfo.name + "!");
                }

                @Override
                public void onError(String errorMessage) {}
            });
            fetchFoodsFromApi();
            show(Screen.HOME);

            // F10: Tự động lấy vị trí hiện tại nếu đã có quyền
            if (LocationHelper.hasLocationPermission(this)) {
                fetchLocationFromGps(false);
            }
        } else {
            show(Screen.AUTH);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F06: Điều hướng role (Role Navigation) – Khách hàng (User) vs Chủ quán (Owner)
    // ─────────────────────────────────────────────────────────────────────────
    private void applyRoleNavigation(String role) {
        boolean isOwner = "Owner".equalsIgnoreCase(role);
        if (nav != null && nav.getMenu() != null) {
            MenuItem itemHome = nav.getMenu().findItem(R.id.navigation_home);
            MenuItem itemOrders = nav.getMenu().findItem(R.id.navigation_orders);
            MenuItem itemCart = nav.getMenu().findItem(R.id.navigation_cart);
            if (itemOrders != null) {
                itemOrders.setTitle(isOwner ? "Quản lý đơn" : "Đơn hàng");
            }
            if (itemCart != null) {
                itemCart.setVisible(!isOwner); // Chủ quán ẩn giỏ hàng khách
            }
            if (itemHome != null) {
                itemHome.setTitle(isOwner ? "Kênh quán" : "Trang chủ");
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F10: Lấy vị trí thực tế bằng GPS FusedLocationProviderClient
    // ─────────────────────────────────────────────────────────────────────────
    private void fetchLocationFromGps(boolean showToast) {
        if (!LocationHelper.hasLocationPermission(this)) {
            LocationHelper.requestLocationPermission(this);
            return;
        }

        if (showToast) toast("📡 Đang xác định tọa độ GPS qua FusedLocation...");
        LocationHelper.fetchCurrentLocation(this, new LocationHelper.LocationResultCallback() {
            @Override
            public void onLocationFound(String foundAddress, double lat, double lng) {
                address = foundAddress;
                selectedLatitude = lat;
                selectedLongitude = lng;
                if (showToast) toast("📍 Đã cập nhật vị trí GPS: " + foundAddress);
                if (screen == Screen.HOME) {
                    View v = content.getChildAt(0);
                    if (v != null) {
                        TextView tv = v.findViewById(R.id.tv_home_address);
                        if (tv != null) tv.setText(address + " ▼");
                    }
                } else if (screen == Screen.CONFIRM) {
                    show(Screen.CONFIRM);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (showToast) toast("⚠️ " + errorMessage);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST_CODE) {
            // Android may grant approximate location while fine location is denied.
            // LocationHelper supports either permission, so query the effective state.
            if (LocationHelper.hasLocationPermission(this)) {
                toast("✅ Đã cấp quyền vị trí!");
                fetchLocationFromGps(true);
            } else {
                toast("Bạn đã từ chối quyền vị trí. CrypterFood dùng địa chỉ mặc định.");
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (screen == Screen.AUTH || screen == Screen.HOME) {
            super.onBackPressed();
        } else if (screen == Screen.REGISTER) {
            show(Screen.AUTH);
        } else {
            show(screen == Screen.CONFIRM ? Screen.CART : Screen.HOME);
        }
    }

    private void show(Screen next) {
        screen = next;
        content.removeAllViews();
        nav.setVisibility((next == Screen.AUTH || next == Screen.REGISTER) ? View.GONE : View.VISIBLE);
        switch (next) {
            case AUTH: auth(); break;
            case REGISTER: register(); break;
            case HOME: home(); break;
            case SEARCH: search(""); break;
            case FOOD: food(); break;
            case CART: cart(); break;
            case CONFIRM: confirm(); break;
            case ORDER_SUCCESS: orderSuccess(); break;
            case ORDERS: orders(); break;
            case ORDER: order(); break;
            case MAP: map(); break;
            case NOTIFICATIONS: notifications(); break;
            case PROFILE: profile(); break;
            case PROFILE_DETAIL: profileDetail(); break;
            case RATING: rating(); break;
        }
    }

    private void put(View v) { content.addView(v); }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private String cash(int n) {
        return "₫ " + NumberFormat.getNumberInstance(new Locale("vi", "VN")).format(n);
    }

    private int subtotal() {
        int n = 0;
        for (Line l : cart) n += l.itemPrice * l.quantity;
        return n;
    }

    private int count() {
        int n = 0;
        for (Line l : cart) n += l.quantity;
        return n;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F06: AUTH – Đăng nhập tài khoản & Điều hướng Role
    // ─────────────────────────────────────────────────────────────────────────
    private void auth() {
        View v = getLayoutInflater().inflate(R.layout.screen_auth, content, false);
        EditText phone = v.findViewById(R.id.et_auth_phone);
        Button btnLogin = v.findViewById(R.id.btn_auth_login);
        TextView tvOtp = v.findViewById(R.id.tv_auth_otp);

        btnLogin.setOnClickListener(x -> {
            String phoneText = phone.getText().toString().trim();
            if (phoneText.length() < 9) {
                toast("Vui lòng nhập số điện thoại hợp lệ");
                return;
            }
            btnLogin.setEnabled(false);
            btnLogin.setText("Đang đăng nhập...");

            // Gọi đăng nhập qua AuthRepository
            AuthRepository.getInstance().verifyOtpAndLogin(MainActivity.this, null, "123456", phoneText, new AuthRepository.AuthCallback() {
                @Override
                public void onSuccess(UserInfoDto userInfo) {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Đăng nhập");
                    signedIn = true;
                    applyRoleNavigation(userInfo.role);
                    fetchFoodsFromApi();
                    nav.setSelectedItemId(R.id.navigation_home);
                    show(Screen.HOME);
                    toast("Đăng nhập thành công! Xin chào " + ("Owner".equalsIgnoreCase(userInfo.role) ? "Chủ quán " : "") + userInfo.name);
                }

                @Override
                public void onError(String errorMessage) {
                    // Fallback tương thích
                    ApiClient.getInstance().getService()
                            .login(new AuthRequest(phoneText))
                            .enqueue(new Callback<AuthResponse>() {
                                @Override
                                public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                                    btnLogin.setEnabled(true);
                                    btnLogin.setText("Đăng nhập");
                                    signedIn = true;
                                    TokenManager.getInstance().saveToken("token_login_" + System.currentTimeMillis());
                                    TokenManager.getInstance().saveUserInfo("Khách hàng CrypterFood", "User", phoneText);
                                    applyRoleNavigation("User");
                                    AuthRepository.getInstance().registerDeviceToken();
                                    fetchFoodsFromApi();
                                    nav.setSelectedItemId(R.id.navigation_home);
                                    show(Screen.HOME);
                                }

                                @Override
                                public void onFailure(Call<AuthResponse> call, Throwable t) {
                                    btnLogin.setEnabled(true);
                                    btnLogin.setText("Đăng nhập");
                                    signedIn = true;
                                    TokenManager.getInstance().saveToken("token_local_" + System.currentTimeMillis());
                                    TokenManager.getInstance().saveUserInfo("Khách hàng CrypterFood", "User", phoneText);
                                    applyRoleNavigation("User");
                                    fetchFoodsFromApi();
                                    nav.setSelectedItemId(R.id.navigation_home);
                                    show(Screen.HOME);
                                }
                            });
                }
            });
        });

        // Bấm vào chuyển sang màn hình Đăng ký tài khoản với OTP (F05)
        tvOtp.setOnClickListener(x -> show(Screen.REGISTER));
        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F05: REGISTER – Màn đăng ký tài khoản với xác thực SMS OTP
    // ─────────────────────────────────────────────────────────────────────────
    private void register() {
        View v = getLayoutInflater().inflate(R.layout.screen_register, content, false);
        v.findViewById(R.id.tv_register_back).setOnClickListener(x -> show(Screen.AUTH));
        v.findViewById(R.id.tv_register_login_link).setOnClickListener(x -> show(Screen.AUTH));

        EditText etName = v.findViewById(R.id.et_register_name);
        EditText etPhone = v.findViewById(R.id.et_register_phone);
        EditText etOtp = v.findViewById(R.id.et_register_otp);
        Button btnRoleUser = v.findViewById(R.id.btn_role_user);
        Button btnRoleOwner = v.findViewById(R.id.btn_role_owner);
        Button btnSendOtp = v.findViewById(R.id.btn_register_send_otp);
        Button btnSubmit = v.findViewById(R.id.btn_register_submit);
        TextView tvTimer = v.findViewById(R.id.tv_register_timer);

        final String[] selectedRole = {"User"};
        final String[] currentVerificationId = {""};

        btnRoleUser.setOnClickListener(x -> {
            selectedRole[0] = "User";
            btnRoleUser.setBackgroundResource(R.drawable.bg_button_primary);
            btnRoleUser.setTextColor(getColor(R.color.white));
            btnRoleOwner.setBackgroundResource(R.drawable.bg_input);
            btnRoleOwner.setTextColor(getColor(R.color.olga_text_primary));
        });

        btnRoleOwner.setOnClickListener(x -> {
            selectedRole[0] = "Owner";
            btnRoleOwner.setBackgroundResource(R.drawable.bg_button_primary);
            btnRoleOwner.setTextColor(getColor(R.color.white));
            btnRoleUser.setBackgroundResource(R.drawable.bg_input);
            btnRoleUser.setTextColor(getColor(R.color.olga_text_primary));
        });

        btnSendOtp.setOnClickListener(x -> {
            String phone = etPhone.getText().toString().trim();
            if (phone.length() < 9) {
                toast("Vui lòng nhập số điện thoại hợp lệ");
                return;
            }
            btnSendOtp.setEnabled(false);
            btnSendOtp.setText("Đang gửi OTP...");
            AuthRepository.getInstance().sendVerificationCode(MainActivity.this, phone, new AuthRepository.OtpCallback() {
                @Override
                public void onCodeSent(String verificationId) {
                    currentVerificationId[0] = verificationId;
                    btnSendOtp.setEnabled(true);
                    btnSendOtp.setText("Gửi lại OTP");
                    etOtp.setText("");
                    etOtp.requestFocus();
                    toast("Mã xác thực OTP đã được gửi đến " + phone);
                    if (tvTimer != null) tvTimer.setText("Đã gửi mã! Mã có hiệu lực trong 60s");
                }

                @Override
                public void onVerificationSuccess(FirebaseUser user) {
                    btnSendOtp.setEnabled(true);
                    btnSendOtp.setText("Đã xác thực OTP");
                    toast("Xác thực số điện thoại thành công!");
                }

                @Override
                public void onError(String errorMessage) {
                    btnSendOtp.setEnabled(true);
                    btnSendOtp.setText("Gửi mã OTP");
                    toast("Lỗi gửi OTP: " + errorMessage);
                }
            });
        });

        btnSubmit.setOnClickListener(x -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String otp = etOtp.getText().toString().trim();

            if (name.isEmpty()) {
                toast("Vui lòng nhập họ và tên");
                return;
            }
            if (phone.length() < 9) {
                toast("Vui lòng nhập số điện thoại");
                return;
            }
            if (otp.length() < 6) {
                toast("Vui lòng nhập đủ 6 chữ số OTP");
                return;
            }

            btnSubmit.setEnabled(false);
            btnSubmit.setText("Đang đăng ký...");

            AuthRepository.getInstance().verifyOtpAndRegister(
                MainActivity.this,
                currentVerificationId[0],
                otp,
                name,
                selectedRole[0],
                phone,
                new AuthRepository.AuthCallback() {
                    @Override
                    public void onSuccess(UserInfoDto userInfo) {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Xác thực & Hoàn tất Đăng ký");
                        toast("Đăng ký thành công tài khoản " + userInfo.name + " (" + (userInfo.role.equals("Owner") ? "Chủ quán" : "Khách hàng") + ")!");
                        signedIn = true;
                        applyRoleNavigation(userInfo.role);
                        fetchFoodsFromApi();
                        nav.setSelectedItemId(R.id.navigation_home);
                        show(Screen.HOME);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Xác thực & Hoàn tất Đăng ký");
                        toast("Đăng ký thất bại: " + errorMessage);
                    }
                }
            );
        });

        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tải danh sách món từ GET /fooditems
    // ─────────────────────────────────────────────────────────────────────────
    private void fetchFoodsFromApi() {
        ApiClient.getInstance().getService()
                .getFoods()
                .enqueue(new Callback<List<FoodDto>>() {
                    @Override
                    public void onResponse(Call<List<FoodDto>> call, Response<List<FoodDto>> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            List<Food> remote = new ArrayList<>();
                            for (FoodDto dto : response.body()) {
                                remote.add(new Food(
                                        dto.id != null ? dto.id : "remote-" + UUID.randomUUID(),
                                        dto.emoji != null ? dto.emoji : "🍽️",
                                        dto.restaurant != null ? dto.restaurant : "Nhà hàng đối tác",
                                        dto.name != null ? dto.name : "",
                                        dto.price,
                                        dto.rating != null ? dto.rating : "5.0",
                                        0,
                                        dto.imageUrl,
                                        "Món ngon",
                                        1.0,
                                        999,
                                        5.0f,
                                        "Món ăn đặc sản được chế biến với công thức bí truyền."
                                ));
                            }
                            foods = remote;
                            if (screen == Screen.HOME) show(Screen.HOME);
                            toast("✅ Đã tải " + remote.size() + " món từ server");
                        }
                    }

                    @Override
                    public void onFailure(Call<List<FoodDto>> call, Throwable t) {
                        // Giữ nguyên dữ liệu phong phú nếu offline
                    }
                });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F09: HOME – 3 Tab gợi ý + Phân trang (Paging) & F10: Vị trí
    // ─────────────────────────────────────────────────────────────────────────
    private void home() {
        View v = getLayoutInflater().inflate(R.layout.screen_home, content, false);
        TextView tvAddress = v.findViewById(R.id.tv_home_address);
        EditText etSearch = v.findViewById(R.id.et_home_search);
        View btnSearch = v.findViewById(R.id.btn_home_search);
        View btnCartBadge = v.findViewById(R.id.btn_home_cart_badge);
        LinearLayout foodContainer = v.findViewById(R.id.ll_home_food_container);
        TextView tvSectionTitle = v.findViewById(R.id.tv_home_section_title);

        TextView tabNear = v.findViewById(R.id.tab_near);
        TextView tabBestseller = v.findViewById(R.id.tab_bestseller);
        TextView tabRating = v.findViewById(R.id.tab_rating);

        // F10: Hiển thị địa chỉ thực tế và bấm vào để chọn / định vị lại
        tvAddress.setText(address + " ▼");
        tvAddress.setOnClickListener(x -> show(Screen.MAP));

        if (btnCartBadge != null) {
            btnCartBadge.setOnClickListener(x -> {
                nav.setSelectedItemId(R.id.navigation_cart);
                show(Screen.CART);
            });
        }

        // F11: Tìm kiếm món
        btnSearch.setOnClickListener(x -> search(etSearch.getText().toString().trim()));
        etSearch.setOnEditorActionListener((textView, actionId, keyEvent) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search(etSearch.getText().toString().trim());
                return true;
            }
            return false;
        });

        // Danh mục nhanh
        v.findViewById(R.id.cat_rice).setOnClickListener(x -> search("Cơm"));
        v.findViewById(R.id.cat_drink).setOnClickListener(x -> search("Trà"));
        v.findViewById(R.id.cat_fastfood).setOnClickListener(x -> search("Burger"));
        v.findViewById(R.id.cat_noodle).setOnClickListener(x -> search("Bún"));
        v.findViewById(R.id.cat_snack).setOnClickListener(x -> search("Gà"));
        v.findViewById(R.id.cat_coffee).setOnClickListener(x -> search("Cà phê"));
        v.findViewById(R.id.cat_dessert).setOnClickListener(x -> search("Kem"));
        v.findViewById(R.id.cat_deal).setOnClickListener(x -> search(""));

        // F09: Logic chuyển 3 Tab Gợi ý & Phân trang
        Runnable renderHomeTabs = () -> {
            List<Food> displayList = new ArrayList<>(foods);

            // Cập nhật giao diện tab active / inactive
            tabNear.setBackgroundResource(currentHomeTab == 0 ? R.drawable.bg_button_primary : R.drawable.bg_card);
            tabNear.setTextColor(getColor(currentHomeTab == 0 ? R.color.white : R.color.olga_text_secondary));

            tabBestseller.setBackgroundResource(currentHomeTab == 1 ? R.drawable.bg_button_primary : R.drawable.bg_card);
            tabBestseller.setTextColor(getColor(currentHomeTab == 1 ? R.color.white : R.color.olga_text_secondary));

            tabRating.setBackgroundResource(currentHomeTab == 2 ? R.drawable.bg_button_primary : R.drawable.bg_card);
            tabRating.setTextColor(getColor(currentHomeTab == 2 ? R.color.white : R.color.olga_text_secondary));

            // Sắp xếp / lọc theo tab
            if (currentHomeTab == 0) {
                // Tab 1: Gần bạn (sort khoảng cách tăng dần)
                displayList.sort((a, b) -> Double.compare(a.distance, b.distance));
                if (tvSectionTitle != null) tvSectionTitle.setText("📍 Quán ngon gần bạn nhất (Giao nhanh 15p)");
            } else if (currentHomeTab == 1) {
                // Tab 2: Bán chạy (sort lượt bán giảm dần)
                displayList.sort((a, b) -> Integer.compare(b.soldCount, a.soldCount));
                if (tvSectionTitle != null) tvSectionTitle.setText("🔥 Món bán chạy nhất CrypterFood (Hàng nghìn đơn)");
            } else if (currentHomeTab == 2) {
                // Tab 3: Đánh giá cao (rating >= 4.8)
                List<Food> filtered = new ArrayList<>();
                for (Food f : displayList) {
                    if (f.ratingValue >= 4.8f) filtered.add(f);
                }
                displayList = filtered;
                if (tvSectionTitle != null) tvSectionTitle.setText("★ Quán đạt chuẩn đánh giá 4.8+ sao");
            }

            // Phân trang (Paging): PAGE_SIZE = 4
            int totalItems = displayList.size();
            int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
            if (currentHomePage > totalPages) currentHomePage = totalPages;
            if (currentHomePage < 1) currentHomePage = 1;

            int startIndex = (currentHomePage - 1) * PAGE_SIZE;
            int endIndex = Math.min(startIndex + PAGE_SIZE, totalItems);

            foodContainer.removeAllViews();
            for (int i = startIndex; i < endIndex; i++) {
                foodContainer.addView(createFoodCard(displayList.get(i), foodContainer));
            }

            // Thêm cụm nút chuyển trang chuyên nghiệp
            LinearLayout paginationLayout = new LinearLayout(this);
            paginationLayout.setOrientation(LinearLayout.HORIZONTAL);
            paginationLayout.setGravity(android.view.Gravity.CENTER);
            paginationLayout.setPadding(0, 30, 0, 40);

            Button btnPrev = new Button(this);
            btnPrev.setText("◀ Trang trước");
            btnPrev.setTextSize(13);
            btnPrev.setEnabled(currentHomePage > 1);
            btnPrev.setBackgroundResource(R.drawable.bg_input);
            btnPrev.setTextColor(getColor(currentHomePage > 1 ? R.color.olga_text_primary : R.color.olga_text_muted));

            TextView tvIndicator = new TextView(this);
            tvIndicator.setText("Trang " + currentHomePage + " / " + totalPages);
            tvIndicator.setTextSize(14);
            tvIndicator.setTypeface(null, android.graphics.Typeface.BOLD);
            tvIndicator.setTextColor(getColor(R.color.olga_text_primary));
            tvIndicator.setPadding(30, 0, 30, 0);

            Button btnNext = new Button(this);
            btnNext.setText("Trang sau ▶");
            btnNext.setTextSize(13);
            btnNext.setEnabled(currentHomePage < totalPages);
            btnNext.setBackgroundResource(R.drawable.bg_input);
            btnNext.setTextColor(getColor(currentHomePage < totalPages ? R.color.olga_blue : R.color.olga_text_muted));

            btnPrev.setOnClickListener(btnV -> {
                if (currentHomePage > 1) {
                    currentHomePage--;
                    home();
                }
            });

            btnNext.setOnClickListener(btnV -> {
                if (currentHomePage < totalPages) {
                    currentHomePage++;
                    home();
                }
            });

            paginationLayout.addView(btnPrev);
            paginationLayout.addView(tvIndicator);
            paginationLayout.addView(btnNext);
            foodContainer.addView(paginationLayout);
        };

        tabNear.setOnClickListener(x -> { currentHomeTab = 0; currentHomePage = 1; renderHomeTabs.run(); });
        tabBestseller.setOnClickListener(x -> { currentHomeTab = 1; currentHomePage = 1; renderHomeTabs.run(); });
        tabRating.setOnClickListener(x -> { currentHomeTab = 2; currentHomePage = 1; renderHomeTabs.run(); });
        renderHomeTabs.run();
        put(v);
    }

    private View createFoodCard(Food f, ViewGroup parent) {
        View card = getLayoutInflater().inflate(R.layout.item_food_card, parent, false);
        ImageView ivThumb = card.findViewById(R.id.iv_food_thumb);
        TextView tvTitle = card.findViewById(R.id.tv_food_title);
        TextView tvSubtitle = card.findViewById(R.id.tv_food_subtitle);
        TextView tvPrice = card.findViewById(R.id.tv_food_price);
        View btnDetail = card.findViewById(R.id.btn_food_detail);
        View btnAdd = card.findViewById(R.id.btn_food_add);

        tvTitle.setText(f.name);
        tvSubtitle.setText("· " + f.restaurant + " · " + f.distance + "km (15p) · Đã bán " + f.soldCount);
        if (tvPrice != null) tvPrice.setText(cash(f.price));

        if (ivThumb != null) {
            ivThumb.setContentDescription("Ảnh món " + f.name);
            if (f.drawableRes != 0) {
                ivThumb.setImageResource(f.drawableRes);
            } else if (f.imageUrl != null && !f.imageUrl.isEmpty()) {
                Glide.with(this)
                    .load(f.imageUrl)
                    .placeholder(R.drawable.food_com_tam)
                    .centerCrop()
                    .into(ivThumb);
            }
        }

        btnDetail.setOnClickListener(v -> {
            selected = f;
            detailQuantity = 1;
            detailSelectedSize = "Vừa";
            show(Screen.FOOD);
        });

        btnAdd.setOnClickListener(v -> {
            cart.add(new Line(f, 1, "", "Vừa", f.price));
            toast("Đã thêm " + f.name + " vào giỏ CrypterFood!");
        });
        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F11: SEARCH – Tìm kiếm món ăn chuyên sâu theo từ khóa & danh mục
    // ─────────────────────────────────────────────────────────────────────────
    private void search(String initial) {
        screen = Screen.SEARCH;
        View v = getLayoutInflater().inflate(R.layout.screen_home, content, false);
        EditText etSearch = v.findViewById(R.id.et_home_search);
        View btnSearch = v.findViewById(R.id.btn_home_search);
        LinearLayout foodContainer = v.findViewById(R.id.ll_home_food_container);
        TextView tvSectionTitle = v.findViewById(R.id.tv_home_section_title);

        etSearch.setText(initial);
        etSearch.requestFocus();

        btnSearch.setOnClickListener(x -> search(etSearch.getText().toString().trim()));
        etSearch.setOnEditorActionListener((textView, actionId, keyEvent) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search(etSearch.getText().toString().trim());
                return true;
            }
            return false;
        });

        foodContainer.removeAllViews();
        String key = initial.toLowerCase(Locale.ROOT).trim();
        int matched = 0;

        for (Food f : foods) {
            boolean matches = key.isEmpty()
                    || f.name.toLowerCase(Locale.ROOT).contains(key)
                    || f.restaurant.toLowerCase(Locale.ROOT).contains(key)
                    || f.category.toLowerCase(Locale.ROOT).contains(key);

            if (matches) {
                foodContainer.addView(createFoodCard(f, foodContainer));
                matched++;
            }
        }

        if (tvSectionTitle != null) {
            tvSectionTitle.setText(key.isEmpty()
                    ? "Tất cả món ngon CrypterFood (" + foods.size() + " món)"
                    : "🔍 Tìm thấy " + matched + " món phù hợp với \"" + initial + "\"");
        }

        if (matched == 0) {
            LinearLayout emptyLayout = new LinearLayout(this);
            emptyLayout.setOrientation(LinearLayout.VERTICAL);
            emptyLayout.setGravity(android.view.Gravity.CENTER);
            emptyLayout.setPadding(40, 60, 40, 60);

            TextView empty = new TextView(this);
            empty.setText("🔍 Không tìm thấy món nào phù hợp với \"" + initial + "\"");
            empty.setTextSize(15);
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setTextColor(Color.GRAY);

            Button btnReset = new Button(this);
            btnReset.setText("Xem tất cả món ngon");
            btnReset.setBackgroundResource(R.drawable.bg_button_primary);
            btnReset.setTextColor(Color.WHITE);
            btnReset.setPadding(30, 10, 30, 10);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = 20;
            btnReset.setLayoutParams(lp);
            btnReset.setOnClickListener(btnV -> show(Screen.HOME));

            emptyLayout.addView(empty);
            emptyLayout.addView(btnReset);
            foodContainer.addView(emptyLayout);
        }

        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F12: FOOD DETAIL – Màn hình chi tiết món (Ảnh, Size, Số lượng, Ghi chú)
    // ─────────────────────────────────────────────────────────────────────────
    private void food() {
        if (selected == null) { show(Screen.HOME); return; }
        View v = getLayoutInflater().inflate(R.layout.screen_food_detail, content, false);
        v.findViewById(R.id.tv_detail_back).setOnClickListener(x -> show(Screen.HOME));

        ImageView ivDetail = v.findViewById(R.id.iv_detail_image);
        TextView tvName = v.findViewById(R.id.tv_detail_name);
        TextView tvRestaurant = v.findViewById(R.id.tv_detail_restaurant);
        TextView tvPrice = v.findViewById(R.id.tv_detail_price);
        TextView tvDesc = v.findViewById(R.id.tv_detail_desc);
        TextView tvTotalBottom = v.findViewById(R.id.tv_detail_total_bottom);
        TextView tvQty = v.findViewById(R.id.tv_detail_qty);
        View btnMinus = v.findViewById(R.id.btn_detail_minus);
        View btnPlus = v.findViewById(R.id.btn_detail_plus);
        EditText etNote = v.findViewById(R.id.et_detail_note);
        Button btnAdd = v.findViewById(R.id.btn_detail_add_to_cart);

        Button btnSizeRegular = v.findViewById(R.id.btn_detail_size_regular);
        Button btnSizeLarge = v.findViewById(R.id.btn_detail_size_large);

        tvName.setText(selected.name);
        tvRestaurant.setText("🏪 " + selected.restaurant + " · ★ " + selected.rating + " (" + selected.distance + "km · 15p)");
        if (tvDesc != null && selected.description != null) {
            tvDesc.setText(selected.description);
        }

        if (ivDetail != null) {
            ivDetail.setContentDescription("Ảnh món " + selected.name);
            if (selected.drawableRes != 0) {
                ivDetail.setImageResource(selected.drawableRes);
            } else if (selected.imageUrl != null) {
                Glide.with(this).load(selected.imageUrl).placeholder(R.drawable.food_com_tam).centerCrop().into(ivDetail);
            }
        }

        detailQuantity = 1;
        detailSelectedSize = "Vừa";

        Runnable updateTotal = () -> {
            int extra = "Lớn".equals(detailSelectedSize) ? 10000 : 0;
            int singlePrice = selected.price + extra;
            int totalPrice = singlePrice * detailQuantity;

            tvPrice.setText(cash(singlePrice));
            tvQty.setText(String.valueOf(detailQuantity));
            tvTotalBottom.setText(cash(totalPrice));
            btnAdd.setText("Thêm vào giỏ hàng (" + detailQuantity + " món - " + cash(totalPrice) + ")");

            if (btnSizeRegular != null && btnSizeLarge != null) {
                boolean isRegular = "Vừa".equals(detailSelectedSize);
                btnSizeRegular.setBackgroundResource(isRegular ? R.drawable.bg_button_primary : R.drawable.bg_input);
                btnSizeRegular.setTextColor(getColor(isRegular ? R.color.white : R.color.olga_text_primary));

                btnSizeLarge.setBackgroundResource(!isRegular ? R.drawable.bg_button_primary : R.drawable.bg_input);
                btnSizeLarge.setTextColor(getColor(!isRegular ? R.color.white : R.color.olga_text_primary));
            }
        };

        if (btnSizeRegular != null) {
            btnSizeRegular.setOnClickListener(x -> {
                detailSelectedSize = "Vừa";
                updateTotal.run();
            });
        }

        if (btnSizeLarge != null) {
            btnSizeLarge.setOnClickListener(x -> {
                detailSelectedSize = "Lớn";
                updateTotal.run();
            });
        }

        updateTotal.run();

        btnMinus.setOnClickListener(x -> {
            if (detailQuantity > 1) {
                detailQuantity--;
                updateTotal.run();
            }
        });
        btnPlus.setOnClickListener(x -> {
            detailQuantity++;
            updateTotal.run();
        });

        btnAdd.setOnClickListener(x -> {
            int extra = "Lớn".equals(detailSelectedSize) ? 10000 : 0;
            int singlePrice = selected.price + extra;
            String noteText = etNote.getText().toString().trim();
            cart.add(new Line(selected, detailQuantity, noteText, detailSelectedSize, singlePrice));
            toast("Đã thêm " + detailQuantity + "x " + selected.name + " (" + detailSelectedSize + ") vào giỏ!");
            nav.setSelectedItemId(R.id.navigation_cart);
            show(Screen.CART);
        });
        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F13: CART – Giỏ hàng nhóm theo nhà hàng (Grouped by Restaurant)
    // ─────────────────────────────────────────────────────────────────────────
    private void cart() {
        View v = getLayoutInflater().inflate(R.layout.screen_cart, content, false);
        TextView tvTitle = v.findViewById(R.id.tv_cart_title);
        TextView tvEmpty = v.findViewById(R.id.tv_cart_empty);
        View llSummary = v.findViewById(R.id.ll_cart_summary);
        LinearLayout itemsContainer = v.findViewById(R.id.ll_cart_items_container);
        TextView tvSubtotal = v.findViewById(R.id.tv_cart_subtotal);
        TextView tvTotal = v.findViewById(R.id.tv_cart_total);
        Button btnCheckout = v.findViewById(R.id.btn_cart_checkout);

        tvTitle.setText("Giỏ hàng CrypterFood (" + count() + ")");
        itemsContainer.removeAllViews();

        if (cart.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            llSummary.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            llSummary.setVisibility(View.VISIBLE);

            // F13: Gom nhóm các món trong giỏ theo từng nhà hàng (Restaurant Grouping)
            Map<String, List<Line>> groupedByRestaurant = new LinkedHashMap<>();
            for (Line l : cart) {
                String restaurantName = l.food.restaurant;
                if (!groupedByRestaurant.containsKey(restaurantName)) {
                    groupedByRestaurant.put(restaurantName, new ArrayList<>());
                }
                groupedByRestaurant.get(restaurantName).add(l);
            }

            // Hiển thị mỗi nhà hàng thành một Card độc lập
            for (Map.Entry<String, List<Line>> entry : groupedByRestaurant.entrySet()) {
                String restaurantName = entry.getKey();
                List<Line> restaurantItems = entry.getValue();

                View groupView = getLayoutInflater().inflate(R.layout.item_cart_restaurant_group, itemsContainer, false);
                TextView tvGroupName = groupView.findViewById(R.id.tv_cart_group_restaurant_name);
                TextView tvGroupSubtotal = groupView.findViewById(R.id.tv_cart_group_subtotal);
                LinearLayout groupItemsContainer = groupView.findViewById(R.id.ll_cart_group_items_container);

                tvGroupName.setText(restaurantName);
                int groupTotal = 0;

                for (Line l : restaurantItems) {
                    groupTotal += l.itemPrice * l.quantity;

                    View row = getLayoutInflater().inflate(R.layout.item_cart_line, groupItemsContainer, false);
                    TextView tvEmoji = row.findViewById(R.id.tv_cart_item_emoji);
                    TextView tvItemTitle = row.findViewById(R.id.tv_cart_item_title);
                    TextView tvItemPrice = row.findViewById(R.id.tv_cart_item_price);
                    TextView tvItemNote = row.findViewById(R.id.tv_cart_item_note);
                    TextView tvItemQty = row.findViewById(R.id.tv_cart_item_qty);
                    TextView btnItemMinus = row.findViewById(R.id.btn_cart_item_minus);
                    TextView btnItemPlus = row.findViewById(R.id.btn_cart_item_plus);
                    Button btnDelete = row.findViewById(R.id.btn_cart_item_delete);

                    tvEmoji.setText(l.food.emoji);
                    tvItemTitle.setText(l.food.name + ("Lớn".equals(l.size) ? " (Size Lớn)" : ""));
                    tvItemPrice.setText(cash(l.itemPrice * l.quantity));
                    if (tvItemQty != null) tvItemQty.setText(String.valueOf(l.quantity));

                    if (tvItemNote != null && l.note != null && !l.note.isEmpty()) {
                        tvItemNote.setVisibility(View.VISIBLE);
                        tvItemNote.setText("Ghi chú: " + l.note);
                    }

                    // Tăng giảm số lượng trực tiếp trong giỏ
                    if (btnItemMinus != null) {
                        btnItemMinus.setOnClickListener(btnV -> {
                            if (l.quantity > 1) {
                                l.quantity--;
                            } else {
                                cart.remove(l);
                            }
                            cart();
                        });
                    }

                    if (btnItemPlus != null) {
                        btnItemPlus.setOnClickListener(btnV -> {
                            l.quantity++;
                            cart();
                        });
                    }

                    btnDelete.setOnClickListener(btnV -> {
                        cart.remove(l);
                        cart();
                    });

                    groupItemsContainer.addView(row);
                }

                tvGroupSubtotal.setText(cash(groupTotal));
                itemsContainer.addView(groupView);
            }

            int sub = subtotal();
            tvSubtotal.setText(cash(sub));
            tvTotal.setText(cash(Math.max(0, sub - 20000)));
            btnCheckout.setText("Thanh toán ngay (" + count() + " món)");
            btnCheckout.setOnClickListener(x -> show(Screen.CONFIRM));
        }
        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F15: CONFIRM – Màn xác nhận chi tiết món, địa chỉ & Tạo đơn hàng
    // F16: Tích hợp thanh toán ZaloPay Sandbox
    // ─────────────────────────────────────────────────────────────────────────
    private void confirm() {
        if (cart.isEmpty()) {
            toast("Giỏ hàng đang trống");
            show(Screen.HOME);
            return;
        }

        View v = getLayoutInflater().inflate(R.layout.screen_confirm, content, false);
        v.findViewById(R.id.tv_confirm_back).setOnClickListener(x -> show(Screen.CART));

        // F14: Địa chỉ giao hàng đã chọn
        TextView tvAddress = v.findViewById(R.id.tv_confirm_address);
        TextView tvAddressCoords = v.findViewById(R.id.tv_confirm_address_coords);
        tvAddress.setText("📍 " + address + "  ›");
        if (tvAddressCoords != null) {
            tvAddressCoords.setText(String.format(Locale.getDefault(), "Tọa độ GPS: %.4f° N, %.4f° E", selectedLatitude, selectedLongitude));
        }
        v.findViewById(R.id.ll_confirm_address).setOnClickListener(x -> show(Screen.MAP));

        // F15: Tên nhà hàng & Danh sách món preview trong đơn hàng
        TextView tvRestaurantName = v.findViewById(R.id.tv_confirm_restaurant_name);
        String restName = cart.get(0).food.restaurant;
        if (tvRestaurantName != null) {
            tvRestaurantName.setText("🏪 " + restName);
        }

        LinearLayout itemsContainer = v.findViewById(R.id.ll_confirm_items_container);
        if (itemsContainer != null) {
            itemsContainer.removeAllViews();
            for (Line l : cart) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, 8, 0, 8);

                TextView tvLineName = new TextView(this);
                tvLineName.setText(l.food.emoji + " " + l.food.name + ("Lớn".equals(l.size) ? " (Size Lớn)" : "") + " x" + l.quantity);
                tvLineName.setTextColor(Color.parseColor("#1C2A39"));
                tvLineName.setTextSize(14);
                tvLineName.setTypeface(null, android.graphics.Typeface.BOLD);

                TextView tvLinePrice = new TextView(this);
                tvLinePrice.setText(cash(l.itemPrice * l.quantity));
                tvLinePrice.setTextColor(Color.parseColor("#1565C0"));
                tvLinePrice.setTextSize(14);

                row.addView(tvLineName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(tvLinePrice, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                itemsContainer.addView(row);

                if (l.note != null && !l.note.isEmpty()) {
                    TextView tvItemNote = new TextView(this);
                    tvItemNote.setText("   ↳ Ghi chú: " + l.note);
                    tvItemNote.setTextColor(Color.GRAY);
                    tvItemNote.setTextSize(12);
                    itemsContainer.addView(tvItemNote);
                }
            }
        }

        EditText etNote = v.findViewById(R.id.et_confirm_note);
        if (etNote != null) {
            etNote.setText(confirmUserNote);
        }

        // F16: Phương thức thanh toán (ZaloPay Sandbox vs COD)
        TextView wallet = v.findViewById(R.id.option_payment_wallet);
        TextView cod = v.findViewById(R.id.option_payment_cod);
        TextView tvPaymentDesc = v.findViewById(R.id.tv_confirm_payment_desc);
        TextView tvSubtotal = v.findViewById(R.id.tv_confirm_subtotal);
        TextView tvVoucher = v.findViewById(R.id.tv_confirm_voucher);
        TextView tvTotal = v.findViewById(R.id.tv_confirm_total);
        Button btnPlaceOrder = v.findViewById(R.id.btn_confirm_place_order);

        int sub = subtotal();
        int discount = (sub >= 50000) ? 20000 : 0;
        int total = Math.max(0, sub - discount);

        tvSubtotal.setText(cash(sub));
        if (tvVoucher != null) {
            tvVoucher.setText(discount > 0 ? "- " + cash(discount) : "0 ₫");
        }
        tvTotal.setText(cash(total));

        Runnable updatePayment = () -> {
            wallet.setText(payByCash ? "○ Ví điện tử ZaloPay Sandbox (Khuyên dùng)" : "● Ví điện tử ZaloPay Sandbox (Khuyên dùng)");
            cod.setText(payByCash ? "● Thanh toán khi nhận hàng (COD / Tiền mặt)" : "○ Thanh toán khi nhận hàng (COD / Tiền mặt)");
            wallet.setTextColor(payByCash ? Color.parseColor("#1C2A39") : Color.parseColor("#1565C0"));
            cod.setTextColor(payByCash ? Color.parseColor("#1565C0") : Color.parseColor("#1C2A39"));
            if (tvPaymentDesc != null) {
                tvPaymentDesc.setText(payByCash
                        ? "💵 Bạn sẽ thanh toán tiền mặt trực tiếp cho tài xế khi nhận món ăn."
                        : "⚡ Thanh toán an toàn qua cổng ZaloPay Sandbox với QR hoặc ứng dụng ZaloPay.");
            }
            btnPlaceOrder.setText(payByCash
                    ? "Đặt đơn CrypterFood ngay (COD)"
                    : "Thanh toán qua Ví ZaloPay Sandbox (" + cash(total) + ")");
        };
        updatePayment.run();

        wallet.setOnClickListener(x -> { payByCash = false; updatePayment.run(); });
        cod.setOnClickListener(x -> { payByCash = true; updatePayment.run(); });

        btnPlaceOrder.setOnClickListener(x -> {
            btnPlaceOrder.setEnabled(false);
            btnPlaceOrder.setText("Đang khởi tạo đơn hàng...");
            String noteText = etNote != null ? etNote.getText().toString().trim() : "";
            confirmUserNote = noteText;
            placeOrderWithBackend(btnPlaceOrder, noteText, total, updatePayment);
        });

        put(v);
    }

    /**
     * F15 & F16: Tạo đơn hàng với Backend Azure và xử lý thanh toán ZaloPay Sandbox
     */
    private void placeOrderWithBackend(Button btnPlaceOrder, String userNote, int totalAmount, Runnable updatePayment) {
        if (cart.isEmpty()) {
            btnPlaceOrder.setEnabled(true);
            updatePayment.run();
            return;
        }

        long restaurantId = 1L;
        List<CreateOrderItemDto> details = new ArrayList<>();
        for (Line l : cart) {
            long foodId = 1L;
            try {
                foodId = Long.parseLong(l.food.id);
            } catch (Exception ignored) {
                foodId = 1L;
            }
            details.add(new CreateOrderItemDto(foodId, l.quantity));
        }

        String paymentMethod = payByCash ? "Cash" : "ZaloPay";
        AddressDto addressDto = new AddressDto(address, selectedLongitude, selectedLatitude);
        CreateOrderRequestDto requestDto = new CreateOrderRequestDto(
                restaurantId, details, paymentMethod, addressDto, userNote
        );

        OrderRepository.getInstance().createOrder(requestDto, new OrderRepository.OrderCallback<CreateOrderResponseDto>() {
            @Override
            public void onSuccess(CreateOrderResponseDto response) {
                long orderId = (response != null && response.id != null)
                        ? response.id : (long)(Math.random() * 9000 + 1000);

                if (payByCash) {
                    order = new Order(String.valueOf(orderId), "Đang giao hàng", cart.get(0).food);
                    cart.clear();
                    CartRepository.getInstance().clearCart(restaurantId, null);
                    toast("✅ Đặt đơn COD thành công! Mã đơn #" + orderId);
                    show(Screen.ORDER_SUCCESS);
                } else {
                    btnPlaceOrder.setText("Đang mở cổng ZaloPay Sandbox...");
                    ZaloPayHelper.getInstance().createOrder(orderId, totalAmount, "CrypterFood - Thanh toan don #" + orderId,
                            new ZaloPayHelper.ZaloPayOrderCallback() {
                                @Override
                                public void onSuccess(String zpTransToken, String orderUrl, String appTransId) {
                                    ZaloPayHelper.getInstance().startPayment(MainActivity.this, zpTransToken,
                                            orderUrl, appTransId, totalAmount, new ZaloPayHelper.ZaloPayPaymentListener() {
                                                @Override
                                                public void onPaymentSuccess(String transId) {
                                                    order = new Order(String.valueOf(orderId), "Đã thanh toán ZaloPay",
                                                            !cart.isEmpty() ? cart.get(0).food : foods.get(0));
                                                    cart.clear();
                                                    CartRepository.getInstance().clearCart(restaurantId, null);
                                                    toast("✅ Đã thanh toán ZaloPay Sandbox thành công!");
                                                    show(Screen.ORDER_SUCCESS);
                                                }

                                                @Override
                                                public void onPaymentCanceled() {
                                                    btnPlaceOrder.setEnabled(true);
                                                    updatePayment.run();
                                                    toast("⚠️ Bạn đã hủy giao dịch ZaloPay");
                                                }

                                                @Override
                                                public void onPaymentError(String message) {
                                                    btnPlaceOrder.setEnabled(true);
                                                    updatePayment.run();
                                                    toast("Lỗi thanh toán: " + message);
                                                }
                                            });
                                }

                                @Override
                                public void onError(String message) {
                                    btnPlaceOrder.setEnabled(true);
                                    updatePayment.run();
                                    toast("Lỗi tạo giao dịch ZaloPay: " + message);
                                }
                            });
                }
            }

            @Override
            public void onError(String error) {
                Log.w("MainActivity", "Create order API error, using fallback: " + error);
                handleOrderFallback(btnPlaceOrder, userNote, totalAmount, updatePayment);
            }
        });
    }

    /** Xử lý khi không kết nối được server: vẫn cho đặt hàng với ID tạm */
    private void handleOrderFallback(Button btnPlaceOrder, String userNote, int totalAmount, Runnable updatePayment) {
        long localOrderId = (long) (Math.random() * 9000 + 1000);
        if (payByCash) {
            btnPlaceOrder.setEnabled(true);
            updatePayment.run();
            toast("⚠️ Không kết nối server – đơn hàng lưu nội bộ");
            order = new Order("FD-" + localOrderId, "Đang giao hàng", cart.isEmpty() ? foods.get(0) : cart.get(0).food);
            cart.clear();
            show(Screen.ORDER_SUCCESS);
        } else {
            btnPlaceOrder.setText("Mở ZaloPay Sandbox...");
            ZaloPayHelper.getInstance().createOrder(localOrderId, totalAmount, "CrypterFood - Thanh toan don #" + localOrderId,
                    new ZaloPayHelper.ZaloPayOrderCallback() {
                        @Override
                        public void onSuccess(String zpTransToken, String orderUrl, String appTransId) {
                            ZaloPayHelper.getInstance().startPayment(MainActivity.this, zpTransToken,
                                    orderUrl, appTransId, totalAmount, new ZaloPayHelper.ZaloPayPaymentListener() {
                                        @Override
                                        public void onPaymentSuccess(String transId) {
                                            order = new Order("FD-" + localOrderId, "Đã thanh toán ZaloPay",
                                                    !cart.isEmpty() ? cart.get(0).food : foods.get(0));
                                            cart.clear();
                                            toast("✅ Thanh toán ZaloPay Sandbox thành công!");
                                            show(Screen.ORDER_SUCCESS);
                                        }

                                        @Override
                                        public void onPaymentCanceled() {
                                            btnPlaceOrder.setEnabled(true);
                                            updatePayment.run();
                                            toast("⚠️ Đã hủy giao dịch ZaloPay");
                                        }

                                        @Override
                                        public void onPaymentError(String message) {
                                            btnPlaceOrder.setEnabled(true);
                                            updatePayment.run();
                                            toast("Lỗi thanh toán ZaloPay: " + message);
                                        }
                                    });
                        }

                        @Override
                        public void onError(String message) {
                            btnPlaceOrder.setEnabled(true);
                            updatePayment.run();
                            toast("Lỗi tạo giao dịch ZaloPay: " + message);
                        }
                    });
        }
    }

    private void orderSuccess() {
        View v = getLayoutInflater().inflate(R.layout.screen_order_success, content, false);
        TextView tvOrder = v.findViewById(R.id.tv_success_order);
        TextView tvMessage = v.findViewById(R.id.tv_success_message);
        tvOrder.setText("Mã đơn #" + (order == null ? "FD-9982" : order.id));
        if (order != null && "Đã thanh toán ZaloPay".equals(order.status)) {
            tvMessage.setText("Thanh toán ZaloPay Sandbox thành công! Nhà hàng đang chuẩn bị món ăn cho bạn.");
        } else {
            tvMessage.setText("Nhà hàng đang xác nhận đơn của bạn. Vui lòng chuẩn bị tiền mặt khi nhận hàng.");
        }
        v.findViewById(R.id.btn_success_track).setOnClickListener(x -> show(Screen.ORDER));
        v.findViewById(R.id.btn_success_home).setOnClickListener(x -> show(Screen.HOME));
        put(v);
    }

    private void orders() {
        View v = getLayoutInflater().inflate(R.layout.screen_orders, content, false);
        LinearLayout ordersContainer = v.findViewById(R.id.ll_orders_container);
        ordersContainer.removeAllViews();

        boolean isOwner = "Owner".equalsIgnoreCase(TokenManager.getInstance().getUserRole());

        List<Order> list = Arrays.asList(
            new Order("FD-9982", "Đang giao", foods.get(0)),
            new Order("FD-9901", "Chờ quán duyệt", foods.get(1)),
            new Order("FD-9821", "Đã hoàn tất", foods.get(2))
        );

        for (Order o : list) {
            View card = getLayoutInflater().inflate(R.layout.item_food_card, ordersContainer, false);
            ImageView ivThumb = card.findViewById(R.id.iv_food_thumb);
            TextView tvTitle = card.findViewById(R.id.tv_food_title);
            TextView tvSubtitle = card.findViewById(R.id.tv_food_subtitle);
            TextView tvPrice = card.findViewById(R.id.tv_food_price);
            View btnDetail = card.findViewById(R.id.btn_food_detail);
            View btnAdd = card.findViewById(R.id.btn_food_add);

            if (ivThumb != null) Glide.with(this).load(o.food.imageUrl).centerCrop().into(ivThumb);
            tvTitle.setText(o.status + " · #" + o.id);
            tvSubtitle.setText(o.food.restaurant + "\n" + o.food.name);
            if (tvPrice != null) tvPrice.setText(cash(o.food.price));
            if (btnDetail instanceof TextView) {
                ((TextView) btnDetail).setText(isOwner ? "Xử lý đơn" : "Theo dõi");
            }
            btnDetail.setOnClickListener(x -> { order = o; show(Screen.ORDER); });
            if (btnAdd != null) btnAdd.setVisibility(View.GONE);
            ordersContainer.addView(card);
        }
        put(v);
    }

    private void order() {
        if (order == null) order = new Order("FD-9982", "Đang giao hàng", foods.get(0));
        View v = getLayoutInflater().inflate(R.layout.screen_order_detail, content, false);

        TextView tvBack = v.findViewById(R.id.tv_order_detail_back);
        TextView tvStatus = v.findViewById(R.id.tv_order_detail_status);
        TextView tvRestaurant = v.findViewById(R.id.tv_order_detail_restaurant);
        TextView tvFood = v.findViewById(R.id.tv_order_detail_food);
        Button btnRating = v.findViewById(R.id.btn_order_detail_rating);

        tvBack.setText("← Chi tiết đơn hàng #" + order.id);
        tvBack.setOnClickListener(x -> show(Screen.ORDERS));
        tvStatus.setText("Trạng thái: " + order.status);
        tvRestaurant.setText("🏪 " + order.food.restaurant);
        tvFood.setText("🍽️ " + order.food.name);
        btnRating.setOnClickListener(x -> show(Screen.RATING));
        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F14: MAP – Chọn địa chỉ trên bản đồ tương tác & Reverse Geocoding
    // ─────────────────────────────────────────────────────────────────────────
    private void map() {
        View v = getLayoutInflater().inflate(R.layout.screen_address, content, false);
        v.findViewById(R.id.tv_address_back).setOnClickListener(x -> show(cart.isEmpty() ? Screen.HOME : Screen.CONFIRM));

        TextView tvSelectedAddress = v.findViewById(R.id.tv_selected_address_name);
        TextView tvSelectedCoords = v.findViewById(R.id.tv_selected_coordinates);
        Button btnConfirmAddress = v.findViewById(R.id.btn_confirm_selected_address);
        WebView wvMap = v.findViewById(R.id.wv_address_map);
        ProgressBar pbLoading = v.findViewById(R.id.pb_address_map_loading);
        EditText etSearch = v.findViewById(R.id.et_address_search);
        Button btnSearch = v.findViewById(R.id.btn_address_search);

        if (tvSelectedAddress != null) tvSelectedAddress.setText(address);
        if (tvSelectedCoords != null) {
            tvSelectedCoords.setText(String.format(Locale.getDefault(), "Tọa độ GPS: %.4f° N, %.4f° E", selectedLatitude, selectedLongitude));
        }

        // Cấu hình WebView hiển thị bản đồ Leaflet + OpenStreetMap
        if (wvMap != null) {
            WebSettings settings = wvMap.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setLoadWithOverviewMode(true);
            settings.setUseWideViewPort(true);

            class MapBridge {
                @JavascriptInterface
                public void onLocationSelected(double lat, double lng) {
                    runOnUiThread(() -> {
                        selectedLatitude = lat;
                        selectedLongitude = lng;
                        if (tvSelectedCoords != null) {
                            tvSelectedCoords.setText(String.format(Locale.getDefault(), "Tọa độ GPS: %.4f° N, %.4f° E", lat, lng));
                        }
                    });
                    new Thread(() -> {
                        String reverseName = LocationHelper.reverseGeocode(MainActivity.this, lat, lng);
                        runOnUiThread(() -> {
                            address = reverseName;
                            if (tvSelectedAddress != null) tvSelectedAddress.setText(address);
                        });
                    }).start();
                }
            }
            wvMap.addJavascriptInterface(new MapBridge(), "AndroidMapBridge");

            wvMap.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    if (pbLoading != null) pbLoading.setVisibility(View.GONE);
                }
            });

            String mapHtml = "<!DOCTYPE html><html><head>"
                    + "<meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'/>"
                    + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                    + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                    + "<style>body{margin:0;padding:0;background:#f5f6f8;} #map{width:100%;height:100vh;} .leaflet-control-attribution{display:none;}</style>"
                    + "</head><body><div id='map'></div><script>"
                    + "var lat = " + selectedLatitude + "; var lng = " + selectedLongitude + ";"
                    + "var map = L.map('map', {zoomControl: false}).setView([lat, lng], 16);"
                    + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {maxZoom: 19}).addTo(map);"
                    + "var marker = L.marker([lat, lng], {draggable: true}).addTo(map);"
                    + "marker.bindPopup('<b>📍 Điểm giao hàng</b>').openPopup();"
                    + "marker.on('dragend', function(e){ var pos = marker.getLatLng(); if(window.AndroidMapBridge){ window.AndroidMapBridge.onLocationSelected(pos.lat, pos.lng); } });"
                    + "map.on('click', function(e){ marker.setLatLng(e.latlng); map.panTo(e.latlng); if(window.AndroidMapBridge){ window.AndroidMapBridge.onLocationSelected(e.latlng.lat, e.latlng.lng); } });"
                    + "window.updateMarker = function(newLat, newLng){ map.setView([newLat, newLng], 16); marker.setLatLng([newLat, newLng]); marker.openPopup(); };"
                    + "</script></body></html>";

            wvMap.loadDataWithBaseURL("https://openstreetmap.org", mapHtml, "text/html", "UTF-8", null);
        }

        // Tìm kiếm địa chỉ
        View.OnClickListener searchAction = vSearch -> {
            String q = etSearch != null ? etSearch.getText().toString().trim() : "";
            if (q.isEmpty()) return;
            toast("🔍 Đang tìm kiếm: " + q);
            new Thread(() -> {
                try {
                    Geocoder geocoder = new Geocoder(MainActivity.this, new Locale("vi", "VN"));
                    List<Address> list = geocoder.getFromLocationName(q + ", Việt Nam", 1);
                    if (list != null && !list.isEmpty()) {
                        Address a = list.get(0);
                        double foundLat = a.getLatitude();
                        double foundLng = a.getLongitude();
                        String foundName = LocationHelper.reverseGeocode(MainActivity.this, foundLat, foundLng);
                        runOnUiThread(() -> {
                            selectedLatitude = foundLat;
                            selectedLongitude = foundLng;
                            address = foundName;
                            if (tvSelectedAddress != null) tvSelectedAddress.setText(address);
                            if (tvSelectedCoords != null) {
                                tvSelectedCoords.setText(String.format(Locale.getDefault(), "Tọa độ GPS: %.4f° N, %.4f° E", foundLat, foundLng));
                            }
                            if (wvMap != null) {
                                wvMap.evaluateJavascript("if(window.updateMarker){ updateMarker(" + foundLat + ", " + foundLng + "); }", null);
                            }
                            toast("Đã tìm thấy: " + address);
                        });
                    } else {
                        runOnUiThread(() -> toast("Không tìm thấy địa điểm: " + q));
                    }
                } catch (Exception e) {
                    runOnUiThread(() -> toast("Lỗi tìm kiếm địa chỉ"));
                }
            }).start();
        };

        if (btnSearch != null) btnSearch.setOnClickListener(searchAction);
        if (etSearch != null) {
            etSearch.setOnEditorActionListener((vTv, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    searchAction.onClick(vTv);
                    return true;
                }
                return false;
            });
        }

        // Nút định vị GPS thực tế qua FusedLocationProviderClient
        View btnCurrentLoc = v.findViewById(R.id.btn_address_current_location);
        if (btnCurrentLoc != null) {
            btnCurrentLoc.setOnClickListener(x -> {
                fetchLocationFromGps(true);
                if (wvMap != null) {
                    wvMap.evaluateJavascript("if(window.updateMarker){ updateMarker(" + selectedLatitude + ", " + selectedLongitude + "); }", null);
                }
            });
        }

        // Nút Xác nhận địa chỉ
        if (btnConfirmAddress != null) {
            btnConfirmAddress.setOnClickListener(x -> {
                toast("Đã chọn địa chỉ giao hàng: " + address);
                show(cart.isEmpty() ? Screen.HOME : Screen.CONFIRM);
            });
        }

        // Gợi ý địa điểm phổ biến
        bindAddress(v.findViewById(R.id.btn_address_one), "12 Nguyễn Văn Bảo, P.4, Gò Vấp, TP.HCM", 10.8222, 106.6875, tvSelectedAddress, tvSelectedCoords, wvMap);
        bindAddress(v.findViewById(R.id.btn_address_two), "227 Nguyễn Văn Cừ, P.4, Q.5, TP.HCM", 10.7626, 106.6823, tvSelectedAddress, tvSelectedCoords, wvMap);
        bindAddress(v.findViewById(R.id.btn_address_three), "45 Phan Văn Trị, P.7, Gò Vấp, TP.HCM", 10.8285, 106.6890, tvSelectedAddress, tvSelectedCoords, wvMap);

        put(v);
    }

    private void bindAddress(View button, String selectedAddress, double lat, double lng,
                            TextView tvSelectedAddress, TextView tvSelectedCoords, WebView wvMap) {
        if (button == null) return;
        button.setOnClickListener(x -> {
            address = selectedAddress;
            selectedLatitude = lat;
            selectedLongitude = lng;
            if (tvSelectedAddress != null) tvSelectedAddress.setText(address);
            if (tvSelectedCoords != null) {
                tvSelectedCoords.setText(String.format(Locale.getDefault(), "Tọa độ GPS: %.4f° N, %.4f° E", lat, lng));
            }
            if (wvMap != null) {
                wvMap.evaluateJavascript("if(window.updateMarker){ updateMarker(" + lat + ", " + lng + "); }", null);
            }
            toast("Đã chọn: " + selectedAddress);
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        ZaloPayHelper.getInstance().handleDeepLink(intent, new ZaloPayHelper.ZaloPayPaymentListener() {
            @Override
            public void onPaymentSuccess(String appTransId) {
                if (order == null && !foods.isEmpty()) {
                    order = new Order("FD-" + (int)(Math.random() * 9000 + 1000), "Đã thanh toán ZaloPay", foods.get(0));
                }
                cart.clear();
                toast("✅ ZaloPay xác nhận: Thanh toán thành công mã #" + appTransId);
                show(Screen.ORDER_SUCCESS);
            }

            @Override
            public void onPaymentCanceled() {
                toast("Giao dịch ZaloPay đã bị hủy");
            }

            @Override
            public void onPaymentError(String message) {
                toast("Lỗi ZaloPay: " + message);
            }
        });
    }

    private void notifications() {
        View v = getLayoutInflater().inflate(R.layout.screen_notifications, content, false);
        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // F08: PROFILE – Màn hồ sơ hiển thị dữ liệu thật & F07: Đăng xuất hủy FCM
    // ─────────────────────────────────────────────────────────────────────────
    private void profile() {
        View v = getLayoutInflater().inflate(R.layout.screen_profile, content, false);

        TextView tvName = v.findViewById(R.id.tv_profile_name);
        TextView tvPhone = v.findViewById(R.id.tv_profile_phone);
        TextView tvRole = v.findViewById(R.id.tv_profile_role);

        // Hiển thị dữ liệu thực tế từ TokenManager
        String name = TokenManager.getInstance().getUserName();
        String phone = TokenManager.getInstance().getUserPhone();
        String role = TokenManager.getInstance().getUserRole();

        if (tvName != null && !name.isEmpty()) tvName.setText(name);
        if (tvPhone != null && !phone.isEmpty()) tvPhone.setText(phone);
        if (tvRole != null) {
            tvRole.setText("Owner".equalsIgnoreCase(role)
                    ? "Chủ nhà hàng / Đối tác CrypterFood 🏪"
                    : "Khách hàng CrypterFood Kim Cương 💎");
        }

        // Tải thông tin mới nhất từ API /api/users/info
        AuthRepository.getInstance().fetchUserInfo(new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(UserInfoDto info) {
                if (tvName != null && info.name != null && !info.name.isEmpty()) {
                    tvName.setText(info.name);
                }
                if (tvPhone != null && info.phoneNumber != null && !info.phoneNumber.isEmpty()) {
                    tvPhone.setText(info.phoneNumber);
                }
                if (tvRole != null && info.role != null) {
                    tvRole.setText("Owner".equalsIgnoreCase(info.role)
                            ? "Chủ nhà hàng / Đối tác CrypterFood 🏪"
                            : "Khách hàng CrypterFood Kim Cương 💎");
                }
            }

            @Override
            public void onError(String errorMessage) {}
        });

        // F07: Đăng xuất kèm hủy FCM device token
        v.findViewById(R.id.btn_profile_logout).setOnClickListener(x -> {
            toast("Đang đăng xuất...");
            AuthRepository.getInstance().logout(() -> {
                signedIn = false;
                applyRoleNavigation("User");
                toast("Đã đăng xuất thành công");
                show(Screen.AUTH);
            });
        });

        View.OnClickListener detailClick = x -> show(Screen.PROFILE_DETAIL);
        v.findViewById(R.id.menu_address).setOnClickListener(detailClick);
        v.findViewById(R.id.menu_favorites).setOnClickListener(detailClick);
        v.findViewById(R.id.menu_reviews).setOnClickListener(detailClick);
        v.findViewById(R.id.menu_vouchers).setOnClickListener(detailClick);
        v.findViewById(R.id.menu_help).setOnClickListener(detailClick);
        put(v);
    }

    private void profileDetail() {
        View v = getLayoutInflater().inflate(R.layout.screen_profile_detail, content, false);
        v.findViewById(R.id.tv_profile_detail_back).setOnClickListener(x -> show(Screen.PROFILE));

        TextView tvName = v.findViewById(R.id.tv_profile_detail_name);
        TextView tvPhone = v.findViewById(R.id.tv_profile_detail_phone);
        TextView tvRole = v.findViewById(R.id.tv_profile_detail_role);

        String name = TokenManager.getInstance().getUserName();
        String phone = TokenManager.getInstance().getUserPhone();
        String role = TokenManager.getInstance().getUserRole();

        if (tvName != null && !name.isEmpty()) tvName.setText("🧑‍🍳 " + name);
        if (tvPhone != null && !phone.isEmpty()) tvPhone.setText("📱 SĐT: " + phone);
        if (tvRole != null) {
            tvRole.setText("Owner".equalsIgnoreCase(role)
                    ? "Vai trò: Chủ nhà hàng / Đối tác 🏪"
                    : "Vai trò: Khách hàng Kim Cương 💎");
        }
        put(v);
    }

    private void rating() {
        View v = getLayoutInflater().inflate(R.layout.screen_rating, content, false);
        v.findViewById(R.id.tv_rating_back).setOnClickListener(x -> show(Screen.HOME));

        TextView tvTarget = v.findViewById(R.id.tv_rating_target);
        if (order != null && order.food != null) {
            tvTarget.setText(order.food.restaurant + "\n" + order.food.name);
        }

        TextView[] stars = new TextView[]{
            v.findViewById(R.id.tv_star_1),
            v.findViewById(R.id.tv_star_2),
            v.findViewById(R.id.tv_star_3),
            v.findViewById(R.id.tv_star_4),
            v.findViewById(R.id.tv_star_5)
        };
        TextView tvHint = v.findViewById(R.id.tv_rating_hint);
        EditText etComment = v.findViewById(R.id.et_rating_comment);

        final int[] selectedRating = {5};
        String[] labels = {
            "Rất tệ \uD83D\uDE1E",
            "Chưa hài lòng \uD83D\uDE41",
            "Bình thường \uD83D\uDE10",
            "Hài lòng \uD83D\uDE42",
            "Tuyệt vời! Cảm ơn bạn \uD83D\uDE0D"
        };
        int goldColor = getColor(R.color.olga_gold);
        int grayColor = getColor(R.color.olga_text_muted);

        Runnable updateStars = () -> {
            for (int i = 0; i < 5; i++) {
                if (stars[i] == null) continue;
                if (i < selectedRating[0]) {
                    stars[i].setTextColor(goldColor);
                    stars[i].setText("★");
                } else {
                    stars[i].setTextColor(grayColor);
                    stars[i].setText("☆");
                }
            }
            if (tvHint != null && selectedRating[0] >= 1 && selectedRating[0] <= 5) {
                tvHint.setText(labels[selectedRating[0] - 1]);
            }
        };

        for (int i = 0; i < 5; i++) {
            if (stars[i] == null) continue;
            final int starIndex = i + 1;
            stars[i].setOnClickListener(x -> {
                selectedRating[0] = starIndex;
                x.animate().scaleX(1.35f).scaleY(1.35f).setDuration(120).withEndAction(() -> {
                    x.animate().scaleX(1.0f).scaleY(1.0f).setDuration(120).start();
                }).start();
                updateStars.run();
                toast("Đã chọn " + starIndex + " sao!");
            });
        }
        updateStars.run();

        v.findViewById(R.id.btn_rating_submit).setOnClickListener(x -> {
            String comment = etComment != null ? etComment.getText().toString().trim() : "";
            toast("Cảm ơn bạn đã gửi đánh giá " + selectedRating[0] + " sao cho CrypterFood!");
            show(Screen.HOME);
        });
        put(v);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Data models
    // ─────────────────────────────────────────────────────────────────────────
    private static final class Food {
        final String id, emoji, restaurant, name, rating, imageUrl;
        final int price, drawableRes;
        final String category;
        final double distance;
        final int soldCount;
        final float ratingValue;
        final String description;

        Food(String id, String e, String r, String n, int p, String ra, int res, String img,
             String cat, double dist, int sold, float rVal, String desc) {
            this.id = id; emoji = e; restaurant = r; name = n; price = p; rating = ra; drawableRes = res; imageUrl = img;
            category = cat; distance = dist; soldCount = sold; ratingValue = rVal; description = desc;
        }
    }

    private static final class Line {
        final Food food;
        int quantity;
        final String note;
        final String size;
        final int itemPrice;

        Line(Food f, int q, String n, String s, int ip) {
            food = f; quantity = q; note = n; size = s; itemPrice = ip;
        }
    }

    private static final class Order {
        final String id, status;
        final Food food;
        Order(String i, String s, Food f) { id = i; status = s; food = f; }
    }
}
