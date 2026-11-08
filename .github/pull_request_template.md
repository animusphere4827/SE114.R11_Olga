## Task
<!-- Mã task trong KeHoach_Timeline_SE114.xlsx, ví dụ: F22, B24 -->
Task: 

## Thay đổi
<!-- Gạch đầu dòng ngắn: làm gì, ở file/màn nào -->
- 

## Cách kiểm tra
<!-- Các bước để người review tự chạy lại; ghi rõ tài khoản test (User/Owner), endpoint, màn hình -->
1. 

## Ảnh chụp / log (nếu có thay đổi giao diện)

## Checklist người mở PR
- [ ] Nhánh `feature/<mã-task>-<mô-tả>` tách từ `main` mới nhất, đã rebase/merge `main` trước khi mở PR
- [ ] Backend: `npm run typecheck` và `npm test` chạy xanh
- [ ] Android: `./gradlew assembleDebug` build được, app không crash ở màn vừa sửa
- [ ] Không commit secret: `.env`, `google-services.json`, keystore, key ZaloPay/Supabase/Firebase
- [ ] Không gán cứng id (restaurantId, foodId, userId…), không có dữ liệu mock trong luồng thật
- [ ] Lỗi API được báo cho người dùng, **không** giả lập "thành công" khi server lỗi
- [ ] Cập nhật cột Trạng thái / % xong của task trong file timeline

> Merge chỉ sau khi TV3 approve (xem `docs/REVIEW_PROCESS.md`).
