// RoomCy – Unit test vòng đời lịch hẹn xem phòng (AppointmentsService)
import { AppointmentsService } from '../src/roomcy/appointments.service';
import { vnDateTime, vnDayRange } from '../src/roomcy/roomcy.util';
import { makeUser, statusOf } from './helpers';

const TENANT = makeUser({ user_id: 1n, full_name: 'Khach' });
const LANDLORD = makeUser({ user_id: 2n, role: 'Owner', full_name: 'Chu tro' });
const STRANGER = makeUser({ user_id: 3n });
const NOW = new Date('2026-12-23T03:00:00Z'); // 10:00 giờ VN
const H = 3600 * 1000;

function appt(status: string, over: Record<string, unknown> = {}) {
  return {
    appointment_id: 5n,
    user_id: 1n,
    room_id: 7n,
    status,
    note: '',
    party_size: 1,
    cancel_reason: null,
    meet_code: '0427',
    created_at: NOW,
    slot: { slot_id: 9n, start_time: new Date(NOW.getTime() + 5 * H), end_time: new Date(NOW.getTime() + 5.5 * H) },
    user: TENANT,
    rating: null,
    room: {
      room_id: 7n, title: 'Phong gac', price: 2500000, images: [],
      house: {
        house_id: 1n, owner_id: 2n, name: 'Nha A', address_detail: '12/3', street: 'Han Thuyen', ward: 'Linh Trung',
        district: 'Thu Duc', latitude: 10.87654, longitude: 106.80321, contact_phone: '0900000002', owner: LANDLORD,
      },
    },
    ...over,
  };
}

function setup(current: ReturnType<typeof appt> | null = appt('Pending'), updated = 1) {
  const tx = {
    appointments: {
      updateMany: jest.fn().mockResolvedValue({ count: updated }),
      create: jest.fn().mockResolvedValue({ appointment_id: 5n }),
    },
    appointment_status_history: { create: jest.fn() },
  };
  const prisma = {
    appointments: {
      findUnique: jest.fn().mockResolvedValue(current),
      findMany: jest.fn().mockResolvedValue([]),
      count: jest.fn().mockResolvedValue(0),
      updateMany: jest.fn().mockResolvedValue({ count: 1 }),
    },
    appointment_status_history: { findMany: jest.fn().mockResolvedValue([]) },
    viewing_slots: { findUnique: jest.fn(), createMany: jest.fn().mockResolvedValue({ count: 2 }), findMany: jest.fn().mockResolvedValue([]), delete: jest.fn() },
    rooms: { findUnique: jest.fn().mockResolvedValue({ room_id: 7n, house: { owner_id: 2n } }), count: jest.fn().mockResolvedValue(0) },
    room_ratings: { create: jest.fn() },
    $transaction: jest.fn().mockImplementation((fn: (t: typeof tx) => unknown) => fn(tx)),
  };
  const notifications = { notify: jest.fn() };
  return { svc: new AppointmentsService(prisma as never, notifications as never), prisma, tx, notifications };
}

function slot(over: Record<string, unknown> = {}, roomOver: Record<string, unknown> = {}) {
  return {
    slot_id: 9n,
    start_time: new Date(NOW.getTime() + 5 * H),
    end_time: new Date(NOW.getTime() + 5.5 * H),
    room: { room_id: 7n, title: 'Phong gac', is_listed: true, is_rented: false, max_people: 2, house: { owner_id: 2n }, ...roomOver },
    ...over,
  };
}

describe('Giờ Việt Nam', () => {
  it('vnDateTime đổi giờ VN sang UTC, sai định dạng → 400', async () => {
    expect(vnDateTime('2026-12-24', '09:30').toISOString()).toBe('2026-12-24T02:30:00.000Z');
    expect(await statusOf(() => vnDateTime('24/12/2026', '09:30'))).toBe(400);
    expect(await statusOf(() => vnDateTime('2026-02-30', '09:30'))).toBe(400);
  });

  it('vnDayRange lấy đúng ngày VN khi UTC còn là hôm trước', () => {
    const [from, to] = vnDayRange(new Date('2026-12-23T20:00:00Z')); // 03:00 ngày 24 giờ VN
    expect(from.toISOString()).toBe('2026-12-23T17:00:00.000Z');
    expect(to.toISOString()).toBe('2026-12-24T17:00:00.000Z');
  });
});

