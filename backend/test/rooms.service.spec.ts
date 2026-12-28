// RoomCy – Unit test tìm phòng, chi tiết phòng, phòng đã cho thuê (RoomsService)
import { RoomsService } from '../src/roomcy/rooms.service';
import { distanceKm } from '../src/roomcy/roomcy.util';
import { makeUser, statusOf } from './helpers';

const TENANT = makeUser({ user_id: 1n });
const LANDLORD = makeUser({ user_id: 2n, role: 'Owner' });

function room(id: bigint, lat: number, lng: number, over: Record<string, unknown> = {}) {
  return {
    room_id: id, house_id: 1n, title: `Phong ${id}`, price: 2000000, area: 20, is_listed: true, is_rented: false,
    created_at: new Date('2026-12-01T00:00:00Z'), description: '', electricity_price: 3500, water_price: 100000,
    max_people: 2, amenities: 'May lanh, WC rieng,', room_type: { room_type_id: 1n, name: 'Phong don' }, images: [],
    house: {
      house_id: 1n, owner_id: 2n, name: 'Nha A', address_detail: '12/3', street: 'Han Thuyen', ward: 'Linh Trung',
      district: 'Thu Duc', latitude: lat, longitude: lng, contact_phone: '0900000002', owner: LANDLORD,
    },
    ...over,
  };
}

function setup() {
  const prisma = {
    rooms: { findMany: jest.fn().mockResolvedValue([]), findUnique: jest.fn(), update: jest.fn(), delete: jest.fn(), count: jest.fn().mockResolvedValue(1) },
    room_ratings: { groupBy: jest.fn().mockResolvedValue([]), aggregate: jest.fn().mockResolvedValue({ _avg: { stars: 4.25 }, _count: 4 }) },
    appointments: { count: jest.fn().mockResolvedValue(0) },
    favorites: { count: jest.fn().mockResolvedValue(0) },
    user: { findUnique: jest.fn().mockResolvedValue({ ...LANDLORD, createdAt: new Date('2026-01-01T00:00:00Z') }) },
  };
  const appointments = { openSlots: jest.fn().mockResolvedValue([]), cancelActiveForRoom: jest.fn().mockResolvedValue(2) };
  return { svc: new RoomsService(prisma as never, appointments as never), prisma, appointments };
}

describe('UC04/UC05 tìm phòng', () => {
  it('chỉ lấy phòng đang hiển thị, còn trống, lọc giá và quận', async () => {
    const { svc, prisma } = setup();
    await svc.search({ minPrice: '1000000', maxPrice: '3000000', district: 'Thu Duc' });
    const where = prisma.rooms.findMany.mock.calls[0][0].where;
    expect(where).toMatchObject({ is_listed: true, is_rented: false, price: { gte: 1000000, lte: 3000000 } });
    expect(where.house.district).toEqual({ contains: 'Thu Duc', mode: 'insensitive' });
  });

  it('có lat/lng: sắp xếp theo khoảng cách và lọc bán kính', async () => {
    const { svc, prisma } = setup();
    prisma.rooms.findMany.mockResolvedValue([room(1n, 10.9, 106.9), room(2n, 10.871, 106.801), room(3n, 11.5, 107.5)]);
    const res = await svc.search({ lat: '10.87', lng: '106.8', radiusKm: '20' });
    expect(res.items.map((r) => r.id)).toEqual([2, 1]);
    expect(res.totalCount).toBe(2);
    expect(res.items[0].distanceKm).toBeLessThan(1);
  });

  it('sort=distance thiếu tọa độ, hoặc sort sai → 400', async () => {
    const { svc } = setup();
    expect(await statusOf(svc.search({ sort: 'distance' }))).toBe(400);
    expect(await statusOf(svc.search({ sort: 'rating' }))).toBe(400);
  });

  it('distanceKm ~ 1 độ vĩ ≈ 111 km', () => {
    expect(Math.round(distanceKm(10, 106, 11, 106))).toBe(111);
  });
});

