// R05 – Unit test FirebaseAuthGuard & RolesGuard
// firebase-admin/auth kéo theo thư viện ESM (jose) mà Jest CJS không nạp được → thay module bằng token giả
jest.mock('../src/firebase/firebase.module', () => ({ FIREBASE_AUTH: 'FIREBASE_AUTH', FIREBASE_MESSAGING: 'FIREBASE_MESSAGING' }));
import { Reflector } from '@nestjs/core';
import { FirebaseAuthGuard } from '../src/auth/firebase-auth.guard';
import { RolesGuard } from '../src/auth/roles.guard';
import { normalizePhone } from '../src/auth/phone';
import { httpContext, makeUser, statusOf } from './helpers';

function setup(opts: { isPublic?: boolean; verify?: jest.Mock } = {}) {
  const reflector = { getAllAndOverride: jest.fn().mockReturnValue(opts.isPublic ?? false) } as unknown as Reflector;
  const auth = { verifyIdToken: opts.verify ?? jest.fn().mockResolvedValue({ uid: 'uid-1', phone_number: '+84900000001' }) };
  const prisma = {
    user: { findUnique: jest.fn().mockResolvedValue(null), update: jest.fn() },
  };
  const guard = new FirebaseAuthGuard(auth as never, reflector, prisma as never);
  return { guard, auth, prisma };
}

describe('FirebaseAuthGuard', () => {
  it('route @Public() cho qua mà không cần token', async () => {
    const { guard, auth } = setup({ isPublic: true });
    await expect(guard.canActivate(httpContext({ headers: {} }))).resolves.toBe(true);
    expect(auth.verifyIdToken).not.toHaveBeenCalled();
  });

  it.each([
    ['thiếu header', {}],
    ['sai scheme', { authorization: 'Basic abc' }],
    ['Bearer rỗng', { authorization: 'Bearer ' }],
  ])('%s → 401', async (_name, headers) => {
    const { guard } = setup();
    expect(await statusOf(guard.canActivate(httpContext({ headers })))).toBe(401);
  });

  it('token sai / hết hạn → 401', async () => {
    const verify = jest.fn().mockRejectedValue({ code: 'auth/id-token-expired' });
    const { guard } = setup({ verify });
    expect(await statusOf(guard.canActivate(httpContext({ headers: { authorization: 'Bearer x' } })))).toBe(401);
  });

  it.each(['app/network-error', 'app/network-timeout', 'auth/internal-error'])(
    'Firebase lỗi mạng (%s) → 503, không đăng xuất người dùng',
    async (code) => {
      const verify = jest.fn().mockRejectedValue({ code });
      const { guard } = setup({ verify });
      expect(await statusOf(guard.canActivate(httpContext({ headers: { authorization: 'Bearer x' } })))).toBe(503);
    },
  );

  it('kiểm tra token với checkRevoked = true', async () => {
    const { guard, auth } = setup();
    await guard.canActivate(httpContext({ headers: { authorization: 'Bearer tok' } }));
    expect(auth.verifyIdToken).toHaveBeenCalledWith('tok', true);
  });

  it('tìm thấy user theo firebase_uid → gắn vào req.dbUser', async () => {
    const { guard, prisma } = setup();
    const user = makeUser();
    prisma.user.findUnique.mockResolvedValueOnce(user);
    const req: Record<string, unknown> = { headers: { authorization: 'Bearer tok' } };
    await guard.canActivate(httpContext(req));
    expect(req.dbUser).toBe(user);
    expect(prisma.user.update).not.toHaveBeenCalled();
  });

  it('lần đầu đăng nhập: liên kết uid với tài khoản cũ cùng SĐT', async () => {
    const { guard, prisma } = setup();
    const old = makeUser({ firebase_uid: null });
    prisma.user.findUnique.mockResolvedValueOnce(null).mockResolvedValueOnce(old);
    prisma.user.update.mockResolvedValue({ ...old, firebase_uid: 'uid-1' });
    const req: Record<string, unknown> = { headers: { authorization: 'Bearer tok' } };
    await guard.canActivate(httpContext(req));
    expect(prisma.user.findUnique).toHaveBeenLastCalledWith({ where: { phone_number: '0900000001' } });
    expect(prisma.user.update).toHaveBeenCalledWith({ where: { user_id: 1n }, data: { firebase_uid: 'uid-1' } });
    expect((req.dbUser as { firebase_uid: string }).firebase_uid).toBe('uid-1');
  });

  it('SĐT đã gắn với uid khác → không chiếm tài khoản (dbUser = null)', async () => {
    const { guard, prisma } = setup();
    prisma.user.findUnique.mockResolvedValueOnce(null).mockResolvedValueOnce(makeUser({ firebase_uid: 'uid-khac' }));
    const req: Record<string, unknown> = { headers: { authorization: 'Bearer tok' } };
    await guard.canActivate(httpContext(req));
    expect(req.dbUser).toBeNull();
    expect(prisma.user.update).not.toHaveBeenCalled();
  });

  it('token không có số điện thoại và chưa đăng ký → dbUser = null', async () => {
    const verify = jest.fn().mockResolvedValue({ uid: 'uid-9' });
    const { guard } = setup({ verify });
    const req: Record<string, unknown> = { headers: { authorization: 'Bearer tok' } };
    await expect(guard.canActivate(httpContext(req))).resolves.toBe(true);
    expect(req.dbUser).toBeNull();
  });
});

describe('RolesGuard', () => {
  const guardWith = (roles: string[] | undefined) =>
    new RolesGuard({ getAllAndOverride: jest.fn().mockReturnValue(roles) } as unknown as Reflector);

  it('route không gắn @Roles → cho qua', () => {
    expect(guardWith(undefined).canActivate(httpContext({ dbUser: null }))).toBe(true);
  });

  it('chưa đăng ký (dbUser null) → 403', async () => {
    expect(await statusOf(() => guardWith(['Owner']).canActivate(httpContext({ dbUser: null })))).toBe(403);
  });

  it('User gọi route Owner → 403', async () => {
    expect(await statusOf(() => guardWith(['Owner']).canActivate(httpContext({ dbUser: makeUser() })))).toBe(403);
  });

  it('Owner gọi route Owner/Admin → cho qua', () => {
    const owner = makeUser({ role: 'Owner' });
    expect(guardWith(['Owner', 'Admin']).canActivate(httpContext({ dbUser: owner }))).toBe(true);
  });
});

describe('normalizePhone', () => {
  it.each([
    ['+84900000001', '0900000001'],
    ['+84 900 000 001', '0900000001'],
    ['0900000001', '0900000001'],
    [undefined, null],
    ['', null],
  ])('%s → %s', (input, out) => {
    expect(normalizePhone(input as string | undefined)).toBe(out);
  });
});
