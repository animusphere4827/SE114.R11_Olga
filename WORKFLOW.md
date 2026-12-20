# Kryptchi – Workflow hệ thống (Android + Backend)

> Cập nhật 09/11/2026 (R23) theo code thật trên `main`. Bản cũ của file này mô tả app Kotlin/Compose "WhatTheFood" (repo khác) nên đã được thay thế.

## 1. Tổng quan

App đặt đồ ăn có **2 vai trò**:

| Vai trò | `role` trong DB | Sau khi đăng nhập |
|---|---|---|
| Khách hàng | `User` | Home (gợi ý, tìm kiếm), Giỏ hàng, Đơn hàng, Thông báo, Hồ sơ |
| Chủ quán | `Owner` (và `Admin`) | Sản phẩm, Quản lý đơn, Đánh giá, Thông báo, Tài khoản (F21–F24) |

| Thành phần | Công nghệ | Chạy ở đâu |
|---|---|---|
| App Android | Java, XML layout + Material, Retrofit/OkHttp/Gson, Glide, Play Services Location | `app/` |
| Backend REST | Node 22, NestJS 11, Prisma 7, zod | `backend/`, chạy trên Azure App Service |
| Database | PostgreSQL | Supabase |
| Ảnh | Supabase Storage (bucket `food-images`, `avatars`) | Backend upload bằng service role key |
| Đăng nhập | Supabase Auth (Phone OTP) | App gọi `auth/*` của backend, backend gọi Supabase; APK không chứa key Supabase |
| Thông báo | Bảng `notifications` | App đang mở tự tải mỗi 15 giây (`service/OrderNotifier`), không có push khi app đã đóng |
| Thanh toán | ZaloPay sandbox v2 | Backend ký MAC + nhận callback |

## 2. Kiến trúc

```
┌──────────────── Android (app/) ────────────────┐        ┌──────────── Backend (backend/) ────────────┐
│ MainActivity (mọi màn hình, enum Screen)        │        │ main.ts: prefix /api, Swagger /docs        │
│   └─ repository/*Repository  (callback)         │ HTTPS  │ SupabaseAuthGuard (toàn cục) → RolesGuard  │
│        └─ api/ApiClient (Retrofit)              │ ─────► │ AllExceptionsFilter (lỗi thống nhất)       │
│             ├─ AuthInterceptor: Bearer token    │        │ Controller → Service → PrismaService       │
│             └─ ErrorInterceptor: 401 → đăng xuất│        │   ├─ SupabaseAuthService → Supabase Auth   │
│ service/OrderNotifier (tải thông báo mỗi 15s)   │ ─────► │   ├─ StorageService → Supabase Storage     │
│ zalopay/ZaloPayHelper (mở cổng thanh toán)      │        │   └─ ZaloPayService → sb-openapi.zalopay.vn│
│ ui/StateView + UiState, util/Money (R11)        │        └──────────────┬─────────────────────────────┘
└─────────────────────────────────────────────────┘                       │ Prisma (DATABASE_URL)
                                                               ┌──────────▼──────────┐
                                                               │ Supabase PostgreSQL │
                                                               └─────────────────────┘
```

Kế hoạch refactor (R01/R27, làm sau khi TV2 xong F21–F24): tách mỗi `Screen` thành Fragment + ViewModel/LiveData cho Home, Giỏ, Đơn hàng.

## 3. Các luồng chính

### 3.1. Đăng ký / đăng nhập (UC01–02)

1. App gửi OTP: `POST auth/otp {phone: "+84…"}` (`AuthRepository.sendVerificationCode`), người dùng nhập mã.
2. `POST auth/verify {phone, otp}` → `{accessToken, refreshToken, expiresAt}` → lưu máy, gắn `Authorization: Bearer …` vào mọi request.
3. Đăng ký: `POST users/register {name, role}`. SĐT lấy từ token (chuẩn hoá `84…` → `0…`). Owner được tạo sẵn 1 quán.
4. Đăng nhập: `GET users/info` → `role` quyết định giao diện; 403 nghĩa là SĐT chưa đăng ký.
5. Token sắp hết hạn: `AuthInterceptor` gọi `POST auth/refresh {refreshToken}`. Refresh token chỉ dùng được một lần, app lưu cặp mới.
6. Đăng xuất: `POST auth/logout` → xoá phiên trên máy.

Guard backend: thiếu/sai token → 401; Supabase không truy cập được → 503 (app không đăng xuất). Lần đầu đăng nhập bằng uid mới, guard tự liên kết với tài khoản cũ có cùng SĐT (cột `users.supabase_uid`).

### 3.2. Khám phá & giỏ hàng (UC03–04)

- Home: `fooditems/recommended/bylocation?latitude&longitude` (cần quyền vị trí), `bysoldamount`, `byrating`; phân trang `pageNumber` (từ 0) + `pageSize`.
- Tìm kiếm: `GET fooditems?nameContains=…&isAvailableOnly=true`.
- Chi tiết: `fooditems/{id}`, `fooditems/{id}/ratings`, `…/ratings/summary`.
- Giỏ tách theo nhà hàng: `POST cart?foodItemId&amount` (`amount=0` = cộng 1, `>0` = đặt số lượng), `GET cart`, `DELETE cart/item?foodItemId`, `DELETE cart/ordered?restaurantId`.

