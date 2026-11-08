// R14 – Unit test máy trạng thái đơn (ShippingInfoService)
jest.mock('../src/firebase/firebase.module', () => ({ FIREBASE_AUTH: 'FIREBASE_AUTH', FIREBASE_MESSAGING: 'FIREBASE_MESSAGING' }));
import { Prisma } from '../src/generated/prisma/client';
import { ShippingInfoService } from '../src/shippinginfo/shippinginfo.service';
import { makeUser, statusOf } from './helpers';

const BUYER = makeUser({ user_id: 1n });
const OWNER = makeUser({ user_id: 2n, role: 'Owner' });
const OTHER_OWNER = makeUser({ user_id: 3n, role: 'Owner' });
const ADMIN = makeUser({ user_id: 4n, role: 'Admin' });

type Status = 'Pending' | 'Approved' | 'Delivering' | 'Delivered' | 'Completed' | 'Cancelled';

function order(status: Status, over: Record<string, unknown> = {}) {
  return {
    shipping_info_id: 7n,
    user_id: 1n,
    status,
    payment_method: 'Cash',
    payments: { status: 'Pending' },
    restaurants: { owner_user_id: 2n },
    shipping_info_details: [{ food_item_id: 3n, quantity: 2 }],
    ...over,
  };
}

function setup(current: ReturnType<typeof order>, updatedCount = 1) {
  const tx = {
    shipping_info: { updateMany: jest.fn().mockResolvedValue({ count: updatedCount }) },
    order_status_history: { create: jest.fn() },
    food_items: { update: jest.fn() },
    payments: { updateMany: jest.fn() },
  };
  const prisma = {
    shipping_info: { findUnique: jest.fn().mockResolvedValue(current) },
    food_items: { findMany: jest.fn() },
    $transaction: jest.fn().mockImplementation((fn: (t: typeof tx) => unknown) => fn(tx)),
  };
  const notifications = { notify: jest.fn() };
  return { svc: new ShippingInfoService(prisma as never, notifications as never), prisma, tx, notifications };
}

describe('Chuyển trạng thái hợp lệ (4 bước)', () => {
  const steps: [string, Status, Status, typeof BUYER, 'approve' | 'deliver' | 'setDelivered' | 'setCompleted', bigint][] = [
    ['approve', 'Pending', 'Approved', OWNER, 'approve', 1n],
    ['deliver', 'Approved', 'Delivering', OWNER, 'deliver', 1n],
    ['setdelivered', 'Delivering', 'Delivered', OWNER, 'setDelivered', 1n],
    ['setcompleted', 'Delivered', 'Completed', BUYER, 'setCompleted', 2n],
  ];

  it.each(steps)('%s: %s → %s, ghi history, báo người còn lại', async (_n, from, to, actor, fn, notifyId) => {
    const { svc, tx, notifications } = setup(order(from));
    await svc[fn](actor, 7);
    expect(tx.shipping_info.updateMany).toHaveBeenCalledWith({
      where: { shipping_info_id: 7n, status: from },
      data: expect.objectContaining({ status: to }),
    });
    expect(tx.order_status_history.create).toHaveBeenCalledWith({
      data: { shipping_info_id: 7n, old_status: from, new_status: to, changed_by: actor.user_id },
    });
    expect(notifications.notify).toHaveBeenCalledWith(notifyId, 'Cập nhật đơn hàng', expect.stringContaining('#7'), {
      type: 'order_status',
      orderId: '7',
    });
  });

  it('Delivered ghi arrived_time', async () => {
    const { svc, tx } = setup(order('Delivering'));
    await svc.setDelivered(OWNER, 7);
    expect(tx.shipping_info.updateMany.mock.calls[0][0].data.arrived_time).toBeInstanceOf(Date);
  });

  it('Completed: cộng sold_amount và chốt thanh toán tiền mặt', async () => {
    const { svc, tx } = setup(order('Delivered'));
    await svc.setCompleted(BUYER, 7);
    expect(tx.food_items.update).toHaveBeenCalledWith({
      where: { food_item_id: 3n },
      data: { sold_amount: { increment: 2 } },
    });
    expect(tx.payments.updateMany).toHaveBeenCalledWith({
      where: { shipping_info_id: 7n, method: 'Cash', status: 'Pending' },
      data: { status: 'Succeeded', paid_at: expect.any(Date) },
    });
  });

  it('Admin được duyệt đơn của mọi quán', async () => {
    const { svc } = setup(order('Pending'));
    expect(await statusOf(svc.approve(ADMIN, 7))).toBe('ok');
  });
});

