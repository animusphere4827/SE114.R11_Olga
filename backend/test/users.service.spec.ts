// R05 – Unit test UsersService (đăng ký lần đầu / lần sau)
import { UsersService } from '../src/users/users.service';
import { makeUser, statusOf } from './helpers';

const token = { uid: 'uid-new', phone: '84900000009', email: null };
const emailToken = { uid: 'uid-mail', phone: null, email: 'lan@example.com' };

function setup() {
  const tx = {
    user: { create: jest.fn().mockImplementation(({ data }) => ({ user_id: 9n, profile_image_url: null, ...data })) },
    restaurants: { create: jest.fn() },
  };
  const prisma = {
    user: { findUnique: jest.fn().mockResolvedValue(null), create: tx.user.create },
    $transaction: jest.fn().mockImplementation((fn: (t: typeof tx) => unknown) => fn(tx)),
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

  it.each([undefined, '', '12345', 'abc', 900000001])('tài khoản email, SĐT %s → 400', async (phoneNumber) => {
    const { svc } = setup();
    expect(await statusOf(svc.register(emailToken, null, { name: 'A', role: 'User', phoneNumber }))).toBe(400);
  });

  it('tài khoản email: lấy SĐT từ body, chấp nhận dạng +84', async () => {
    const { svc, tx } = setup();
    await svc.register(emailToken, null, { name: 'Lan', role: 'User', phoneNumber: '+84 912 345 678' });
    expect(tx.user.create).toHaveBeenCalledWith({
      data: { supabase_uid: 'uid-mail', phone_number: '0912345678', full_name: 'Lan', role: 'User' },
    });
  });

  it('token đã xác thực SĐT thì bỏ qua SĐT trong body', async () => {
    const { svc, tx } = setup();
    await svc.register(token, null, { name: 'Lan', role: 'User', phoneNumber: '0911111111' });
    expect(tx.user.create.mock.calls[0][0].data.phone_number).toBe('0900000009');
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
      data: { supabase_uid: 'uid-new', phone_number: '0900000009', full_name: 'Lan', role: 'User' },
    });
    expect(tx.restaurants.create).not.toHaveBeenCalled();
    expect(res).toEqual({ id: 9, phoneNumber: '0900000009', name: 'Lan', pfpUrl: null });
  });

  it('đăng ký Owner (chủ trọ RoomCy): chỉ tạo user, không tạo quán', async () => {
    const { svc, tx } = setup();
    await svc.register(token, null, { name: 'Binh', role: 'Owner' });
    expect(tx.user.create).toHaveBeenCalledWith({
      data: { supabase_uid: 'uid-new', phone_number: '0900000009', full_name: 'Binh', role: 'Owner' },
    });
    expect(tx.restaurants.create).not.toHaveBeenCalled();
  });
});

describe('UsersService ownedRestaurant', () => {
  it('ownedRestaurant: chưa có quán → 404, có quán → restaurantId', async () => {
    const { svc, prisma } = setup();
    prisma.restaurants.findUnique.mockResolvedValueOnce(null);
    expect(await statusOf(svc.ownedRestaurant(makeUser({ role: 'Owner' })))).toBe(404);
    prisma.restaurants.findUnique.mockResolvedValueOnce({ restaurant_id: 7n });
    await expect(svc.ownedRestaurant(makeUser({ role: 'Owner' }))).resolves.toEqual({ restaurantId: 7 });
  });
});
