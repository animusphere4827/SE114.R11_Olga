# Danh sách lỗi (R19)

Nguồn: review code `main` @ `243f7e4` (R04, R08, R12, R16, R20) và rà soát bảo mật (R18).
Cập nhật: 09/11/2026 · Người ghi: TV3.

Mức độ: **Cao** = sai luồng chính / bảo mật / mất dữ liệu, phải xong trước code freeze (ngày 8, 11/11).
**TB** = nên sửa trong đợt. **Thấp** = để sau nếu kịp.

| Mã | Mức | Khu vực | Mô tả | Vị trí | TC bị ảnh hưởng | Người sửa | Hạn | Trạng thái |
|---|---|---|---|---|---|---|---|---|
| BUG-01 | Cao | Android – Đăng nhập | Màn đăng nhập gọi `verifyOtpAndLogin(..., null, "123456", ...)`: không gửi OTP thật. Khi lỗi thì nhánh fallback (`onResponse` lẫn `onFailure`) đều đặt `signedIn = true` và lưu token giả `token_login_*` / `token_local_*`. `registerWithBackendDirectly` cũng tạo token giả `token_user_*`. Kết quả: vào được app không cần xác thực, sau đó mọi API trả 401. Nếu `lastVerificationId` null, `PhoneAuthProvider.getCredential("", …)` có thể ném `IllegalArgumentException` → crash | `MainActivity.java:324-368`, `AuthRepository.java:183-223, 306-316` | TC02, TC04, TC05 | TV2 | 10/11 | Mở |
| BUG-02 | Cao | Android – Token | ID token Firebase chỉ lấy lúc đăng nhập rồi lưu trong SharedPreferences; token hết hạn sau 1 giờ và không được làm mới → 401, bị đăng xuất. Đề xuất: `AuthInterceptor` gọi `FirebaseAuth.getInstance().getCurrentUser().getIdToken(false)` (SDK tự refresh, có cache) bằng `Tasks.await` trên thread OkHttp | `AuthInterceptor.java`, `TokenManager.java` | TC26 | TV2 | 10/11 | Mở |
| BUG-03 | Cao | Android – Tạo đơn | `restaurantId` gán cứng `1L`; `foodId` parse lỗi thì thành `1`. Backend trả 400 cho món của quán khác → app rơi vào `handleOrderFallback`: tạo đơn giả ID ngẫu nhiên và báo "Đặt đơn thành công" dù server không có đơn. Đề xuất: đặt đơn theo từng giỏ (`CartItem.restaurant.id`), bỏ `handleOrderFallback`, hiện lỗi server cho người dùng | `MainActivity.java:1146-1155, 1220-1279` | TC11, TC12 | TV2 | 10/11 | Mở |
| BUG-04 | Cao | Android – ZaloPay | (a) `KEY1/KEY2` nằm trong APK. (b) Khi backend lỗi, `createOrderDirectSandbox` tự tạo giao dịch không có `callback_url` → payment kẹt `Pending`, chủ quán không duyệt được. (c) App coi là đã trả khi: bấm "Giả lập", WebView chuyển `zalopay://`, hoặc deep link `demozpdk://app?status=1` (intent-filter `BROWSABLE` → trang web bất kỳ mở được). Đề xuất: xoá `AppInfo.KEY*` và `createOrderDirectSandbox`; sau khi ZaloPay trả về, gọi `GET shippinginfo/detail/{id}` và chỉ báo thành công khi `paymentStatus == "Succeeded"` (poll vài lần); nút Giả lập chỉ hiện khi `BuildConfig.DEBUG` | `zalopay/AppInfo.java`, `ZaloPayHelper.java:96-176, 260-300, 315-340`, `MainActivity.java:1176-1217, 1890-1910` | TC14, TC15 | TV2 | 10/11 | Mở |
| BUG-05 | TB | Android – Ổn định | `foods.get(0)` khi danh sách món rỗng (chưa tải xong / lỗi mạng) → `IndexOutOfBoundsException` | `MainActivity.java:1187, 1235, 1249, 1894` | TC25 | TV2 | 11/11 | Mở |
| BUG-06 | TB | Android – Dữ liệu | Mã đơn tạo bằng `Math.random()` khi response null hoặc từ deep link → màn hình hiện mã đơn không tồn tại | `MainActivity.java:1167-1168, 1230, 1894` | TC12, TC14 | TV2 | 11/11 | Mở |
| BUG-07 | TB | Android – Giỏ | Thanh toán thành công chỉ xoá giỏ của quán `1` (`clearCart(restaurantId=1)`) | `MainActivity.java:1173, 1189` | TC12 | TV2 | 11/11 | Mở (sửa cùng BUG-03) |
| BUG-08 | TB | Android – Đăng nhập | `fetchUserInfo` lỗi mạng hoặc 5xx vẫn trả "thành công" bằng dữ liệu cũ trong SharedPreferences, kể cả khi token không còn hợp lệ → vào app ở chế độ "offline" giả | `AuthRepository.java:251-277` | TC05, TC25 | TV2 | 11/11 | Mở |
| BUG-09 | TB | Backend – ZaloPay | Callback đánh dấu `Succeeded` cả khi đơn đã `Cancelled` (sau B24). Cần ghi nhận để hoàn tiền (UC14 – ngoài phạm vi) hoặc ít nhất log cảnh báo | `zalopay.service.ts` `handleCallback` | TC28 | TV1 | 11/11 | Mở |
| BUG-10 | TB | Backend – ZaloPay | Gọi ZaloPay `/create` không có timeout và không kiểm tra `res.ok`: sandbox chậm thì request treo, trả HTML thì `res.json()` ném lỗi → 500 | `zalopay.service.ts` `createOrder` | TC14 | TV3 | 09/11 | **Đã sửa** (nhánh `feature/tv3-review-test`, có test) |
| BUG-11 | Thấp | Android – Log | FCM token in ra Logcat bằng `Log.d` (không bị loại ở release) | `AuthRepository.java:330`, `AppFirebaseMessagingService.java:33` | – | TV2 | 11/11 | Mở |
| BUG-12 | Thấp | Backend – Upload | Kiểu ảnh lấy theo `Content-Type` client gửi, chưa kiểm tra magic bytes | `storage.service.ts` | TC22 | TV1 | – | Mở |
| BUG-13 | Thấp | Backend – ZaloPay | So MAC callback bằng `!==` (không thời gian hằng) | `zalopay.service.ts` | TC16 | TV3 | 09/11 | **Đã sửa** (`timingSafeEqual`) |
| BUG-14 | Thấp | Backend – Test | `test/env.spec.ts` hỏng từ khi thêm biến Supabase/ZaloPay bắt buộc → `npm test` đỏ | `backend/test/env.spec.ts` | – | TV3 | 09/11 | **Đã sửa** |
| BUG-15 | Thấp | Android – FCM | `onNewToken` gọi `registerDeviceToken()` cả khi chưa đăng nhập → request 401 → `ErrorInterceptor` xoá phiên | `AppFirebaseMessagingService.java:31-40` | TC06 | TV2 | – | Mở |
| BUG-16 | Thấp | Android – Kiến trúc | `MainActivity.java` 2261 dòng chứa mọi màn hình; dễ conflict, khó test. Xử lý ở R01/R27 sau khi TV2 xong F21–F24 | `MainActivity.java` | – | TV3 | 11/11 | Hoãn (theo thống nhất) |

## Tổng hợp

| Mức | Mở | Đã sửa | Hoãn |
|---|---|---|---|
| Cao | 4 | 0 | 0 |
| TB | 5 | 1 | 0 |
| Thấp | 3 | 2 | 1 |
