# Back-end Ophelia_Phamrsolone

REST API cho app Android, viết bằng **Node.js + TypeScript + NestJS**, dữ liệu lưu ở **PostgreSQL** qua **Prisma**, xác thực bằng **Supabase Auth**.

## Yêu cầu

- Node.js 22 trở lên
- Docker Desktop (để chạy PostgreSQL ở máy) hoặc một PostgreSQL có sẵn

## Chạy ở máy cá nhân

```bash
cd backend
cp .env.example .env          # rồi điền thông tin Supabase, ZaloPay
docker compose up -d          # bật PostgreSQL
npm install                   # tự chạy "prisma generate"
npm run prisma:migrate        # tạo bảng (lần đầu sẽ hỏi tên migration, ví dụ "init")
npm run start:dev
```

- Kiểm tra: http://localhost:3000/health
- Tài liệu API (Swagger): http://localhost:3000/docs
- Emulator Android gọi API qua `http://10.0.2.2:3000/` (đã cấu hình sẵn trong `local.properties.example`)

## Xác thực

App đăng nhập bằng OTP qua `POST /api/auth/otp` và `POST /api/auth/verify` (backend gọi Supabase Auth), rồi gửi access token kèm mọi request:

```
Authorization: Bearer <access token>
```

Mọi route đều yêu cầu token, trừ route gắn `@Public()`: `/health`, `GET /api/categories`, 3 API `fooditems/recommended/*`, `POST /api/auth/otp|verify|refresh` và `POST /api/payments/zalopay/callback` (ZaloPay gọi, kiểm tra MAC key2).
Sau khi đăng nhập lần đầu, app gọi `POST /api/users/register` để tạo user; các lần sau gọi `GET /api/users/info` để lấy role.

Mọi lỗi trả về cùng định dạng `{ statusCode, error, message, details?, path, timestamp }` (`src/common/http-exception.filter.ts`).

Cấu hình một lần trong Supabase Dashboard (Authentication → Sign In / Providers → Phone):

1. Bật đăng nhập bằng số điện thoại và chọn dịch vụ SMS (ví dụ Twilio).
2. Để demo không tốn SMS: khai báo số thử nghiệm kèm OTP cố định 6 chữ số.

Lấy access token để test API bằng Postman (xem `../docs/TEST_PLAN.md`):

```bash
node --env-file=.env dev-token.mjs <+84...>          # gửi OTP
node --env-file=.env dev-token.mjs <+84...> <otp>    # in access token
```

## Cấu trúc thư mục

```
src/
  main.ts              Khởi động app, prefix /api, Swagger, CORS
  app.module.ts        Gộp các module, guard xác thực + role toàn cục, filter lỗi
  config/env.ts        Kiểm tra biến môi trường bằng Zod
  common/              Swagger helper (api-docs), serialize, http-exception.filter
  prisma/              PrismaService (kết nối PostgreSQL / Supabase)
  auth/                otp/verify/refresh/logout, SupabaseAuthGuard, RolesGuard, @Public, @CurrentDbUser
  users/               register, info, me, ownedrestaurant
  fooditems/           danh sách, chi tiết, gợi ý, ratings, POST/PUT món (Owner)
  categories/          GET categories
  images/, storage/    Upload ảnh lên Supabase Storage
  cart/                Giỏ hàng theo nhà hàng
  shippinginfo/        Tạo đơn, vòng đời đơn, đánh giá, lịch sử trạng thái
  payments/            ZaloPay: tạo giao dịch + callback
  notifications/       Thông báo trong DB (app tự tải)
  ratings/             Đánh giá của quán
  health/              GET /health
prisma/schema.prisma   Định nghĩa bảng
seed_extra.sql         Dữ liệu mẫu: thực đơn Hàn Quốc 30 món
test/                  Unit test (Jest, mock Prisma) – xem ../docs/TEST_PLAN.md
```

## Lệnh thường dùng

| Lệnh | Tác dụng |
|---|---|
| `npm run start:dev` | Chạy dev, tự reload khi sửa code |
| `npm run build` | Build ra `dist/` |
| `npm test` | Chạy unit test |
| `npm run prisma:migrate` | Tạo migration mới sau khi sửa `schema.prisma` |
| `npm run prisma:deploy` | Áp migration lên DB (dùng khi deploy) |
| `npm run prisma:studio` | Mở giao diện xem dữ liệu |

## Deploy lên Azure

1. Build image: `docker build -t ophelia-backend .`
2. Đẩy lên Azure Container Registry, chạy bằng Azure App Service hoặc Container Apps.
3. Khai báo biến môi trường giống `.env.example` (secret lấy từ Azure Key Vault). `DATABASE_URL` của Azure phải có `?sslmode=require`.
4. Trước khi chạy bản mới: `npm run prisma:deploy` để áp migration.
5. Đặt health check của App Service trỏ tới `/health`.
