// Unit test SupabaseAuthService: phân biệt lỗi của người dùng với lỗi kết nối
const auth = {
  getUser: jest.fn(),
  signInWithPassword: jest.fn(),
  refreshSession: jest.fn(),
  admin: { signOut: jest.fn(), createUser: jest.fn() },
};
const createClient = jest.fn((..._args: unknown[]) => ({ auth }));
jest.mock('@supabase/supabase-js', () => ({ createClient: (...args: unknown[]) => createClient(...args) }));
import { AuthController } from '../src/auth/auth.controller';
import { SupabaseAuthService } from '../src/auth/supabase-auth.service';
import { statusOf } from './helpers';

const svc = new SupabaseAuthService({ get: () => 'x' } as never);
const ctrl = new AuthController(svc);
const fail = (status: number, name = 'AuthApiError', code?: string) => ({
  data: { user: null, session: null },
  error: { status, name, code, message: 'x' },
});
const session = { access_token: 'a', refresh_token: 'r', expires_at: 100, expires_in: 3600 };
const SESSION = { accessToken: 'a', refreshToken: 'r', expiresAt: 100 };

beforeEach(() => jest.clearAllMocks());

describe('SupabaseAuthService', () => {
  it('trả uid, email và SĐT đã xác thực', async () => {
    auth.getUser.mockResolvedValue({
      data: { user: { id: 'u', phone: '84900000001', phone_confirmed_at: '2026', email: 'a@b.co' } },
      error: null,
    });
    await expect(svc.verifyToken('t')).resolves.toEqual({ uid: 'u', phone: '84900000001', email: 'a@b.co' });
    expect(auth.getUser).toHaveBeenCalledWith('t');
  });

  it('SĐT chưa xác thực → phone = null, không được dùng để nhận tài khoản cũ', async () => {
    auth.getUser.mockResolvedValue({ data: { user: { id: 'u', phone: '84900000001' } }, error: null });
    await expect(svc.verifyToken('t')).resolves.toEqual({ uid: 'u', phone: null, email: null });
  });

  it.each([
    ['token sai', fail(401), 401],
    ['phiên đã bị thu hồi', fail(403), 401],
    ['mất mạng', fail(0, 'AuthRetryableFetchError'), 503],
    ['Supabase lỗi', fail(500), 503],
    ['quá giới hạn', fail(429), 429],
  ])('verifyToken: %s', async (_n, res, status) => {
    auth.getUser.mockResolvedValue(res);
    expect(await statusOf(svc.verifyToken('t'))).toBe(status);
  });

  it('signIn đúng → trả phiên; sai mật khẩu → 401; mất mạng → 503', async () => {
    auth.signInWithPassword
      .mockResolvedValueOnce({ data: { session }, error: null })
      .mockResolvedValueOnce(fail(400, 'AuthApiError', 'invalid_credentials'))
      .mockResolvedValueOnce(fail(0, 'AuthRetryableFetchError'));
    await expect(svc.signIn('a@b.co', '123456')).resolves.toEqual(SESSION);
    expect(auth.signInWithPassword).toHaveBeenCalledWith({ email: 'a@b.co', password: '123456' });
    expect(await statusOf(svc.signIn('a@b.co', 'sai'))).toBe(401);
    expect(await statusOf(svc.signIn('a@b.co', '123456'))).toBe(503);
  });

  it('signUp: tạo user đã xác nhận email rồi đăng nhập luôn', async () => {
    auth.admin.createUser.mockResolvedValue({ data: { user: { id: 'u' } }, error: null });
    auth.signInWithPassword.mockResolvedValue({ data: { session }, error: null });
    await expect(svc.signUp('a@b.co', '123456')).resolves.toEqual(SESSION);
    expect(auth.admin.createUser).toHaveBeenCalledWith({ email: 'a@b.co', password: '123456', email_confirm: true });
  });

  it.each([
    ['email đã tồn tại', fail(422, 'AuthApiError', 'email_exists'), 409],
    ['mật khẩu yếu', fail(422, 'AuthApiError', 'weak_password'), 400],
    ['lỗi khác', fail(400), 400],
    ['mất mạng', fail(0, 'AuthRetryableFetchError'), 503],
  ])('signUp: %s', async (_n, res, status) => {
    auth.admin.createUser.mockResolvedValue(res);
    expect(await statusOf(svc.signUp('a@b.co', '123456'))).toBe(status);
    expect(auth.signInWithPassword).not.toHaveBeenCalled();
  });

  it('refresh token hết hiệu lực → 401; mất mạng → 503', async () => {
    auth.refreshSession.mockResolvedValueOnce(fail(400)).mockResolvedValueOnce(fail(0, 'AuthRetryableFetchError'));
    expect(await statusOf(svc.refresh('r'))).toBe(401);
    expect(await statusOf(svc.refresh('r'))).toBe(503);
  });

  it('mỗi lần gọi dùng một client riêng', async () => {
    auth.signInWithPassword.mockResolvedValue({ data: { session }, error: null });
    await svc.signIn('a@b.co', '123456');
    await svc.signIn('c@d.co', '123456');
    expect(createClient).toHaveBeenCalledTimes(2);
  });
});

describe('AuthController', () => {
  it.each([undefined, '', 'abc', 'a@b', 'a b@c.co', 123])('email %s → 400, không gọi Supabase', async (email) => {
    expect(await statusOf(() => ctrl.login({ email, password: '123456' }))).toBe(400);
    expect(await statusOf(() => ctrl.signUp({ email, password: '123456' }))).toBe(400);
    expect(auth.signInWithPassword).not.toHaveBeenCalled();
    expect(auth.admin.createUser).not.toHaveBeenCalled();
  });

  it.each([undefined, '', '12345', 123456, 'x'.repeat(73)])('mật khẩu %s → 400', async (password) => {
    expect(await statusOf(() => ctrl.signUp({ email: 'a@b.co', password }))).toBe(400);
  });

  it('email được trim và chuyển chữ thường', async () => {
    auth.signInWithPassword.mockResolvedValue({ data: { session }, error: null });
    await ctrl.login({ email: '  A@B.Co ', password: '123456' });
    expect(auth.signInWithPassword).toHaveBeenCalledWith({ email: 'a@b.co', password: '123456' });
  });
});
