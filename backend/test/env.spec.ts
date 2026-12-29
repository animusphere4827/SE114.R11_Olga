import { validateEnv } from '../src/config/env';

describe('validateEnv', () => {
  const base = {
    DATABASE_URL: 'postgresql://u:p@localhost:5432/db',
    SUPABASE_URL: 'https://demo.supabase.co',
    SUPABASE_SERVICE_ROLE_KEY: 'service-role',
  };

  it('nhận cấu hình hợp lệ và điền giá trị mặc định', () => {
    const env = validateEnv(base);
    expect(env.PORT).toBe(3000);
    expect(env.NODE_ENV).toBe('development');
  });

  it('báo lỗi khi thiếu DATABASE_URL', () => {
    expect(() => validateEnv({ SUPABASE_URL: 'https://demo.supabase.co' })).toThrow(/DATABASE_URL/);
  });

  it('báo lỗi khi SUPABASE_URL không phải URL', () => {
    expect(() => validateEnv({ ...base, SUPABASE_URL: 'khong-phai-url' })).toThrow(/SUPABASE_URL/);
  });
});
