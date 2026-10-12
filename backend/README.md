# Back-end Ophelia_Phamrsolone

REST API cho app Android, viết bằng **Node.js + TypeScript + NestJS**, dữ liệu lưu ở **PostgreSQL** qua **Prisma**, xác thực bằng **Firebase Auth**.

## Yêu cầu

- Node.js 22 trở lên
- Docker Desktop (để chạy PostgreSQL ở máy) hoặc một PostgreSQL có sẵn

## Chạy ở máy cá nhân

```bash
cd backend
cp .env.example .env          # rồi điền thông tin Firebase
docker compose up -d          # bật PostgreSQL
npm install                   # tự chạy "prisma generate"
npm run prisma:migrate        # tạo bảng (lần đầu sẽ hỏi tên migration, ví dụ "init")
npm run start:dev
```

- Kiểm tra: http://localhost:3000/health
- Tài liệu API (Swagger): http://localhost:3000/docs
- Emulator Android gọi API qua `http://10.0.2.2:3000/` (đã cấu hình sẵn trong `local.properties.example`)

## Xác thực

App đăng nhập bằng Firebase Auth, lấy ID token rồi gửi kèm mọi request:

```
Authorization: Bearer <Firebase ID token>
```

Mọi route đều yêu cầu token, trừ route gắn `@Public()` (hiện chỉ có `/health`). Gọi `GET /api/users/me` sau khi đăng nhập để tạo hoặc lấy user tương ứng trong PostgreSQL.

## Cấu trúc thư mục

```
src/
  main.ts              Khởi động app, prefix /api, Swagger, CORS
  app.module.ts        Gộp các module, bật guard xác thực toàn cục
  config/env.ts        Kiểm tra biến môi trường bằng Zod
  prisma/              PrismaService (kết nối PostgreSQL)
  firebase/            Khởi tạo Firebase Admin SDK
  auth/                Guard verify ID token, decorator @Public, @CurrentUser
  health/              GET /health
  users/               GET /api/users/me
prisma/schema.prisma   Định nghĩa bảng
test/                  Unit test (Jest)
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