### 3.3. Đặt đơn & thanh toán (UC05–06)

```
Khách                         Backend                                 ZaloPay
  │ POST shippinginfo/order ─►│ giá lấy từ DB, tạo đơn Pending          │
  │   {restaurantId, address, │ + payments(Pending) + history           │
  │    paymentMethod, items}  │ báo "Đơn hàng mới" cho chủ quán          │
  │◄──────────── {id} ────────│                                          │
  │ (Cash: xong, xoá giỏ quán)│                                          │
  │ (ZaloPay:)                │                                          │
  │ POST payments/zalopay/create {shippingInfoId}                        │
  │                           │── POST /v2/create (MAC key1) ──────────►│
  │◄── zpTransToken, orderUrl─│◄─────────────────────────────────────────│
  │ mở app ZaloPay / orderUrl ───────────────────────────────────────────►│
  │                           │◄── POST payments/zalopay/callback ───────│ (MAC key2)
  │                           │ payments = Succeeded, báo "Đã thanh toán" │
  │ GET shippinginfo/detail/{id} → paymentStatus = Succeeded             │
```

- Chủ quán **không duyệt được** đơn ZaloPay khi `paymentStatus != Succeeded` (409).
- Callback idempotent: gọi lại nhiều lần chỉ ghi nhận 1 lần; số tiền phải khớp DB.

> ⚠️ Lỗi đang mở: BUG-03 (restaurantId gán cứng), BUG-04 (app tự xác nhận thanh toán, key ZaloPay trong APK).

### 3.4. Vòng đời đơn (UC07–09)

```
Pending ──approve (Owner)──► Approved ──deliver (Owner)──► Delivering ──setdelivered (Owner)──► Delivered ──setcompleted (Khách)──► Completed
```

- Sai bước → 409; không phải chủ quán của đơn / không phải người mua → 403. Mỗi bước ghi `order_status_history` (`GET shippinginfo/history/{id}`) và tạo thông báo cho phía còn lại.
- `Completed`: cộng `sold_amount` cho món, đơn tiền mặt chuyển `payments` sang `Succeeded`.
- Đánh giá (UC08): `POST shippinginfo/{id}/rating {star 1–5, comment}` chỉ khi `Completed`, mỗi đơn 1 lần.
- Danh sách: khách `GET shippinginfo` (lịch sử), `shippinginfo/{pending|approved|delivering|delivered|completed}`; chủ quán `shippinginfo/owner/{status}`.
- Hủy/từ chối (UC14, B24/F29): **chưa có trên `main`**.

### 3.5. Chủ quán (UC10–11)

- `GET users/ownedrestaurant` → `restaurantId` (không gán cứng).
- Món: `POST fooditems`, `PUT fooditems/{id}` (gồm `available` để bật/tắt còn hàng). Ảnh: `POST images/custom/food` (multipart `file`, ≤ 5 MB, JPEG/PNG/WEBP) → URL đưa vào `cldnrUrl`.
- Đánh giá của quán: `GET restaurants/{id}/ratings`.

### 3.6. Thông báo (UC09)

`GET users/notifications`, `GET users/notifications/{id}` (đánh dấu đã đọc). App đang mở tải danh sách mỗi 15 giây và hiện thông báo trên máy cho mục mới (kênh `crypter_food_orders`). Mã đơn lấy từ nội dung (`Đơn #7 …`); bấm thông báo mở `ORDER_DETAIL` hoặc `NOTIFICATIONS`. App đã đóng không nhận được thông báo, các mục bị lỡ hiện ở lần mở sau.

## 4. Định dạng lỗi API (R07)

Mọi lỗi trả cùng dạng:

```json
{ "statusCode": 409, "error": "Conflict", "message": "Đơn đang ở trạng thái Pending, không chuyển sang Delivering được",
  "path": "/api/shippinginfo/3/deliver", "timestamp": "2026-11-09T03:00:00.000Z" }
```

Lỗi validate nhiều trường có thêm `details: string[]`. App chỉ cần đọc `message` để hiện cho người dùng.

## 5. Chạy dự án

**Backend** (chi tiết ở `backend/README.md`):
```bash
cd backend
cp .env.example .env      # điền DATABASE_URL (Supabase), SUPABASE_*, ZALOPAY_*
npm install
npm run start:dev         # http://localhost:3000/health, Swagger http://localhost:3000/docs
npm test                  # unit test
```

**Android**: copy `local.properties.example` → `local.properties` (SDK + `API_BASE_URL_DEBUG`), mở bằng Android Studio và chạy cấu hình `app`. Emulator gọi backend local qua `http://10.0.2.2:3000/api/`.

**Kiểm thử**: xem `docs/TEST_PLAN.md` (unit test, Postman collection `docs/postman/`, test thủ công).

## 6. Quy trình làm việc nhóm

Nhánh `feature/<task>`, PR theo `.github/pull_request_template.md`, TV3 review rồi merge – xem `docs/REVIEW_PROCESS.md`. Lỗi theo dõi ở `docs/BUGS.md`.
