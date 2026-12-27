import { z } from 'zod';

// Biến để trống ("") coi như không khai báo.
const optional = <T extends z.ZodTypeAny>(schema: T) =>
  z.preprocess((v) => (v === '' ? undefined : v), schema.optional());

// Kiểm tra biến môi trường ngay khi khởi động: thiếu hoặc sai là dừng luôn.
const envSchema = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().int().positive().default(3000),
  DATABASE_URL: z.string().url(),
  CORS_ORIGINS: z.string().default(''),
  SUPABASE_URL: z.string().url(),
  SUPABASE_SERVICE_ROLE_KEY: z.string().min(1),
  // ZaloPay (thanh toán C-Food cũ): RoomCy không dùng nên không bắt buộc.
  // Thiếu thì API thanh toán ZaloPay trả 503, phần còn lại chạy bình thường.
  ZALOPAY_APP_ID: optional(z.coerce.number().int().positive()),
  ZALOPAY_KEY1: optional(z.string().min(1)),
  ZALOPAY_KEY2: optional(z.string().min(1)),
  ZALOPAY_ENDPOINT: z.string().url().default('https://sb-openapi.zalopay.vn/v2'),
  ZALOPAY_CALLBACK_URL: optional(z.string().url()),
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
