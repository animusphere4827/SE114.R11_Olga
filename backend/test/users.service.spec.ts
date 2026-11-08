// R05 – Unit test UsersService (đăng ký lần đầu / lần sau, device token)
import type { DecodedIdToken } from 'firebase-admin/auth';
import { UsersService } from '../src/users/users.service';
import { makeUser, statusOf } from './helpers';

const token = { uid: 'uid-new', phone_number: '+84900000009' } as DecodedIdToken;

function setup() {
  const tx = {
    user: { create: jest.fn().mockImplementation(({ data }) => ({ user_id: 9n, profile_image_url: null, ...data })) },
    restaurants: { create: jest.fn() },
  };
  const prisma = {
    user: { findUnique: jest.fn().mockResolvedValue(null) },
    $transaction: jest.fn().mockImplementation((fn: (t: typeof tx) => unknown) => fn(tx)),
    device_tokens: { upsert: jest.fn(), deleteMany: jest.fn() },
    restaurants: { findUnique: jest.fn() },
  };
  return { svc: new UsersService(prisma as never), prisma, tx };
}

describe('UsersService.register', () => {
  it('đã có tài khoản → 409', async () => {
    const { svc } = setup();
    expect(await statusOf(svc.register(token, makeUser(), { name: 'A', role: 'User' }))).toBe(409);
  });

  it.each([
    ['thiếu tên', { role: 'User' }],
    ['tên toàn khoảng trắng', { name: '   ', role: 'User' }],
    ['role sai', { name: 'A', role: 'Admin' }],
  ])('%s → 400', async (_n, body) => {
    const { svc } = setup();
    expect(await statusOf(svc.register(token, null, body))).toBe(400);
  });

  it('token chưa xác thực SĐT → 400', async () => {
    const { svc } = setup();
    expect(await statusOf(svc.register({ uid: 'x' } as DecodedIdToken, null, { name: 'A', role: 'User' }))).toBe(400);
  });

  it('SĐT đã được đăng ký bởi người khác → 409 (TC03)', async () => {
    const { svc, prisma } = setup();
    prisma.user.findUnique.mockResolvedValue(makeUser());
    expect(await statusOf(svc.register(token, null, { name: 'A', role: 'User' }))).toBe(409);
  });

  it('đăng ký User: lưu SĐT dạng 0xxx, không tạo quán', async () => {
    const { svc, tx } = setup();
    const res = await svc.register(token, null, { name: '  Lan  ', role: 'User' });
    expect(tx.user.create).toHaveBeenCalledWith({
      data: { firebase_uid: 'uid-new', phone_number: '0900000009', full_name: 'Lan', role: 'User' },
    });
    expect(tx.restaurants.create).not.toHaveBeenCalled();
    expect(res).toEqual({ id: 9, phoneNumber: '0900000009', name: 'Lan', pfpUrl: null });
  });

  it('đăng ký Owner: tạo sẵn 1 quán trong cùng transaction', async () => {
    const { svc, tx } = setup();
    await svc.register(token, null, { name: 'Binh', role: 'Owner' });
    expect(tx.restaurants.create).toHaveBeenCalledWith({ data: { owner_user_id: 9n, name: 'Quán của Binh' } });
  });
});

describe('UsersService device token & ownedRestaurant', () => {
  it('thiếu deviceToken → 400', async () => {
    const { svc } = setup();
    expect(await statusOf(svc.addDeviceToken(makeUser(), ''))).toBe(400);
    expect(await statusOf(svc.removeDeviceToken(makeUser(), undefined))).toBe(400);
  });

  it('upsert token: máy đổi tài khoản thì chuyển token sang user mới', async () => {
    const { svc, prisma } = setup();
    await svc.addDeviceToken(makeUser({ user_id: 5n }), 'fcm-1');
    expect(prisma.device_tokens.upsert).toHaveBeenCalledWith({
      where: { device_token: 'fcm-1' },
      create: { device_token: 'fcm-1', user_id: 5n },
      update: { user_id: 5n },
    });
  });

  it('xoá token chỉ trong phạm vi user hiện tại', async () => {
    const { svc, prisma } = setup();
    await svc.removeDeviceToken(makeUser({ user_id: 5n }), 'fcm-1');
    expect(prisma.device_tokens.deleteMany).toHaveBeenCalledWith({ where: { device_token: 'fcm-1', user_id: 5n } });
  });

  it('ownedRestaurant: chưa có quán → 404, có quán → restaurantId', async () => {
    const { svc, prisma } = setup();
    prisma.restaurants.findUnique.mockResolvedValueOnce(null);
    expect(await statusOf(svc.ownedRestaurant(makeUser({ role: 'Owner' })))).toBe(404);
    prisma.restaurants.findUnique.mockResolvedValueOnce({ restaurant_id: 7n });
    await expect(svc.ownedRestaurant(makeUser({ role: 'Owner' }))).resolves.toEqual({ restaurantId: 7 });
  });
});
