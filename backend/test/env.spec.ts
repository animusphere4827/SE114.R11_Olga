import { validateEnv } from '../src/config/env';

describe('validateEnv', () => {
  const base = {
    DATABASE_URL: 'postgresql://u:p@localhost:5432/db',
    SUPABASE_URL: 'https://demo.supabase.co',
    SUPABASE_SERVICE_ROLE_KEY: 'service-role',
    ZALOPAY_APP_ID: '2553',
    ZALOPAY_KEY1: 'k1',
    ZALOPAY_KEY2: 'k2',
    ZALOPAY_CALLBACK_URL: 'https://example.com/api/payments/zalopay/callback',
  };

  it('nhận cấu hình hợp lệ và điền giá trị mặc định', () => {
    const env = validateEnv(base);
    expect(env.PORT).toBe(3000);
    expect(env.NODE_ENV).toBe('development');
    expect(env.ZALOPAY_APP_ID).toBe(2553);
    expect(env.ZALOPAY_ENDPOINT).toBe('https://sb-openapi.zalopay.vn/v2');
  });

  it('không bắt buộc biến ZaloPay (RoomCy không dùng), chuỗi rỗng coi như không có', () => {
    const { ZALOPAY_APP_ID: _a, ZALOPAY_KEY1: _k1, ZALOPAY_KEY2: _k2, ZALOPAY_CALLBACK_URL: _c, ...rest } = base;
    const env = validateEnv({ ...rest, ZALOPAY_KEY2: '' });
    expect(env.ZALOPAY_APP_ID).toBeUndefined();
    expect(env.ZALOPAY_KEY2).toBeUndefined();
  });

  it('vẫn báo lỗi khi biến ZaloPay có giá trị sai', () => {
    expect(() => validateEnv({ ...base, ZALOPAY_CALLBACK_URL: 'khong-phai-url' })).toThrow(/ZALOPAY_CALLBACK_URL/);
  });

  it('báo lỗi khi thiếu DATABASE_URL', () => {
    expect(() => validateEnv({ SUPABASE_URL: 'https://demo.supabase.co' })).toThrow(/DATABASE_URL/);
  });
});
