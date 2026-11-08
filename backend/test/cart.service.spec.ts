// R10 – Unit test CartService (giỏ nhiều nhà hàng, thêm/sửa/xoá)
import { CartService } from '../src/cart/cart.service';
import { foodRow, makeUser, statusOf } from './helpers';

const user = makeUser();

function setup() {
  const tx = { $queryRaw: jest.fn().mockResolvedValue([{ cart_id: 10n }]), $executeRaw: jest.fn() };
  const prisma = {
    $queryRaw: jest.fn(),
    $executeRaw: jest.fn(),
    $transaction: jest.fn().mockImplementation((fn: (t: typeof tx) => unknown) => fn(tx)),
    food_items: { findUnique: jest.fn().mockResolvedValue({ food_item_id: 3n, restaurant_id: 1n, available: true }) },
    carts: { deleteMany: jest.fn() },
  };
  return { svc: new CartService(prisma as never), prisma, tx };
}

describe('CartService.getAll – gom theo nhà hàng (TC11)', () => {
  it('2 quán → 2 giỏ, tổng tiền mỗi giỏ đúng và làm tròn', async () => {
    const { svc, prisma } = setup();
    prisma.$queryRaw
      .mockResolvedValueOnce([
        { restaurant_id: 1n, food_item_id: 3n, quantity: 2 },
        { restaurant_id: 1n, food_item_id: 4n, quantity: 1 },
        { restaurant_id: 2n, food_item_id: 5n, quantity: 3 },
      ])
      .mockResolvedValueOnce([
        foodRow({ food_item_id: 3n, price: '45000' }),
        foodRow({ food_item_id: 4n, price: '15000.5' }),
        foodRow({ food_item_id: 5n, price: '20000', restaurant_id: 2n, restaurant_name: 'Quan B' }),
      ]);

    const carts = await svc.getAll(user);
    expect(carts).toHaveLength(2);
    expect(carts[0]).toMatchObject({ restaurant: { id: 1 }, totalAmount: 105001 });
    expect(carts[0].orderDetails).toHaveLength(2);
    expect(carts[1]).toMatchObject({ restaurant: { id: 2, name: 'Quan B' }, totalAmount: 60000 });
  });

  it('giỏ trống → [] và không truy vấn món', async () => {
    const { svc, prisma } = setup();
    prisma.$queryRaw.mockResolvedValueOnce([]);
    await expect(svc.getAll(user)).resolves.toEqual([]);
    expect(prisma.$queryRaw).toHaveBeenCalledTimes(1);
  });

  it('giỏ của 1 quán trống → 404', async () => {
    const { svc, prisma } = setup();
    prisma.$queryRaw.mockResolvedValueOnce([]);
    expect(await statusOf(svc.getOne(user, 1))).toBe(404);
  });
});

describe('CartService.add', () => {
  it.each([
    [0, 1],
    [-1, 1],
    [1.5, 1],
    [3, -1],
  ])('foodItemId=%p amount=%p → 400', async (foodId, amount) => {
    const { svc } = setup();
    expect(await statusOf(svc.add(user, foodId, amount))).toBe(400);
  });

  it('món không tồn tại → 404', async () => {
    const { svc, prisma } = setup();
    prisma.food_items.findUnique.mockResolvedValue(null);
    expect(await statusOf(svc.add(user, 3, 1))).toBe(404);
  });

  it('món tạm hết → 400', async () => {
    const { svc, prisma } = setup();
    prisma.food_items.findUnique.mockResolvedValue({ food_item_id: 3n, restaurant_id: 1n, available: false });
    expect(await statusOf(svc.add(user, 3, 1))).toBe(400);
  });

  it('amount=0 → cộng thêm 1; amount>0 → đặt đúng số lượng', async () => {
    const { svc, tx } = setup();
    await svc.add(user, 3, 0);
    const vals0 = tx.$executeRaw.mock.calls[0].slice(1);
    expect(vals0).toEqual([10n, 3n, 1, true]);

    await svc.add(user, 3, 5);
    const vals5 = tx.$executeRaw.mock.calls[1].slice(1);
    expect(vals5).toEqual([10n, 3n, 5, false]);
  });

  it('giỏ được tạo theo quán của món (không theo client)', async () => {
    const { svc, tx, prisma } = setup();
    prisma.food_items.findUnique.mockResolvedValue({ food_item_id: 8n, restaurant_id: 2n, available: true });
    await svc.add(user, 8, 1);
    expect(tx.$queryRaw.mock.calls[0].slice(1)).toEqual([1n, 2n]);
  });
});

describe('CartService remove/clear', () => {
  it('thiếu id → 400', async () => {
    const { svc } = setup();
    expect(await statusOf(svc.removeItem(user, NaN))).toBe(400);
    expect(await statusOf(svc.clear(user, 0))).toBe(400);
  });

  it('xoá món rồi dọn giỏ rỗng (2 câu lệnh)', async () => {
    const { svc, prisma } = setup();
    await svc.removeItem(user, 3);
    expect(prisma.$executeRaw).toHaveBeenCalledTimes(2);
  });

  it('clear chỉ xoá giỏ của đúng user + quán', async () => {
    const { svc, prisma } = setup();
    await svc.clear(user, 2);
    expect(prisma.carts.deleteMany).toHaveBeenCalledWith({ where: { user_id: 1n, restaurant_id: 2n } });
  });
});
