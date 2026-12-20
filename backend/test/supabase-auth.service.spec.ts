// Unit test SupabaseAuthService: phân biệt lỗi của người dùng với lỗi kết nối
const auth = {
  getUser: jest.fn(),
  signInWithOtp: jest.fn(),
  verifyOtp: jest.fn(),
  refreshSession: jest.fn(),
  admin: { signOut: jest.fn() },
};
const createClient = jest.fn((..._args: unknown[]) => ({ auth }));
jest.mock('@supabase/supabase-js', () => ({ createClient: (...args: unknown[]) => createClient(...args) }));
import { AuthController } from '../src/auth/auth.controller';
import { SupabaseAuthService } from '../src/auth/supabase-auth.service';
import { statusOf } from './helpers';

const svc = new SupabaseAuthService({ get: () => 'x' } as never);
const ctrl = new AuthController(svc);
const fail = (status: number, name = 'AuthApiError') => ({ data: { user: null, session: null }, error: { status, name, message: 'x' } });
const session = { access_token: 'a', refresh_token: 'r', expires_at: 100, expires_in: 3600 };

beforeEach(() => jest.clearAllMocks());

describe('SupabaseAuthService', () => {
  it('trả uid và SĐT đã xác thực', async () => {
    auth.getUser.mockResolvedValue({ data: { user: { id: 'u', phone: '84900000001', phone_confirmed_at: '2026' } }, error: null });
    await expect(svc.verifyToken('t')).resolves.toEqual({ uid: 'u', phone: '84900000001' });
    expect(auth.getUser).toHaveBeenCalledWith('t');
  });

  it('SĐT chưa xác thực → phone = null, không được dùng để nhận tài khoản cũ', async () => {
    auth.getUser.mockResolvedValue({ data: { user: { id: 'u', phone: '84900000001' } }, error: null });
    await expect(svc.verifyToken('t')).resolves.toEqual({ uid: 'u', phone: null });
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

  it('verifyOtp đúng → trả phiên; sai → 400', async () => {
    auth.verifyOtp.mockResolvedValueOnce({ data: { session }, error: null }).mockResolvedValueOnce(fail(403));
    await expect(svc.verifyOtp('+84900000001', '123456')).resolves.toEqual({ accessToken: 'a', refreshToken: 'r', expiresAt: 100 });
    expect(await statusOf(svc.verifyOtp('+84900000001', '000000'))).toBe(400);
  });

  it('refresh token hết hiệu lực → 401; mất mạng → 503', async () => {
    auth.refreshSession.mockResolvedValueOnce(fail(400)).mockResolvedValueOnce(fail(0, 'AuthRetryableFetchError'));
    expect(await statusOf(svc.refresh('r'))).toBe(401);
    expect(await statusOf(svc.refresh('r'))).toBe(503);
  });

  it('mỗi lần gọi dùng một client riêng', async () => {
    auth.verifyOtp.mockResolvedValue({ data: { session }, error: null });
    await svc.verifyOtp('+84900000001', '123456');
    await svc.verifyOtp('+84900000002', '123456');
    expect(createClient).toHaveBeenCalledTimes(2);
  });
});

describe('AuthController', () => {
  it.each([undefined, '0900000001', 'abc', 84900000001])('SĐT %s → 400, không gọi Supabase', async (phone) => {
    expect(await statusOf(() => ctrl.sendOtp({ phone }))).toBe(400);
    expect(auth.signInWithOtp).not.toHaveBeenCalled();
  });

  it.each([undefined, '12345', '12345a', 123456])('OTP %s → 400', async (otp) => {
    expect(await statusOf(() => ctrl.verify({ phone: '+84900000001', otp }))).toBe(400);
  });
});