describe('UC09 đặt lịch', () => {
  it('đặt hợp lệ: tạo Pending, ghi lịch sử, mã 4 số, báo chủ trọ', async () => {
    const { svc, prisma, tx, notifications } = setup();
    prisma.viewing_slots.findUnique.mockResolvedValue(slot());
    await svc.book(TENANT, { slotId: 9, note: '', partySize: 1 }, NOW);
    const data = tx.appointments.create.mock.calls[0][0].data;
    expect(data).toMatchObject({ user_id: 1n, room_id: 7n, slot_id: 9n, status: 'Pending' });
    expect(data.meet_code).toMatch(/^\d{4}$/);
    expect(tx.appointment_status_history.create).toHaveBeenCalledWith({
      data: { appointment_id: 5n, old_status: null, new_status: 'Pending', changed_by: 1n },
    });
    expect(notifications.notify).toHaveBeenCalledWith(2n, 'Có lịch hẹn xem phòng mới', expect.stringContaining('15:00 23/12'));
  });

  it.each([
    ['khung giờ không tồn tại', null, {}, 404],
    ['phòng đã cho thuê', slot({}, { is_rented: true }), {}, 409],
    ['phòng đã hạ tin', slot({}, { is_listed: false }), {}, 409],
    ['đặt phòng của chính mình', slot({}, { house: { owner_id: 1n } }), {}, 400],
    ['chưa đủ 2 giờ trước giờ hẹn', slot({ start_time: new Date(NOW.getTime() + 1.5 * H) }), {}, 400],
    ['quá 14 ngày', slot({ start_time: new Date(NOW.getTime() + 15 * 24 * H) }), {}, 400],
  ])('%s → %s', async (_n, s, _o, code) => {
    const { svc, prisma } = setup();
    prisma.viewing_slots.findUnique.mockResolvedValue(s);
    expect(await statusOf(svc.book(TENANT, { slotId: 9, note: '', partySize: 1 }, NOW))).toBe(code);
  });

  it('đã có 3 lịch chờ, đã hẹn phòng này, hoặc khung giờ đã có người → 409', async () => {
    for (const counts of [[3, 0, 0], [0, 1, 0], [0, 0, 1]]) {
      const { svc, prisma } = setup();
      prisma.viewing_slots.findUnique.mockResolvedValue(slot());
      counts.forEach((c) => prisma.appointments.count.mockResolvedValueOnce(c));
      expect(await statusOf(svc.book(TENANT, { slotId: 9, note: '', partySize: 1 }, NOW))).toBe(409);
    }
  });

  it('hai khách đặt cùng lúc: DB báo trùng (P2002) → 409', async () => {
    const { svc, prisma, tx } = setup();
    prisma.viewing_slots.findUnique.mockResolvedValue(slot());
    tx.appointments.create.mockRejectedValue({ code: 'P2002' });
    expect(await statusOf(svc.book(TENANT, { slotId: 9, note: '', partySize: 1 }, NOW))).toBe(409);
  });
});

describe('UC17/UC18 chủ trọ xử lý lịch hẹn', () => {
  it('xác nhận: Pending → Confirmed, chỉ gửi mã gặp mặt cho khách', async () => {
    const { svc, tx, notifications } = setup(appt('Pending'));
    await svc.confirm(LANDLORD, 5);
    expect(tx.appointments.updateMany).toHaveBeenCalledWith({ where: { appointment_id: 5n, status: 'Pending' }, data: { status: 'Confirmed' } });
    expect(notifications.notify).toHaveBeenCalledTimes(1);
    expect(notifications.notify.mock.calls[0][0]).toBe(1n);
    expect(notifications.notify.mock.calls[0][2]).toContain('0427');
  });

  it('người ngoài hoặc khách không xác nhận được → 403', async () => {
    expect(await statusOf(setup().svc.confirm(STRANGER, 5))).toBe(403);
    expect(await statusOf(setup().svc.confirm(TENANT, 5))).toBe(403);
  });

  it('xác nhận lịch không còn Pending → 409; bị người khác cập nhật trước → 409', async () => {
    expect(await statusOf(setup(appt('Cancelled')).svc.confirm(LANDLORD, 5))).toBe(409);
    expect(await statusOf(setup(appt('Pending'), 0).svc.confirm(LANDLORD, 5))).toBe(409);
  });

  it('từ chối phải có lý do', async () => {
    expect(await statusOf(setup().svc.reject(LANDLORD, 5, '  '))).toBe(400);
    const { svc, tx } = setup();
    await svc.reject(LANDLORD, 5, 'Phòng đang sửa');
    expect(tx.appointments.updateMany.mock.calls[0][0].data).toEqual({ status: 'Rejected', cancel_reason: 'Phòng đang sửa' });
  });

  it('nhập mã: sai mã → 400, chưa tới giờ → 400, đúng → Completed', async () => {
    const early = appt('Confirmed');
    expect(await statusOf(setup(early).svc.complete(LANDLORD, 5, '0427', NOW))).toBe(400);
    const atTime = new Date(NOW.getTime() + 5 * H);
    expect(await statusOf(setup(appt('Confirmed')).svc.complete(LANDLORD, 5, '1111', atTime))).toBe(400);
    const { svc, tx } = setup(appt('Confirmed'));
    await svc.complete(LANDLORD, 5, '0427', atTime);
    expect(tx.appointments.updateMany.mock.calls[0][0].data).toEqual({ status: 'Completed' });
    expect(await statusOf(setup(appt('Pending')).svc.complete(LANDLORD, 5, '0427', atTime))).toBe(409);
  });

  it('báo khách không đến chỉ sau giờ hẹn 30 phút', async () => {
    const start = NOW.getTime() + 5 * H;
    expect(await statusOf(setup(appt('Confirmed')).svc.noShow(LANDLORD, 5, new Date(start + 10 * 60000)))).toBe(400);
    const { svc, tx } = setup(appt('Confirmed'));
    await svc.noShow(LANDLORD, 5, new Date(start + 31 * 60000));
    expect(tx.appointments.updateMany.mock.calls[0][0].data.status).toBe('NoShow');
  });
});

