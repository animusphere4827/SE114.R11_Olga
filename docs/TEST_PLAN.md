# Kế hoạch kiểm thử (R03)

Phụ trách: TV3. Kịch bản TC01–TC30 nằm ở sheet **Kiểm thử** trong `KeHoach_Timeline_SE114.xlsx`; file này mô tả *cách* test và phần nào đã tự động hoá.

## 1. Các tầng kiểm thử

| Tầng | Công cụ | Ở đâu | Chạy |
|---|---|---|---|
| Unit test backend | Jest + mock Prisma | `backend/test/*.spec.ts` | `cd backend && npm test` |
| Unit test Android | JUnit 4 | `app/src/test/java/...` | `./gradlew :app:testDebugUnitTest` |
| Test API | Postman (Collection Runner / Newman) | `docs/postman/` | Xem mục 3 |
| Test thủ công trên máy thật | 2 điện thoại (1 User, 1 Owner) | sheet Kiểm thử | Theo ngày trong sheet |
| UI test | Espresso (R28) | `app/src/androidTest/` | Chưa làm – chờ R01 |

## 2. Unit test backend hiện có

| File | Task | Nội dung | TC liên quan |
|---|---|---|---|
| `auth.guard.spec.ts` | R05 | `@Public`, thiếu/sai token → 401, Supabase lỗi mạng → 503, liên kết uid theo SĐT, RolesGuard | TC04 |
| `users.service.spec.ts` | R05 | Đăng ký lần đầu / đã có, SĐT trùng → 409, Owner tạo sẵn quán | TC01, TC03 |
| `supabase-auth.service.spec.ts` | – | OTP, làm mới phiên, phân biệt lỗi token (401) với lỗi mạng (503), validate đầu vào | TC02, TC26 |
| `fooditems.service.spec.ts` | R10 | Phân trang, kẹp pageSize, tìm theo tên, tạo/sửa món đúng quán, tắt còn hàng, validate DTO | TC09, TC10, TC22, TC23 |
| `cart.service.spec.ts` | R10 | Giỏ nhiều nhà hàng + tổng tiền, thêm/đặt số lượng, xoá món/giỏ | TC11 |
| `order-state.spec.ts` | R14 | 4 bước hợp lệ, sai bước → 409, race condition, sai quyền → 403, ZaloPay chưa trả không duyệt, đánh giá, validate tạo đơn | TC12, TC13, TC17–TC21 |
| `zalopay.service.spec.ts` | R17 (phần tự động) | Điều kiện tạo giao dịch, chữ ký MAC, timeout/HTTP lỗi → 502, callback MAC sai / gọi lại 2 lần / sai số tiền | TC14, TC16 |
| `http-exception.filter.spec.ts` | R07 | Định dạng lỗi thống nhất, map lỗi Prisma | – |
| `env.spec.ts`, `health.controller.spec.ts` | – | Có sẵn (đã sửa env.spec) | – |

Kết quả 09/11/2026: **9 suite, 130 test, tất cả đạt.**

## 3. Test API bằng Postman (R06 và các ngày sau)

1. Import `docs/postman/Kryptchi.postman_collection.json` và một environment (`local` hoặc `staging`).
2. Lấy access token cho 2 tài khoản test (cần `.env` của backend và số thử nghiệm trong Supabase):
   ```bash
   cd backend
   node --env-file=.env dev-token.mjs +84900000002 <otp>
   node --env-file=.env dev-token.mjs +84900000003 <otp>
   ```
   Dán vào biến `userToken`, `ownerToken` (token sống 1 giờ).
3. Chạy **Collection Runner** theo thứ tự folder 00 → 06. Các request lưu `foodId`, `restaurantId`, `orderId`… cho request sau.
4. Request nào đỏ → ghi vào `docs/BUGS.md` và sheet Kiểm thử, gửi TV1.

Chạy bằng dòng lệnh (không cần cài Postman):
```bash
npx newman run docs/postman/Kryptchi.postman_collection.json -e docs/postman/staging.postman_environment.json --env-var userToken=... --env-var ownerToken=...
```

Muốn sửa collection: sửa `docs/postman/gen_postman.py` rồi chạy `python docs/postman/gen_postman.py docs/postman`.

## 4. Test thủ công (cần máy thật)

Không tự động hoá được, TV3 chạy theo lịch trong sheet:

| Đợt | TC | Điều kiện trước |
|---|---|---|
| R09 | TC01–TC06 | BUG-01, BUG-02 đã sửa |
| R13 | TC07–TC11 | |
| R17 | TC12–TC16 | BUG-03, BUG-04 đã sửa; ZaloPay sandbox app trên máy |
| R21 | TC17–TC24 | 2 máy: 1 User, 1 Owner; F22–F24 đã merge |
| R22 | Regression TC01–TC28 | |
| R29/R30 | TC27–TC30 | APK release, backend production |

Ghi chú: với tình trạng code hiện tại, TC02, TC04, TC05, TC12, TC14, TC15, TC26 **dự kiến lỗi** do BUG-01 → BUG-04.
