import { z } from 'zod';

// Kiểm tra biến môi trường ngay khi khởi động: thiếu hoặc sai là dừng luôn.
const envSchema = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().int().positive().default(3000),
  DATABASE_URL: z.string().url(),
  // Đường dẫn tới file service account (chạy local) hoặc để trống khi chạy
  // trên Azure với GOOGLE_APPLICATION_CREDENTIALS / biến FIREBASE_* bên dưới.
  FIREBASE_PROJECT_ID: z.string().min(1),
  FIREBASE_CLIENT_EMAIL: z.string().email().optional(),
  FIREBASE_PRIVATE_KEY: z.string().optional(),
  CORS_ORIGINS: z.string().default(''),
  SUPABASE_URL: z.string().url(),
  SUPABASE_SERVICE_ROLE_KEY: z.string().min(1),
  ZALOPAY_APP_ID: z.coerce.number().int().positive(),
  ZALOPAY_KEY1: z.string().min(1),
  ZALOPAY_KEY2: z.string().min(1),
  ZALOPAY_ENDPOINT: z.string().url().default('https://sb-openapi.zalopay.vn/v2'),
  ZALOPAY_CALLBACK_URL: z.string().url(),
});

export type Env = z.infer<typeof envSchema>;

export function validateEnv(config: Record<string, unknown>): Env {
  const parsed = envSchema.safeParse(config);
  if (!parsed.success) {
    const issues = parsed.error.issues
      .map((i) => `  - ${i.path.join('.')}: ${i.message}`)
      .join('\n');
    throw new Error(`Biến môi trường không hợp lệ:\n${issues}`);
  }
  return parsed.data;
}