describe('UC10 hủy lịch', () => {
  it('khách hủy lịch đã xác nhận, không cần lý do', async () => {
    const { svc, tx, notifications } = setup(appt('Confirmed'));
    await svc.cancel(TENANT, 5, undefined, NOW);
    expect(tx.appointments.updateMany.mock.calls[0][0].data).toEqual({ status: 'Cancelled', cancel_reason: 'Khách hủy lịch' });
    expect(notifications.notify.mock.calls[0][0]).toBe(2n);
  });

  it('đã tới giờ hẹn → 409', async () => {
    expect(await statusOf(setup(appt('Confirmed')).svc.cancel(TENANT, 5, undefined, new Date(NOW.getTime() + 6 * H)))).toBe(409);
  });

  it('chủ trọ hủy: phải có lý do, lịch Pending thì dùng từ chối', async () => {
    expect(await statusOf(setup(appt('Confirmed')).svc.cancel(LANDLORD, 5, '', NOW))).toBe(400);
    expect(await statusOf(setup(appt('Pending')).svc.cancel(LANDLORD, 5, 'Bận', NOW))).toBe(400);
    const { svc, tx } = setup(appt('Confirmed'));
    await svc.cancel(LANDLORD, 5, 'Bận đột xuất', NOW);
    expect(tx.appointments.updateMany.mock.calls[0][0].data.status).toBe('Cancelled');
  });
});

describe('UC11 đánh giá', () => {
  it('chỉ khách của lịch đã hoàn tất, mỗi lịch một lần', async () => {
    expect(await statusOf(setup(appt('Confirmed')).svc.rate(TENANT, 5, { stars: 5, comment: '' }))).toBe(409);
    expect(await statusOf(setup(appt('Completed')).svc.rate(STRANGER, 5, { stars: 5, comment: '' }))).toBe(403);
    const dup = setup(appt('Completed'));
    dup.prisma.room_ratings.create.mockRejectedValue({ code: 'P2002' });
    expect(await statusOf(dup.svc.rate(TENANT, 5, { stars: 5, comment: '' }))).toBe(409);
    const ok = setup(appt('Completed'));
    await ok.svc.rate(TENANT, 5, { stars: 4, comment: 'Sạch' });
    expect(ok.prisma.room_ratings.create).toHaveBeenCalledWith({
      data: { appointment_id: 5n, room_id: 7n, user_id: 1n, stars: 4, comment: 'Sạch' },
    });
  });
});

describe('Ẩn địa chỉ trước khi xác nhận', () => {
  it('khách: lịch Pending không thấy số nhà, SĐT; Confirmed thì thấy', async () => {
    const pending = await setup(appt('Pending')).svc.detail(TENANT, 5);
    expect(pending.house.addressDetail).toBeNull();
    expect(pending.house.contactPhone).toBeNull();
    expect(pending.house.latitude).toBe(10.877);
    expect(pending.meetCode).toBe('0427');
    const confirmed = await setup(appt('Confirmed')).svc.detail(TENANT, 5);
    expect(confirmed.house.addressDetail).toBe('12/3');
    expect(confirmed.house.contactPhone).toBe('0900000002');
  });

  it('chủ trọ không thấy mã gặp mặt, thấy SĐT khách sau khi xác nhận', async () => {
    const pending = await setup(appt('Pending')).svc.detail(LANDLORD, 5);
    expect(pending.meetCode).toBeNull();
    expect(pending.tenant).toEqual({ name: 'Khach', phoneNumber: null });
    const confirmed = await setup(appt('Confirmed')).svc.detail(LANDLORD, 5);
    expect(confirmed.tenant?.phoneNumber).toBe('0900000001');
  });

  it('người ngoài xem lịch hẹn → 403', async () => {
    expect(await statusOf(setup().svc.detail(STRANGER, 5))).toBe(403);
  });
});

