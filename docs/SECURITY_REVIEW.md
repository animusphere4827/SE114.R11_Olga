# Rà soát bảo mật (R18)

Người rà soát: TV3 · Ngày: 09/11/2026 · Phạm vi: `main` @ `243f7e4` (backend NestJS + app Android)

Kết luận: **backend đạt** ở các điểm trong checklist; **app Android chưa đạt** ở luồng đăng nhập và thanh toán ZaloPay (xem mục 3). Các lỗi được đánh mã trong [BUGS.md](BUGS.md).

## 1. Secret & cấu hình

| Kiểm tra | Kết quả | Ghi chú |
|---|---|---|
| `.env`, `google-services.json`, keystore không có trong Git (kể cả lịch sử) | ✅ Đạt | `git log --all` chỉ thấy placeholder `-----BEGIN PRIVATE KEY-----\n...` trong `.env.example` |
| `SUPABASE_SERVICE_ROLE_KEY`, `FIREBASE_PRIVATE_KEY` chỉ ở backend / Azure app settings | ✅ Đạt | App Android không chứa key Supabase/Firebase Admin |
| Seed không chứa SĐT thật | ✅ Đạt | `seed.sql` (dữ liệu thật) bị gitignore; `seed_extra.sql` chỉ có số `09000000xx` |
| Key ZaloPay chỉ ở server | ❌ **Không đạt** | `app/.../zalopay/AppInfo.java` chứa `KEY1`, `KEY2` (bộ key demo sandbox 2553). Ai giải nén APK cũng ký được giao dịch → **BUG-04** |
| Swagger tắt ở production | ✅ Đạt | `main.ts` chỉ bật khi `NODE_ENV !== 'production'` |

## 2. Backend

| Kiểm tra | Kết quả | Ghi chú |
|---|---|---|
| Mọi route cần token, trừ `@Public()` | ✅ Đạt | Guard toàn cục. Public: `health`, `categories`, 3 API gợi ý, `payments/zalopay/callback` — đều là dữ liệu công khai hoặc có kiểm tra MAC |
| Phân quyền role trên route chủ quán | ✅ Đạt | `@Roles('Owner'[, 'Admin'])` cho `fooditems` POST/PUT, `images/custom/food`, `shippinginfo/owner/*`, approve/deliver/setdelivered, `users/ownedrestaurant` |
| Kiểm tra quyền sở hữu (không chỉ role) | ✅ Đạt | Đơn: người mua / chủ quán của đơn; món: đúng quán của owner. Có unit test (`order-state.spec.ts`, `fooditems.service.spec.ts`) |
| Tiền tính ở server | ✅ Đạt | Tạo đơn lấy giá DB; ZaloPay lấy `total_price` DB; callback đối chiếu số tiền |
| Token bị thu hồi | ✅ Đạt | `verifyIdToken(token, true)` |
| Callback ZaloPay chống giả mạo | ✅ Đạt (đã vá) | Kiểm tra MAC key2. **Đã sửa trong nhánh này:** so MAC bằng `timingSafeEqual`; thêm timeout 15s + xử lý HTTP lỗi khi gọi ZaloPay `/create` (trước đây có thể treo hoặc trả 500) |
| Upload ảnh | ⚠️ Tạm đạt | Giới hạn 5 MB, chỉ JPEG/PNG/WEBP — nhưng kiểu file lấy từ `Content-Type` client gửi, chưa kiểm tra magic bytes → **BUG-12** (thấp) |
| Lộ lỗi nội bộ | ✅ Đạt (đã vá) | **R07:** `AllExceptionsFilter` trả `{statusCode, error, message, details?, path, timestamp}`; lỗi lạ trả câu chung, stack chỉ ghi log |
| Bucket Supabase chỉ public-read | ⏳ Chưa kiểm được | Cần TV1 mở dashboard Supabase xác nhận policy `food-images`, `avatars` không cho `anon` ghi |
| CORS | ✅ Đạt | Mặc định tắt; chỉ bật origin trong `CORS_ORIGINS` |

## 3. App Android

| Kiểm tra | Kết quả | Ghi chú |
|---|---|---|
| HTTPS ở release | ✅ Đạt | `network_security_config` release chặn cleartext; bản debug mới cho HTTP + CA user |
| `allowBackup=false` | ✅ Đạt | |
| Log HTTP body chỉ ở debug | ✅ Đạt | `HttpLoggingInterceptor` = NONE ở release |
| Không log token | ⚠️ | FCM token bị `Log.d` ở `AuthRepository:330`, `AppFirebaseMessagingService:33` (debug vẫn in ở release vì `Log.d` không bị strip) → **BUG-11** |
| Xác thực thật | ❌ **Không đạt** | Màn đăng nhập gửi OTP cứng `"123456"`; khi lỗi thì tạo token giả và vẫn vào app → **BUG-01** |
| Làm mới ID token | ❌ **Không đạt** | Token Firebase lưu cố định, hết hạn sau 1 giờ → TC26 sẽ lỗi → **BUG-02** |
| Xác nhận thanh toán | ❌ **Không đạt** | App tự coi là "đã thanh toán" khi: bấm nút giả lập, WebView chuyển sang `zalopay://`, hoặc deep link `demozpdk://app?status=1`. Deep link này `BROWSABLE` → **bất kỳ trang web nào** cũng mở được app với trạng thái "thanh toán thành công" → **BUG-04** |
| Fallback tạo giao dịch phía client | ❌ **Không đạt** | Khi backend lỗi, app tự ký giao dịch bằng key trong APK, không có `callback_url` → server không bao giờ biết đơn đã trả → **BUG-04** |

## 4. Việc cần làm tiếp

1. TV2 sửa BUG-01, BUG-02, BUG-04 (mức Cao) trước code freeze ngày 8.
2. TV1 xác nhận policy bucket Supabase và bật Application Insights (B27) để xem log lỗi 5xx.
3. TV3 chạy lại mục 3 sau khi TV2 sửa (R24).
