# Quy trình review & merge (R02)

Áp dụng cho cả nhóm từ ngày 09/11/2026. TV3 là người review chính.

## 1. Nhánh

| Loại | Tên nhánh | Ví dụ |
|---|---|---|
| Tính năng | `feature/<mã-task>-<mô-tả-ngắn>` | `feature/F22-owner-orders` |
| Sửa lỗi | `fix/<mã-lỗi hoặc task>-<mô-tả>` | `fix/BUG07-login-fake-token` |
| Tài liệu / test | `docs/...`, `test/...` | `test/R14-order-state-machine` |

- Không commit thẳng lên `main`. Mỗi PR chỉ 1–3 task, càng nhỏ càng dễ review.
- Trước khi mở PR: `git fetch && git merge origin/main` (hoặc rebase) và tự build lại.

## 2. Nhịp trong ngày

| Giờ | Việc |
|---|---|
| 09:00 | Họp nhanh 15 phút: hôm qua xong gì, hôm nay làm gì, vướng gì |
| trước 17:00 | Mỗi người mở PR cho phần đã xong trong ngày |
| buổi tối | TV3 review; PR được approve thì merge (squash hoặc merge commit) |
| sáng hôm sau | TV3 test bản `main` đã merge, ghi lỗi vào `docs/BUGS.md` và sheet Kiểm thử |

## 3. Quy tắc merge

1. Cần **1 approve của TV3** (PR của TV3 thì TV1 hoặc TV2 duyệt).
2. Mọi comment mức **Chặn** phải được sửa trước khi merge; mức **Nên sửa** có thể tạo task/lỗi để sửa sau.
3. Backend: `npm run typecheck` + `npm test` xanh. Android: build `assembleDebug` được.
4. Không merge khi còn conflict hoặc khi CI (B26) đỏ.

## 4. Checklist review

### Chung
- [ ] Đúng phạm vi task, không kèm thay đổi ngoài lề (format lại cả file, đổi `.idea/`…)
- [ ] Không có secret, token, số điện thoại thật trong code/commit
- [ ] Commit message rõ ràng, có mã task

### Backend (NestJS + Prisma)
- [ ] Route mới đã đúng quyền: `@Public()` chỉ khi thật sự public; `@Roles('Owner')` cho API chủ quán
- [ ] Kiểm tra quyền sở hữu dữ liệu (đơn của user, quán của owner) chứ không chỉ kiểm tra role
- [ ] Validate input bằng zod (`parseBody`) hoặc pipe; id sai → 400, không tìm thấy → 404, sai bước → 409, sai quyền → 403
- [ ] Tiền tính ở server, không tin số tiền client gửi lên
- [ ] Có unit test cho logic mới quan trọng (máy trạng thái đơn, thanh toán, quyền)
- [ ] Gọi dịch vụ ngoài (ZaloPay, FCM, Supabase) có xử lý lỗi/timeout

### Android
- [ ] Không gán cứng id, không dữ liệu mock khi server lỗi; lỗi phải hiện cho người dùng
- [ ] Gọi API qua Repository, không gọi Retrofit trực tiếp trong màn hình
- [ ] Callback Retrofit không chạm vào view đã bị huỷ (màn đã đổi) → tránh crash
- [ ] Có trạng thái loading / empty / error (dùng `ui/UiState` + `util/Money`)
- [ ] Chuỗi hiển thị mới đặt trong `strings.xml` (R15)
- [ ] Không log token / thông tin cá nhân ở bản release

## 5. Mức độ comment

| Nhãn | Ý nghĩa |
|---|---|
| **Chặn** | Sai logic, crash, lỗ hổng bảo mật, mất dữ liệu → phải sửa trước khi merge |
| **Nên sửa** | Code khó bảo trì, thiếu test, UX chưa tốt → sửa trong PR này hoặc ghi lỗi |
| **Gợi ý** | Ý kiến cá nhân, không bắt buộc |
