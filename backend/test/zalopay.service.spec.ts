// R17 (phần tự động hoá được) – Unit test ZaloPayService: tạo giao dịch + callback (TC14, TC16)
jest.mock('../src/firebase/firebase.module', () => ({ FIREBASE_AUTH: 'FIREBASE_AUTH', FIREBASE_MESSAGING: 'FIREBASE_MESSAGING' }));
import { createHmac } from 'node:crypto';
import { ZaloPayService } from '../src/payments/zalopay.service';
import { makeUser, statusOf } from './helpers';

const KEY1 = 'key1-test';
const KEY2 = 'key2-test';
const config = {
  get: (k: string) =>
    ({
      ZALOPAY_APP_ID: 2553,
      ZALOPAY_KEY1: KEY1,
      ZALOPAY_KEY2: KEY2,
      ZALOPAY_ENDPOINT: 'https://sb-openapi.zalopay.vn/v2',
      ZALOPAY_CALLBACK_URL: 'https://api.test/api/payments/zalopay/callback',
    })[k],
};
const mac = (key: string, data: string) => createHmac('sha256', key).update(data).digest('hex');

function setup() {
  const prisma = {
    shipping_info: { findUnique: jest.fn() },
    payments: { update: jest.fn(), findFirst: jest.fn() },
  };
  const notifications = { notify: jest.fn() };
  return { svc: new ZaloPayService(prisma as never, config as never, notifications as never), prisma, notifications };
}

const buyer = makeUser({ user_id: 1n });
const zpOrder = (over: Record<string, unknown> = {}) => ({
  shipping_info_id: 7n,
  user_id: 1n,
  payment_method: 'ZaloPay',
  status: 'Pending',
  total_price: '90000',
  payments: { status: 'Pending' },
  shipping_info_details: [{ food_item_id: 3n, food_name_snapshot: 'Com', quantity: 2 }],
  ...over,
});

describe('ZaloPayService.createOrder – điều kiện', () => {
  it.each([
    ['đơn không tồn tại', null, 404],
    ['đơn của người khác', zpOrder({ user_id: 99n }), 403],
    ['đơn tiền mặt', zpOrder({ payment_method: 'Cash' }), 400],
    ['đơn đã huỷ', zpOrder({ status: 'Cancelled' }), 409],
    ['đơn đã thanh toán', zpOrder({ payments: { status: 'Succeeded' } }), 409],
  ])('%s → %d', async (_n, o, code) => {
    const { svc, prisma } = setup();
    prisma.shipping_info.findUnique.mockResolvedValue(o);
    expect(await statusOf(svc.createOrder(buyer, 7))).toBe(code);
  });

  it('ký MAC bằng key1 theo đúng thứ tự, số tiền lấy từ DB, lưu app_trans_id', async () => {
    const { svc, prisma } = setup();
    prisma.shipping_info.findUnique.mockResolvedValue(zpOrder());
    const fetchMock = jest.fn().mockResolvedValue({ ok: true, json: async () => ({ return_code: 1, zp_trans_token: 'tok', order_url: 'u' }) });
    const realFetch = global.fetch;
    global.fetch = fetchMock as never;
    try {
      const res = await svc.createOrder(buyer, 7);
      const form = fetchMock.mock.calls[0][1].body as URLSearchParams;
      expect(form.get('amount')).toBe('90000');
      expect(form.get('callback_url')).toBe('https://api.test/api/payments/zalopay/callback');
      const expected = mac(KEY1, [2553, form.get('app_trans_id'), form.get('app_user'), 90000, form.get('app_time'), form.get('embed_data'), form.get('item')].join('|'));
      expect(form.get('mac')).toBe(expected);
      expect(form.get('app_trans_id')).toMatch(/^\d{6}_7_\d+$/);
      expect(prisma.payments.update).toHaveBeenCalledWith({
        where: { shipping_info_id: 7n },
        data: { provider_transaction_id: form.get('app_trans_id') },
      });
      expect(res).toMatchObject({ shippingInfoId: 7, amount: 90000, zpTransToken: 'tok' });
    } finally {
      global.fetch = realFetch;
    }
  });

  it.each([
    ['mất mạng / timeout', () => Promise.reject(new Error('aborted'))],
    ['HTTP 500 trả HTML', () => Promise.resolve({ ok: false, status: 500, json: async () => { throw new Error('html'); } })],
  ])('ZaloPay %s → 502 thay vì 500', async (_n, impl) => {
    const { svc, prisma } = setup();
    prisma.shipping_info.findUnique.mockResolvedValue(zpOrder());
    const realFetch = global.fetch;
    global.fetch = jest.fn().mockImplementation(impl) as never;
    try {
      expect(await statusOf(svc.createOrder(buyer, 7))).toBe(502);
    } finally {
      global.fetch = realFetch;
    }
  });

  it('ZaloPay từ chối → 502', async () => {
    const { svc, prisma } = setup();
    prisma.shipping_info.findUnique.mockResolvedValue(zpOrder());
    const realFetch = global.fetch;
    global.fetch = jest.fn().mockResolvedValue({ ok: true, json: async () => ({ return_code: 2, return_message: 'fail' }) }) as never;
    try {
      expect(await statusOf(svc.createOrder(buyer, 7))).toBe(502);
      expect(prisma.payments.update).not.toHaveBeenCalled();
    } finally {
      global.fetch = realFetch;
    }
  });
});

