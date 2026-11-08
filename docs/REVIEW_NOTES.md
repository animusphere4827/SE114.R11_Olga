# Ghi chú review (R04, R08, R12, R16, R20)

Review gộp lúc 09/11/2026 vì 33 commit ngày 1–5 được push thẳng lên `main`, chưa qua PR.
Từ ngày 6 áp dụng quy trình trong [REVIEW_PROCESS.md](REVIEW_PROCESS.md). Lỗi chi tiết ở [BUGS.md](BUGS.md).

Nhãn: **Chặn** (phải sửa) · **Nên sửa** · **Gợi ý**.

## R04 – Ngày 1 (B01–B03, F01–F04)

| Task | Kết luận | Nhận xét |
|---|---|---|
| B01 Supabase + seed | ✅ | Migration + `seed_extra.sql` không chứa dữ liệu thật |
| B02 Deploy staging | ✅ | Có URL Azure trong `app/build.gradle.kts` |
| B03 Sửa guard | ✅ | 401/503 phân biệt đúng; đã có unit test (R05) |
| B29 Bucket Storage | ⏳ | Chưa xác nhận policy bucket (xem SECURITY_REVIEW) |
| F01 Lớp API | ✅ | Endpoint khớp sheet API. **Gợi ý:** xoá `AuthRequest/AuthResponse/OrderResponse` và `getService().login` cũ (endpoint `auth/login` không tồn tại) |
| F02 Firebase SDK | ✅ | |
| F03 Interceptor | **Chặn** | Token không được làm mới → BUG-02 |
| F04 Repository | **Nên sửa** | Repository nuốt lỗi và trả dữ liệu giả (BUG-08). Repository nên trả lỗi thật để màn hình hiện `UiState.error` |
| Chung | **Nên sửa** | Secret: không có trong Git ✅. Thiếu `.gitattributes`/PR template → đã thêm (R02) |

## R08 – Ngày 2 (B04–B07, F05–F08)

| Task | Kết luận | Nhận xét |
|---|---|---|
| B05 categories | ✅ | Public, đơn giản |
| B06 POST/PUT fooditems | ✅ | Validate zod, kiểm tra đúng quán → có test (R10) |
| B07 Index gợi ý | ✅ | Migration `add_recommend_indexes` |
| F05 Đăng ký OTP | **Nên sửa** | Có nhánh `mock_verification_id_*` và `registerWithBackendDirectly` tạo token giả khi backend lỗi → nên báo lỗi thay vì vào app |
| F06 Đăng nhập | **Chặn** | OTP cứng `"123456"`, fallback luôn đăng nhập thành công → BUG-01 |
| F07 FCM token | ✅ | Đăng ký sau login, huỷ khi logout. **Gợi ý:** BUG-15 |
| F08 Hồ sơ | ✅ | |

## R12 – Ngày 3 (B08–B10, F09–F13)

| Task | Kết luận | Nhận xét |
|---|---|---|
| B08 Upload ảnh | ✅ | 5 MB, whitelist MIME. **Gợi ý:** BUG-12 |
| B09 ZaloPay create | ✅ (đã vá) | Ký MAC đúng thứ tự, tiền lấy DB. Thiếu timeout/xử lý HTTP lỗi → BUG-10, đã sửa |
| B10 Cart | ✅ | Bỏ khoá `to talAmount`, làm tròn. Có test (R10) |
| F09 Home | ✅ | Phân trang 3 tab |
| F10 Vị trí | ✅ | Xử lý từ chối quyền trong `LocationHelper` |
| F11 Tìm kiếm | ✅ | |
| F12 Chi tiết món | ✅ | |
| F13 Giỏ nhóm theo quán | ✅ | Layout `item_cart_restaurant_group` đúng yêu cầu TC11 |

## R16 – Ngày 4 (B11–B13, F14–F16)

| Task | Kết luận | Nhận xét |
|---|---|---|
| B11 Callback | ✅ (đã vá) | MAC key2, idempotent, đối chiếu số tiền; dùng `timingSafeEqual` (BUG-13). Có test TC16 |
| B12 Push FCM | ✅ | Payload `orderId`, dọn token chết |
| B13 Chặn sai bước | ✅ | 409/403 + `order_status_history`, điều kiện `status = from` chống race. Có test (R14) |
| F14 Bản đồ | ✅ | |
| F15 Xác nhận & tạo đơn | **Chặn** | `restaurantId = 1L`, fallback đơn giả → BUG-03, BUG-05, BUG-06, BUG-07 |
| F16 ZaloPay | **Chặn** | Key trong APK, tạo giao dịch phía client, tin kết quả phía client → BUG-04 |

## R20 – Ngày 5 (B14–B17, F17–F20)

| Task | Kết luận | Nhận xét |
|---|---|---|
| B15 Migrate trong pipeline | ✅ | `start:migrate` chạy `prisma migrate deploy` trước khi start |
| B17 Swagger | ✅ | `ApiDoc` có ví dụ body/response cho mọi route |
| B14, B16 | ⏳ | Không thấy commit riêng; cần TV1 xác nhận đã chạy với tài khoản Owner thật |
| F17 Đơn hàng | ✅ | 5 tab + chi tiết + setcompleted |
| F18 Đánh giá | ✅ | |
| F19 Push service | ✅ | Kênh `crypter_food_orders` khớp backend, PendingIntent `FLAG_IMMUTABLE` |
| F20 Thông báo | ✅ | markAsRead khi mở |

## Việc tiếp theo cho từng người

- **TV2:** BUG-01 → 04 (Cao) trước, sau đó BUG-05 → 08. Khi sửa xong mở PR theo template, TV3 review trong ngày.
- **TV1:** BUG-09, xác nhận bucket policy, B14/B16.
- **TV3:** R01/R27 (tách MainActivity) sau khi F21–F24 của TV2 được merge; R21/R22 test 2 máy.