describe('Chuyển sai bước → 409 (TC20)', () => {
  it.each([
    ['deliver khi Pending', 'Pending', 'deliver'],
    ['approve khi Approved', 'Approved', 'approve'],
    ['setDelivered khi Approved', 'Approved', 'setDelivered'],
    ['approve khi Cancelled', 'Cancelled', 'approve'],
  ] as const)('%s', async (_n, from, fn) => {
    const { svc, tx, notifications } = setup(order(from as Status));
    expect(await statusOf(svc[fn](OWNER, 7))).toBe(409);
    expect(tx.shipping_info.updateMany).not.toHaveBeenCalled();
    expect(notifications.notify).not.toHaveBeenCalled();
  });

  it('setCompleted khi chưa Delivered → 409', async () => {
    const { svc } = setup(order('Delivering'));
    expect(await statusOf(svc.setCompleted(BUYER, 7))).toBe(409);
  });

  it('hai request cùng lúc: request thua (count=0) → 409, không ghi history', async () => {
    const { svc, tx } = setup(order('Pending'), 0);
    expect(await statusOf(svc.approve(OWNER, 7))).toBe(409);
    expect(tx.order_status_history.create).not.toHaveBeenCalled();
  });

  it('đơn ZaloPay chưa thanh toán không duyệt được (B13)', async () => {
    const { svc } = setup(order('Pending', { payment_method: 'ZaloPay', payments: { status: 'Pending' } }));
    expect(await statusOf(svc.approve(OWNER, 7))).toBe(409);
  });

  it('đơn ZaloPay đã thanh toán duyệt được', async () => {
    const { svc } = setup(order('Pending', { payment_method: 'ZaloPay', payments: { status: 'Succeeded' } }));
    expect(await statusOf(svc.approve(OWNER, 7))).toBe('ok');
  });
});

describe('Sai quyền → 403 (TC21)', () => {
  it('chủ quán khác duyệt đơn → 403', async () => {
    const { svc } = setup(order('Pending'));
    expect(await statusOf(svc.approve(OTHER_OWNER, 7))).toBe(403);
  });

  it('khách tự duyệt đơn của mình → 403', async () => {
    const { svc } = setup(order('Pending'));
    expect(await statusOf(svc.approve(BUYER, 7))).toBe(403);
  });

  it('chủ quán bấm "đã nhận hàng" thay khách → 403', async () => {
    const { svc } = setup(order('Delivered'));
    expect(await statusOf(svc.setCompleted(OWNER, 7))).toBe(403);
  });

  it('đơn không tồn tại → 404', async () => {
    const { svc, prisma } = setup(order('Pending'));
    prisma.shipping_info.findUnique.mockResolvedValue(null);
    expect(await statusOf(svc.approve(OWNER, 999))).toBe(404);
  });
});