describe('ZaloPayService.handleCallback', () => {
  const data = JSON.stringify({ app_trans_id: '261109_7_1', amount: 90000 });
  const payment = (status = 'Pending', amount = '90000') => ({
    payment_id: 5n, status, amount, shipping_info_id: 7n, shipping_info: { user_id: 1n },
  });

  it.each([
    ['thiếu data', { mac: 'x' }],
    ['MAC sai', { data, mac: 'sai' }],
    ['MAC ký bằng key1 thay vì key2', { data, mac: mac(KEY1, data) }],
  ])('%s → return_code -1, không ghi DB', async (_n, body) => {
    const { svc, prisma } = setup();
    await expect(svc.handleCallback(body)).resolves.toEqual({ return_code: -1, return_message: 'mac not equal' });
    expect(prisma.payments.findFirst).not.toHaveBeenCalled();
  });

  it('thanh toán thành công → Succeeded + báo khách (TC14)', async () => {
    const { svc, prisma, notifications } = setup();
    prisma.payments.findFirst.mockResolvedValue(payment());
    await expect(svc.handleCallback({ data, mac: mac(KEY2, data) })).resolves.toEqual({ return_code: 1, return_message: 'success' });
    expect(prisma.payments.update).toHaveBeenCalledWith({
      where: { payment_id: 5n },
      data: { status: 'Succeeded', paid_at: expect.any(Date) },
    });
    expect(notifications.notify).toHaveBeenCalledWith(1n, 'Thanh toán thành công', expect.any(String), { type: 'payment', orderId: '7' });
  });

  it('callback gọi lại lần 2 → vẫn success, không cập nhật/báo trùng (TC16)', async () => {
    const { svc, prisma, notifications } = setup();
    prisma.payments.findFirst.mockResolvedValue(payment('Succeeded'));
    await expect(svc.handleCallback({ data, mac: mac(KEY2, data) })).resolves.toMatchObject({ return_code: 1 });
    expect(prisma.payments.update).not.toHaveBeenCalled();
    expect(notifications.notify).not.toHaveBeenCalled();
  });

  it('số tiền không khớp → return_code 2, không đánh dấu đã trả', async () => {
    const { svc, prisma } = setup();
    prisma.payments.findFirst.mockResolvedValue(payment('Pending', '50000'));
    await expect(svc.handleCallback({ data, mac: mac(KEY2, data) })).resolves.toMatchObject({ return_code: 2 });
    expect(prisma.payments.update).not.toHaveBeenCalled();
  });

  it('không tìm thấy giao dịch → return_code 0', async () => {
    const { svc, prisma } = setup();
    prisma.payments.findFirst.mockResolvedValue(null);
    await expect(svc.handleCallback({ data, mac: mac(KEY2, data) })).resolves.toMatchObject({ return_code: 0 });
  });

  it('lỗi DB → return_code 0 để ZaloPay gọi lại', async () => {
    const { svc, prisma } = setup();
    prisma.payments.findFirst.mockRejectedValue(new Error('db down'));
    await expect(svc.handleCallback({ data, mac: mac(KEY2, data) })).resolves.toMatchObject({ return_code: 0 });
  });
});
