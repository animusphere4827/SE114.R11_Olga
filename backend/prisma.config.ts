import 'dotenv/config';
import { defineConfig } from 'prisma/config';

export default defineConfig({
  schema: 'prisma/schema.prisma',
  migrations: { path: 'prisma/migrations' },
  datasource: {
    // Migrate ưu tiên DIRECT_URL (Supabase session pooler, cổng 5432).
    // Không có DIRECT_URL (chạy local) thì dùng DATABASE_URL như cũ.
    // "prisma generate" không cần DB nên cho phép thiếu cả hai.
    url:
      process.env.DIRECT_URL ??
      process.env.DATABASE_URL ??
      'postgresql://placeholder@localhost:5432/placeholder',
  },
});