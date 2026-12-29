# RoomCy – Ứng dụng tìm phòng trọ và đặt lịch xem phòng

Đồ án SE114 – Nhập môn ứng dụng di động, nhóm Crypter.

- **app/**: ứng dụng Android (Kotlin, Jetpack Compose), gọi REST API qua Retrofit.
- **backend/**: REST API NestJS + Prisma, triển khai trên Railway, dùng Supabase (PostgreSQL, Auth, Storage).

## Biểu đồ thư mục

```
SE114_Nhap_mon_ung_dung_di_dong/
├── app/                                  Ứng dụng Android
│   ├── build.gradle.kts                  Cấu hình module, API_BASE_URL của từng bản build
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       Quyền mạng, vị trí, thông báo
│       │   ├── java/com/example/ophelia_phamrsolone/
│       │   │   ├── MainActivity.kt       Điều hướng giữa các màn hình, thanh điều hướng dưới
│       │   │   ├── api/                  Kết nối backend
│       │   │   │   ├── ApiClient.java        Tạo Retrofit, gắn interceptor
│       │   │   │   ├── RoomCyApi.kt          Toàn bộ API của RoomCy (phòng, lịch hẹn, khung giờ...)
│       │   │   │   ├── AuthApiService.java   Đăng ký, đăng nhập, làm mới token
│       │   │   │   ├── UserApiService.java   Hồ sơ người dùng, thông báo
│       │   │   │   ├── AuthInterceptor.java  Gắn access token, tự làm mới khi hết hạn
│       │   │   │   ├── ErrorInterceptor.java Xử lý 401/403/5xx
│       │   │   │   ├── TokenManager.java     Lưu phiên đăng nhập
│       │   │   │   ├── ApiErrors.java        Đổi lỗi HTTP thành câu báo dễ hiểu
│       │   │   │   └── dto/                  Dữ liệu đăng nhập, người dùng, thông báo
│       │   │   ├── repository/           Đăng nhập, tải thông báo
│       │   │   ├── service/              OrderNotifier: kiểm tra thông báo mới, hiện thông báo hệ thống
│       │   │   ├── ui/                   Giao diện Compose
│       │   │   │   ├── TenantScreens.kt      Người thuê: tìm phòng, chi tiết, lịch hẹn, đã lưu
│       │   │   │   ├── LandlordScreens.kt    Chủ trọ: tổng quan, nhà trọ, phòng, khung giờ
│       │   │   │   ├── AuthScreen.kt         Đăng nhập
│       │   │   │   ├── RegisterScreen.kt     Đăng ký
│       │   │   │   ├── AddressScreen.kt      Chọn điểm trên bản đồ
│       │   │   │   ├── RoomCyCommon.kt       Thẻ phòng, bản đồ ghim, trạng thái lịch hẹn
│       │   │   │   ├── RoomCyUi.kt           Thành phần chung: trạng thái trống, lỗi, khung chờ
│       │   │   │   ├── ScreenColumn.kt       Khung trang có tiêu đề
│       │   │   │   ├── CrypterTheme.kt       Màu, chữ, khoảng cách của RoomCy
│       │   │   │   └── FoodPhoto.kt          Tải và hiện ảnh từ URL
│       │   │   └── util/                 Định dạng tiền, lấy vị trí GPS
│       │   └── res/                      Icon vector, logo, launcher icon, theme
│       ├── debug/                        Cấu hình mạng riêng cho bản debug
│       └── test/                         Unit test (JUnit)
│
├── backend/                              REST API
│   ├── src/
│   │   ├── main.ts                       Khởi động, tiền tố /api, Swagger, CORS
│   │   ├── app.module.ts                 Gộp module, guard xác thực và phân quyền toàn cục
│   │   ├── roomcy/                       Nghiệp vụ chính của RoomCy
│   │   │   ├── rooms.controller.ts           Phòng, nhà trọ, tìm kiếm, đã lưu, uy tín chủ trọ
│   │   │   ├── rooms.service.ts
│   │   │   ├── appointments.controller.ts    Khung giờ, đặt lịch, xác nhận, mã gặp mặt, đánh giá
│   │   │   ├── appointments.service.ts
│   │   │   ├── appointment-jobs.ts           Việc định kỳ: hết hạn lịch, nhắc lịch (5 phút/lần)
│   │   │   ├── roomcy.dto.ts                 Kiểm tra dữ liệu gửi lên (Zod)
│   │   │   └── roomcy.util.ts                Giờ Việt Nam, tính khoảng cách
│   │   ├── auth/                         Đăng ký/đăng nhập qua Supabase Auth, guard JWT, phân quyền
│   │   ├── users/                        Tạo hồ sơ, lấy thông tin người dùng
│   │   ├── notifications/                Thông báo trong ứng dụng
│   │   ├── images/  storage/             Upload ảnh phòng lên Supabase Storage
│   │   ├── prisma/                       Kết nối cơ sở dữ liệu
│   │   ├── common/                       Kiểm tra body, chuẩn hóa lỗi, chuyển đổi dữ liệu, Swagger
│   │   ├── config/                       Kiểm tra biến môi trường khi khởi động
│   │   └── health/                       GET /health
│   ├── prisma/
│   │   ├── schema.prisma                 Định nghĩa bảng
│   │   └── migrations/                   Lịch sử thay đổi cơ sở dữ liệu
│   ├── test/                             Unit test (Jest)
│   ├── seed_roomcy.sql                   Dữ liệu mẫu: 10 phòng ảnh thật, lịch hẹn, đánh giá
│   ├── seed-auth.mjs                     Tạo tài khoản đăng nhập cho người dùng mẫu
│   └── Dockerfile                        Build để chạy trên Railway
│
├── docs/                                 Tài liệu kiểm thử, review, bảo mật
└── gradle/, build.gradle.kts, settings.gradle.kts   Cấu hình Gradle cho cả dự án
```

## Chạy thử

- Backend: xem [backend/README.md](backend/README.md).
- App: mở thư mục gốc bằng Android Studio, chạy module `app`. Mặc định app gọi server Railway, đổi bằng `API_BASE_URL_DEBUG` trong `local.properties` (mẫu ở `local.properties.example`).