describe('Đánh giá đơn (UC08)', () => {
  function rateSetup(status: Status, existed: unknown = null) {
    const s = setup(order(status));
    (s.prisma as Record<string, unknown>).ratings = {
      findUnique: jest.fn().mockResolvedValue(existed),
      create: jest.fn(),
    };
    return s;
  }

  it('đơn chưa Completed → 409', async () => {
    const { svc } = rateSetup('Delivered');
    expect(await statusOf(svc.rate(BUYER, 7, { star: 5 }))).toBe(409);
  });

  it('người khác đánh giá → 403', async () => {
    const { svc } = rateSetup('Completed');
    expect(await statusOf(svc.rate(OWNER, 7, { star: 5 }))).toBe(403);
  });

  it.each([0, 6, 4.5, 'abc'])('star=%p → 400', async (star) => {
    const { svc } = rateSetup('Completed');
    expect(await statusOf(svc.rate(BUYER, 7, { star }))).toBe(400);
  });

  it('đánh giá lần 2 → 409', async () => {
    const { svc } = rateSetup('Completed', { rating_id: 1n });
    expect(await statusOf(svc.rate(BUYER, 7, { star: 4 }))).toBe(409);
  });

  it('hợp lệ → lưu và báo chủ quán', async () => {
    const { svc, prisma, notifications } = rateSetup('Completed');
    await svc.rate(BUYER, 7, { star: 5, comment: 'Ngon' });
    expect((prisma as unknown as { ratings: { create: jest.Mock } }).ratings.create).toHaveBeenCalledWith({
      data: { shipping_info_id: 7n, user_id: 1n, star: 5, comment: 'Ngon' },
    });
    expect(notifications.notify).toHaveBeenCalledWith(2n, 'Đánh giá mới', expect.any(String), { type: 'rating', orderId: '7' });
  });
});

describe('Tạo đơn (UC05) – validate', () => {
  const body = {
    restaurantId: 1,
    paymentMethod: 'Cash',
    address: { name: 'KTX A', latitude: 10.87, longitude: 106.8 },
    shippingInfoDetails: [{ foodItemId: 3, amount: 2 }],
  };
  const food = (over = {}) => ({ food_item_id: 3n, name: 'Com', restaurant_id: 1n, available: true, price: new Prisma.Decimal(45000), ...over });

  it.each([
    ['thiếu restaurantId', { ...body, restaurantId: undefined }],
    ['không có món', { ...body, shippingInfoDetails: [] }],
    ['số lượng 0', { ...body, shippingInfoDetails: [{ foodItemId: 3, amount: 0 }] }],
    ['phương thức lạ', { ...body, paymentMethod: 'Bitcoin' }],
    ['chưa chọn địa chỉ (TC13)', { ...body, address: { name: '  ' } }],
  ])('%s → 400', async (_n, b) => {
    const { svc } = setup(order('Pending'));
    expect(await statusOf(svc.create(BUYER, b as never))).toBe(400);
  });

  it('món của quán khác → 400', async () => {
    const { svc, prisma } = setup(order('Pending'));
    prisma.food_items.findMany.mockResolvedValue([food({ restaurant_id: 9n })]);
    expect(await statusOf(svc.create(BUYER, body as never))).toBe(400);
  });

  it('món tạm hết → 400', async () => {
    const { svc, prisma } = setup(order('Pending'));
    prisma.food_items.findMany.mockResolvedValue([food({ available: false })]);
    expect(await statusOf(svc.create(BUYER, body as never))).toBe(400);
  });

  it('tổng tiền tính từ giá DB, gộp dòng trùng món', async () => {
    const { svc, prisma } = setup(order('Pending'));
    prisma.food_items.findMany.mockResolvedValue([food()]);
    const created = jest.fn().mockResolvedValue({ shipping_info_id: 11n, restaurants: { owner_user_id: 2n } });
    const tx = { shipping_info: { create: created }, payments: { create: jest.fn() }, order_status_history: { create: jest.fn() } };
    prisma.$transaction.mockImplementation((fn: (t: typeof tx) => unknown) => fn(tx));

    const res = await svc.create(BUYER, {
      ...body,
      shippingInfoDetails: [{ foodItemId: 3, amount: 1 }, { foodItemId: 3, amount: 2 }],
      totalPrice: 1, // client gửi giá giả → phải bị bỏ qua
    } as never);

    expect(res).toEqual({ id: 11 });
    const data = created.mock.calls[0][0].data;
    expect(String(data.total_price)).toBe('135000');
    expect(data.shipping_info_details.create[0]).toMatchObject({ quantity: 3 });
    expect(tx.payments.create.mock.calls[0][0].data).toMatchObject({ method: 'Cash', status: 'Pending' });
  });
});
