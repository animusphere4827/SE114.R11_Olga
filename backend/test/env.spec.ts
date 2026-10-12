import { validateEnv } from '../src/config/env';

describe('validateEnv', () => {
  const base = {
    DATABASE_URL: 'postgresql://u:p@localhost:5432/db',
    FIREBASE_PROJECT_ID: 'demo',
  };

  it('nhận cấu hình hợp lệ và điền giá trị mặc định', () => {
    const env = validateEnv(base);
    expect(env.PORT).toBe(3000);
    expect(env.NODE_ENV).toBe('development');
  });

  it('báo lỗi khi thiếu DATABASE_URL', () => {
    expect(() => validateEnv({ FIREBASE_PROJECT_ID: 'demo' })).toThrow(/DATABASE_URL/);
  });
});
