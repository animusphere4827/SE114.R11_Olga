import 'dotenv/config';
import { defineConfig } from 'prisma/config';

export default defineConfig({
  schema: 'prisma/schema.prisma',
  migrations: { path: 'prisma/migrations' },
  datasource: {
    // "prisma generate" không cần kết nối DB nên cho phép thiếu DATABASE_URL
    // (ví dụ lúc npm install hay docker build). Migrate thì bắt buộc phải có.
    url: process.env.DATABASE_URL ?? 'postgresql://placeholder@localhost:5432/placeholder',
  },
});