describe('UC19/UC20 việc tự động', () => {
  it('expire: Pending quá giờ và Confirmed quá 24 giờ đều thành Expired, báo cả hai bên', async () => {
    const { svc, prisma, tx, notifications } = setup();
    prisma.appointments.findMany.mockResolvedValue([appt('Pending'), appt('Confirmed', { appointment_id: 6n })]);
    expect(await svc.expire(NOW)).toBe(2);
    expect(tx.appointments.updateMany.mock.calls.map((c) => c[0].data.status)).toEqual(['Expired', 'Expired']);
    expect(tx.appointment_status_history.create.mock.calls[0][0].data.changed_by).toBeNull();
    expect(notifications.notify).toHaveBeenCalledTimes(4);
  });

  it('expire bỏ qua lịch vừa bị người khác cập nhật', async () => {
    const { svc, prisma } = setup(appt('Pending'), 0);
    prisma.appointments.findMany.mockResolvedValue([appt('Pending')]);
    expect(await svc.expire(NOW)).toBe(0);
  });

  it('remind: nhắc một lần, gửi mã cho khách', async () => {
    const { svc, prisma, notifications } = setup();
    prisma.appointments.findMany.mockResolvedValue([appt('Confirmed')]);
    expect(await svc.remind(NOW)).toBe(1);
    expect(prisma.appointments.updateMany).toHaveBeenCalledWith({ where: { appointment_id: 5n, reminded: false }, data: { reminded: true } });
    expect(notifications.notify.mock.calls[0][2]).toContain('0427');
    prisma.appointments.updateMany.mockResolvedValue({ count: 0 });
    expect(await svc.remind(NOW)).toBe(0);
  });
});

describe('UC16 khung giờ', () => {
  it('mở khung giờ quá khứ → 400; hợp lệ thì tạo, bỏ qua giờ trùng', async () => {
    const { svc, prisma } = setup();
    expect(await statusOf(svc.createSlots(LANDLORD, 7, { date: '2026-12-23', times: ['08:00'], durationMinutes: 30 }, NOW))).toBe(400);
    await svc.createSlots(LANDLORD, 7, { date: '2026-12-24', times: ['09:00', '09:00', '09:30'], durationMinutes: 30 }, NOW);
    const arg = prisma.viewing_slots.createMany.mock.calls[0][0];
    expect(arg.skipDuplicates).toBe(true);
    expect(arg.data).toHaveLength(2);
    expect(arg.data[0].start_time.toISOString()).toBe('2026-12-24T02:00:00.000Z');
    expect(arg.data[0].end_time.toISOString()).toBe('2026-12-24T02:30:00.000Z');
  });

  it('chủ trọ khác không mở được khung giờ → 403', async () => {
    const { svc } = setup();
    expect(await statusOf(svc.createSlots(STRANGER, 7, { date: '2026-12-24', times: ['09:00'], durationMinutes: 30 }, NOW))).toBe(403);
  });

  it('không xóa khung giờ đã có lịch hẹn', async () => {
    const { svc, prisma } = setup();
    prisma.viewing_slots.findUnique.mockResolvedValue({ slot_id: 9n, room: { house: { owner_id: 2n } }, _count: { appointments: 1 } });
    expect(await statusOf(svc.deleteSlot(LANDLORD, 9))).toBe(409);
    prisma.viewing_slots.findUnique.mockResolvedValue({ slot_id: 9n, room: { house: { owner_id: 2n } }, _count: { appointments: 0 } });
    await expect(svc.deleteSlot(LANDLORD, 9)).resolves.toEqual({ deleted: true });
  });
});

describe('UC15 phòng đã cho thuê', () => {
  it('hủy mọi lịch đang hoạt động của phòng với lý do', async () => {
    const { svc, prisma, tx } = setup();
    prisma.appointments.findMany.mockResolvedValue([appt('Pending'), appt('Confirmed', { appointment_id: 6n })]);
    expect(await svc.cancelActiveForRoom(7n, 2n, 'Phòng đã cho thuê')).toBe(2);
    expect(tx.appointments.updateMany.mock.calls[1][0]).toEqual({
      where: { appointment_id: 6n, status: 'Confirmed' },
      data: { status: 'Cancelled', cancel_reason: 'Phòng đã cho thuê' },
    });
  });
});
