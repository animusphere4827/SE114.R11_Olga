# Backend RoomCy

REST API cho app Android RoomCy, viết bằng **NestJS + TypeScript**. Dữ liệu lưu ở **PostgreSQL (Supabase)** qua **Prisma**, xác thực bằng **Supabase Auth**, ảnh phòng lưu ở **Supabase Storage**. Bản chạy thật nằm trên Railway: `https://se114r11olga-production.up.railway.app`.

## Chạy ở máy cá nhân

Cần Node.js 22 trở lên, và Docker Desktop nếu muốn chạy PostgreSQL ở máy.

```bash
cd backend
cp .env.example .env          # điền DATABASE_URL, SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY
docker compose up -d          # bật PostgreSQL ở máy (bỏ qua nếu dùng Supabase)
npm install                   # tự chạy "prisma generate"
npm run prisma:deploy         # tạo bảng theo các migration có sẵn
npm run start:dev
```

- Kiểm tra: http://localhost:3000/health
- Tài liệu API (Swagger, chỉ bật ngoài production): http://localhost:3000/docs
- Emulator Android gọi API qua `http://10.0.2.2:3000/api/`

## Xác thực và phân quyền

- App gửi email và mật khẩu tới `POST /api/auth/signup` hoặc `/api/auth/login`. Backend chuyển cho Supabase Auth và trả về access token cùng refresh token. Token hết hạn thì gọi `POST /api/auth/refresh`.
- Mọi request sau đó gửi `Authorization: Bearer <access token>`. Route không cần đăng nhập được gắn `@Public()`.
- Hai vai trò: `User` (người thuê) và `Owner` (chủ trọ). Route của chủ trọ gắn `@Roles('Owner')`, và mỗi service còn kiểm tra quyền sở hữu (chủ trọ chỉ sửa phòng của mình, khách chỉ xem lịch của mình).
- Mọi lỗi trả về cùng định dạng `{ statusCode, error, message, details?, path, timestamp }`.

## Biểu đồ thư mục

```
backend/
├── src/
│   ├── main.ts                     Khởi động, tiền tố /api, Swagger, CORS
│   ├── app.module.ts               Gộp module, guard xác thực + phân quyền toàn cục, bộ lọc lỗi
│   ├── roomcy/                     Nghiệp vụ RoomCy
│   │   ├── rooms.controller.ts         Phòng, nhà trọ, tìm kiếm, đã lưu, uy tín chủ trọ, xóa phòng
│   │   ├── rooms.service.ts
│   │   ├── appointments.controller.ts  Khung giờ, đặt lịch, xác nhận/từ chối, mã gặp mặt, đánh giá
│   │   ├── appointments.service.ts
│   │   ├── appointment-jobs.ts         Chạy 5 phút/lần: hết hạn lịch chờ, nhắc lịch sắp tới
│   │   ├── roomcy.dto.ts               Schema Zod kiểm tra dữ liệu gửi lên
│   │   ├── roomcy.util.ts              Giờ Việt Nam, khoảng cách giữa hai tọa độ
│   │   └── roomcy.module.ts
│   ├── auth/                       Supabase Auth, guard JWT, @Public, @Roles, @CurrentDbUser
│   ├── users/                      Tạo hồ sơ sau đăng ký, lấy thông tin người dùng
│   ├── notifications/              Thông báo trong ứng dụng
│   ├── images/                     POST /images/custom/room: upload ảnh phòng
│   ├── storage/                    Ghi ảnh lên Supabase Storage
│   ├── prisma/                     PrismaService
│   ├── common/                     parseBody, bộ lọc lỗi, chuyển đổi BigInt/ngày giờ, mô tả Swagger
│   ├── config/env.ts               Kiểm tra biến môi trường khi khởi động
│   └── health/                     GET /health
├── prisma/
│   ├── schema.prisma               Định nghĩa bảng
│   └── migrations/                 Lịch sử thay đổi cơ sở dữ liệu
├── test/                           Unit test Jest (mock Prisma)
├── seed_roomcy.sql                 Dữ liệu mẫu: 10 phòng ảnh thật, lịch hẹn, đánh giá, thông báo
├── seed-auth.mjs                   Tạo tài khoản đăng nhập cho người dùng mẫu (chạy sau seed)
├── Dockerfile                      Image chạy trên Railway (migrate rồi khởi động)
└── docker-compose.yml              PostgreSQL cho máy cá nhân
```

> `schema.prisma` vẫn còn các bảng của đề tài C-Food cũ (món ăn, giỏ hàng, đơn hàng). Code dùng chúng đã được gỡ, còn bảng thì giữ lại vì xóa bảng cần một migration chạy trên cơ sở dữ liệu thật.

## Dữ liệu mẫu

1. Chạy `seed_roomcy.sql` trong SQL Editor của Supabase. File tự xóa dữ liệu mẫu cũ trước khi nạp, chạy lại nhiều lần được.
2. Muốn đăng nhập bằng tài khoản mẫu: `SEED_PASSWORD=<mật khẩu> node --env-file=.env seed-auth.mjs` (xem đầu file để biết các tùy chọn `--dry-run`, `--remove`).

## Lệnh thường dùng

| Lệnh | Tác dụng |
|---|---|
| `npm run start:dev` | Chạy dev, tự reload khi sửa code |
| `npm run build` | Build ra `dist/` |
| `npm test` | Chạy unit test |
| `npm run typecheck` | Kiểm tra kiểu TypeScript |
| `npm run prisma:migrate` | Tạo migration mới sau khi sửa `schema.prisma` |
| `npm run prisma:deploy` | Áp migration lên cơ sở dữ liệu |

## Triển khai trên Railway

1. Tạo dịch vụ từ kho GitHub, thư mục gốc `backend`, build bằng `Dockerfile`.
2. Khai báo biến môi trường giống `.env.example`: `DATABASE_URL` (Supabase, cổng 6543, `?pgbouncer=true`), `DIRECT_URL` (cổng 5432), `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`.
3. Push lên `main`, Railway tự build, chạy migration rồi khởi động. Kiểm tra `/health` trả về 200.