describe('UC06/UC07 chi tiết phòng', () => {
  it('khách chưa có lịch xác nhận: ẩn số nhà, SĐT, vị trí gần đúng; có uy tín chủ trọ', async () => {
    const { svc, prisma } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87654, 106.80321));
    prisma.appointments.count.mockResolvedValueOnce(0).mockResolvedValueOnce(5);
    const d = await svc.detail(TENANT, 1);
    expect(d.house.addressDetail).toBeNull();
    expect(d.house.contactPhone).toBeNull();
    expect(d.house.latitude).toBe(10.877);
    expect(d.amenities).toEqual(['May lanh', 'WC rieng']);
    expect(d.landlord).toMatchObject({ id: 2, completedViewings: 5, ratingAvg: 4.3, ratingCount: 4 });
  });

  it('khách có lịch đã xác nhận, hoặc chính chủ trọ: thấy địa chỉ đầy đủ', async () => {
    const a = setup();
    a.prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87654, 106.80321));
    a.prisma.appointments.count.mockResolvedValue(1);
    expect((await a.svc.detail(TENANT, 1)).house.addressDetail).toBe('12/3');
    const b = setup();
    b.prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87654, 106.80321));
    const d = await b.svc.detail(LANDLORD, 1);
    expect(d.house.contactPhone).toBe('0900000002');
    expect(d.isMine).toBe(true);
  });

  it('phòng đã hạ tin: khách không xem được (404), chủ trọ vẫn xem được', async () => {
    const { svc, prisma } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87, 106.8, { is_listed: false }));
    expect(await statusOf(svc.detail(TENANT, 1))).toBe(404);
    await expect(svc.detail(LANDLORD, 1)).resolves.toMatchObject({ isListed: false });
  });
});

describe('UC15 hạ tin / đã cho thuê', () => {
  it('đánh dấu đã cho thuê thì hủy lịch đang hoạt động', async () => {
    const { svc, prisma, appointments } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87, 106.8));
    const res = await svc.setRented(LANDLORD, 1, true);
    expect(prisma.rooms.update).toHaveBeenCalledWith({ where: { room_id: 1n }, data: { is_rented: true } });
    expect(appointments.cancelActiveForRoom).toHaveBeenCalledWith(1n, 2n, 'Phòng đã cho thuê');
    expect(res.cancelledAppointments).toBe(2);
  });

  it('trống lại thì không hủy gì; chủ trọ khác → 403', async () => {
    const { svc, prisma, appointments } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87, 106.8));
    await svc.setRented(LANDLORD, 1, false);
    expect(appointments.cancelActiveForRoom).not.toHaveBeenCalled();
    expect(await statusOf(svc.setListed(TENANT, 1, false))).toBe(403);
  });
});

describe('UC15 xóa phòng', () => {
  it('phòng chưa có lịch hẹn thì xóa hẳn', async () => {
    const { svc, prisma } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87, 106.8));
    prisma.appointments.count.mockResolvedValue(0);
    expect(await svc.deleteRoom(LANDLORD, 1)).toEqual({ id: 1, deleted: true });
    expect(prisma.appointments.count).toHaveBeenCalledWith({ where: { room_id: 1n } });
    expect(prisma.rooms.delete).toHaveBeenCalledWith({ where: { room_id: 1n } });
  });

  it('phòng đã có lịch hẹn → 409, không xóa', async () => {
    const { svc, prisma } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87, 106.8));
    prisma.appointments.count.mockResolvedValue(3);
    expect(await statusOf(svc.deleteRoom(LANDLORD, 1))).toBe(409);
    expect(prisma.rooms.delete).not.toHaveBeenCalled();
  });

  it('không phải chủ phòng → 403; phòng không tồn tại → 404', async () => {
    const { svc, prisma } = setup();
    prisma.rooms.findUnique.mockResolvedValue(room(1n, 10.87, 106.8));
    expect(await statusOf(svc.deleteRoom(TENANT, 1))).toBe(403);
    prisma.rooms.findUnique.mockResolvedValue(null);
    expect(await statusOf(svc.deleteRoom(LANDLORD, 9))).toBe(404);
    expect(prisma.rooms.delete).not.toHaveBeenCalled();
  });
});
