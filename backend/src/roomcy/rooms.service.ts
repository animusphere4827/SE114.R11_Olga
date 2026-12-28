import { BadRequestException, ConflictException, ForbiddenException, Injectable, NotFoundException } from '@nestjs/common';
import type { User } from '../generated/prisma/client';
import { qInt, toLocalDateTime, toNum } from '../common/serialize';
import { PrismaService } from '../prisma/prisma.service';
import { AppointmentsService } from './appointments.service';
import { approx, distanceKm } from './roomcy.util';
import type { z } from 'zod';
import type { HouseSchema, RoomSchema, RoomUpdateSchema } from './roomcy.dto';

type HouseBody = z.infer<typeof HouseSchema>;
type RoomBody = z.infer<typeof RoomSchema>;
type RoomUpdate = z.infer<typeof RoomUpdateSchema>;

const CARD_INCLUDE = {
  house: true,
  room_type: true,
  images: { orderBy: { position: 'asc' as const }, take: 1 },
} as const;

type CardRow = {
  room_id: bigint;
  house_id: bigint;
  title: string;
  price: number;
  area: number;
  is_listed: boolean;
  is_rented: boolean;
  created_at: Date;
  room_type: { room_type_id: bigint; name: string };
  images: { url: string }[];
  house: { house_id: bigint; owner_id: bigint; name: string; street: string; ward: string; district: string; latitude: number; longitude: number };
};

const MAX_CANDIDATES = 500;

@Injectable()
export class RoomsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly appointments: AppointmentsService,
  ) { }

  async roomTypes() {
    const rows = await this.prisma.room_types.findMany({ orderBy: { room_type_id: 'asc' } });
    return rows.map((t) => ({ id: toNum(t.room_type_id), name: t.name }));
  }

  // ------------------------------------------------------------------ tìm phòng (UC04, UC05)

  /**
   * Chỉ phòng đang hiển thị và còn trống. Có lat/lng thì tính khoảng cách; sort = new | price | distance.
   */
  async search(q: Record<string, string | undefined>) {
    const page = Math.max(0, qInt(q.pageNumber, 0));
    const size = Math.min(50, Math.max(1, qInt(q.pageSize, 20)));
    const lat = q.lat !== undefined ? Number(q.lat) : NaN;
    const lng = q.lng !== undefined ? Number(q.lng) : NaN;
    const hasPoint = Number.isFinite(lat) && Number.isFinite(lng);
    const sort = q.sort ?? (hasPoint ? 'distance' : 'new');
    if (!['new', 'price', 'distance'].includes(sort)) throw new BadRequestException('sort phải là new, price hoặc distance');
    if (sort === 'distance' && !hasPoint) throw new BadRequestException('Sắp xếp theo khoảng cách cần lat và lng');

    const num = (v?: string) => (v !== undefined && v !== '' && Number.isFinite(Number(v)) ? Number(v) : undefined);
    const keyword = q.q?.trim();
    const rows = await this.prisma.rooms.findMany({
      where: {
        is_listed: true,
        is_rented: false,
        price: { gte: num(q.minPrice), lte: num(q.maxPrice) },
        area: { gte: num(q.minArea), lte: num(q.maxArea) },
        ...(num(q.roomTypeId) ? { room_type_id: BigInt(num(q.roomTypeId)!) } : {}),
        house: {
          ...(q.district?.trim() ? { district: { contains: q.district.trim(), mode: 'insensitive' as const } } : {}),
          ...(q.ward?.trim() ? { ward: { contains: q.ward.trim(), mode: 'insensitive' as const } } : {}),
        },
        ...(keyword
          ? {
            OR: [
              { title: { contains: keyword, mode: 'insensitive' as const } },
              { amenities: { contains: keyword, mode: 'insensitive' as const } },
              { house: { street: { contains: keyword, mode: 'insensitive' as const } } },
              { house: { name: { contains: keyword, mode: 'insensitive' as const } } },
            ],
          }
          : {}),
      },
      include: CARD_INCLUDE,
      orderBy: sort === 'price' ? { price: 'asc' } : { created_at: 'desc' },
      take: MAX_CANDIDATES,
    });

    const maxKm = num(q.radiusKm);
    let cards = rows.map((r) => ({
      row: r as CardRow,
      km: hasPoint ? distanceKm(lat, lng, r.house.latitude, r.house.longitude) : null,
    }));
    if (hasPoint && maxKm) cards = cards.filter((c) => c.km! <= maxKm);
    if (sort === 'distance') cards.sort((a, b) => a.km! - b.km!);
    const slice = cards.slice(page * size, page * size + size);
    const ratings = await this.ratingSummary(slice.map((c) => c.row.room_id));
    return {
      totalCount: cards.length,
      items: slice.map((c) => this.toCard(c.row, ratings, c.km)),
    };
  }

  /** UC06: chi tiết phòng. Số nhà và SĐT chỉ hiện cho chủ trọ hoặc khách có lịch đã xác nhận. */
  async detail(viewer: User | null, id: number, now = new Date()) {
    const r = await this.prisma.rooms.findUnique({
      where: { room_id: BigInt(id) },
      include: { house: { include: { owner: true } }, room_type: true, images: { orderBy: { position: 'asc' } } },
    });
    if (!r) throw new NotFoundException('Không tìm thấy phòng');
    const isOwner = viewer?.user_id === r.house.owner_id;
    if (!isOwner && !r.is_listed) throw new NotFoundException('Phòng đã ngừng hiển thị');

    const [ratings, landlord, confirmed, fav, slots] = await Promise.all([
      this.ratingSummary([r.room_id]),
      this.reputation(r.house.owner_id),
      viewer && !isOwner
        ? this.prisma.appointments.count({ where: { user_id: viewer.user_id, room_id: r.room_id, status: { in: ['Confirmed', 'Completed'] } } })
        : 0,
      viewer ? this.prisma.favorites.count({ where: { user_id: viewer.user_id, room_id: r.room_id } }) : 0,
      r.is_rented ? [] : this.appointments.openSlots(r.room_id, now),
    ]);
    const reveal = isOwner || confirmed > 0;
    const h = r.house;
    return {
      ...this.toCard(r as CardRow, ratings, null),
      description: r.description,
      electricityPrice: r.electricity_price,
      waterPrice: r.water_price,
      maxPeople: r.max_people,
      amenities: splitAmenities(r.amenities),
      images: r.images.map((i) => i.url),
      house: {
        id: toNum(h.house_id),
        name: h.name,
        street: h.street,
        ward: h.ward,
        district: h.district,
        latitude: reveal ? h.latitude : approx(h.latitude),
        longitude: reveal ? h.longitude : approx(h.longitude),
        addressDetail: reveal ? h.address_detail : null,
        contactPhone: reveal ? h.contact_phone : null,
      },
      landlord,
      isFavorite: fav > 0,
      isMine: isOwner,
      openSlots: slots,
    };
  }

  async ratings(id: number) {
    const rows = await this.prisma.room_ratings.findMany({
      where: { room_id: BigInt(id) },
      include: { user: true },
      orderBy: { created_at: 'desc' },
      take: 100,
    });
    return rows.map((x) => ({ stars: x.stars, comment: x.comment, userName: x.user.full_name, createdAt: toLocalDateTime(x.created_at) }));
  }

  /** UC07: uy tín chủ trọ chỉ tính buổi xem đã hoàn tất và đánh giá của người đã xem. */
  async reputation(ownerId: bigint | number) {
    const id = BigInt(ownerId);
    const owner = await this.prisma.user.findUnique({ where: { user_id: id } });
    if (!owner) throw new NotFoundException('Không tìm thấy chủ trọ');
    const [completed, agg, roomCount] = await Promise.all([
      this.prisma.appointments.count({ where: { status: 'Completed', room: { house: { owner_id: id } } } }),
      this.prisma.room_ratings.aggregate({ where: { room: { house: { owner_id: id } } }, _avg: { stars: true }, _count: true }),
      this.prisma.rooms.count({ where: { house: { owner_id: id }, is_listed: true } }),
    ]);
    return {
      id: toNum(owner.user_id),
      name: owner.full_name,
      pfpUrl: owner.profile_image_url,
      completedViewings: completed,
      ratingAvg: round1(agg._avg.stars ?? 0),
      ratingCount: agg._count,
      listedRooms: roomCount,
      joinedAt: toLocalDateTime(owner.createdAt),
    };
  }

  // ------------------------------------------------------------------ yêu thích (UC08)

  async favorites(user: User) {
    const rows = await this.prisma.favorites.findMany({
      where: { user_id: user.user_id },
      include: { room: { include: CARD_INCLUDE } },
      orderBy: { created_at: 'desc' },
    });
    const ratings = await this.ratingSummary(rows.map((f) => f.room_id));
    return rows.map((f) => this.toCard(f.room as CardRow, ratings, null));
  }

  async setFavorite(user: User, roomId: number, on: boolean) {
    const id = BigInt(roomId);
    if (on) {
      const room = await this.prisma.rooms.findUnique({ where: { room_id: id } });
      if (!room) throw new NotFoundException('Không tìm thấy phòng');
      await this.prisma.favorites.upsert({
        where: { user_id_room_id: { user_id: user.user_id, room_id: id } },
        create: { user_id: user.user_id, room_id: id },
        update: {},
      });
    } else {
      await this.prisma.favorites.deleteMany({ where: { user_id: user.user_id, room_id: id } });
    }
    return { roomId, isFavorite: on };
  }

  // ------------------------------------------------------------------ nhà trọ (UC13)

  async myHouses(owner: User) {
    const rows = await this.prisma.houses.findMany({
      where: { owner_id: owner.user_id },
      include: { _count: { select: { rooms: true } } },
      orderBy: { created_at: 'asc' },
    });
    return rows.map((h) => ({ ...toHouse(h), roomCount: h._count.rooms }));
  }

  async createHouse(owner: User, b: HouseBody) {
    const h = await this.prisma.houses.create({ data: { owner_id: owner.user_id, ...houseData(b) } });
    return { ...toHouse(h), roomCount: 0 };
  }

  async updateHouse(owner: User, id: number, b: HouseBody) {
    await this.ownedHouse(owner, id);
    const h = await this.prisma.houses.update({ where: { house_id: BigInt(id) }, data: houseData(b) });
    return toHouse(h);
  }

  // ------------------------------------------------------------------ phòng (UC14, UC15)

  async myRooms(owner: User, houseId?: number) {
    const rows = await this.prisma.rooms.findMany({
      where: { house: { owner_id: owner.user_id }, ...(houseId ? { house_id: BigInt(houseId) } : {}) },
      include: CARD_INCLUDE,
      orderBy: [{ house_id: 'asc' }, { created_at: 'desc' }],
    });
    const ratings = await this.ratingSummary(rows.map((r) => r.room_id));
    return rows.map((r) => this.toCard(r as CardRow, ratings, null));
  }

  async createRoom(owner: User, b: RoomBody) {
    await this.ownedHouse(owner, b.houseId);
    await this.assertType(b.roomTypeId);
    const r = await this.prisma.rooms.create({
      data: {
        house_id: BigInt(b.houseId),
        ...roomData(b),
        images: { create: b.imageUrls.map((url, i) => ({ url, position: i })) },
      },
    });
    return this.detail(owner, Number(r.room_id));
  }

  async updateRoom(owner: User, id: number, b: RoomUpdate) {
    await this.ownedRoom(owner, id);
    if (b.roomTypeId) await this.assertType(b.roomTypeId);
    await this.prisma.$transaction(async (tx) => {
      await tx.rooms.update({ where: { room_id: BigInt(id) }, data: roomData(b) });
      if (b.imageUrls) {
        await tx.room_images.deleteMany({ where: { room_id: BigInt(id) } });
        await tx.room_images.createMany({ data: b.imageUrls.map((url, i) => ({ room_id: BigInt(id), url, position: i })) });
      }
    });
    return this.detail(owner, id);
  }

  /** Hạ tin (listed=false) hoặc hiện lại. Hạ tin thì hủy các lịch hẹn đang hoạt động. */
  async setListed(owner: User, id: number, listed: boolean) {
    const room = await this.ownedRoom(owner, id);
    await this.prisma.rooms.update({ where: { room_id: room.room_id }, data: { is_listed: listed } });
    const cancelled = listed ? 0 : await this.appointments.cancelActiveForRoom(room.room_id, owner.user_id, 'Chủ trọ đã hạ tin phòng');
    return { ...(await this.detail(owner, id)), cancelledAppointments: cancelled };
  }

  /** Đánh dấu đã cho thuê hoặc trống lại. Đã cho thuê thì hủy các lịch hẹn đang hoạt động. */
  async setRented(owner: User, id: number, rented: boolean) {
    const room = await this.ownedRoom(owner, id);
    await this.prisma.rooms.update({ where: { room_id: room.room_id }, data: { is_rented: rented } });
    const cancelled = rented ? await this.appointments.cancelActiveForRoom(room.room_id, owner.user_id, 'Phòng đã cho thuê') : 0;
    return { ...(await this.detail(owner, id)), cancelledAppointments: cancelled };
  }

  /**
   * Xóa hẳn một phòng (kèm ảnh, khung giờ, lượt lưu).
   * Chỉ xóa được khi phòng chưa từng có lịch hẹn: lịch hẹn và đánh giá là lịch sử uy tín của chủ trọ,
   * xóa phòng sẽ xóa luôn chúng. Phòng đã có lịch hẹn thì dùng "Hạ tin" hoặc "Đã cho thuê".
   */
  async deleteRoom(owner: User, id: number) {
    const room = await this.ownedRoom(owner, id);
    const used = await this.prisma.appointments.count({ where: { room_id: room.room_id } });
    if (used > 0) {
      throw new ConflictException('Phòng đã có lịch hẹn nên không xóa được, để giữ lịch sử và đánh giá. Hãy dùng "Hạ tin".');
    }
    await this.prisma.rooms.delete({ where: { room_id: room.room_id } });
    return { id, deleted: true };
  }

  // ------------------------------------------------------------------ nội bộ

  private async ownedHouse(owner: User, id: number) {
    const h = await this.prisma.houses.findUnique({ where: { house_id: BigInt(id) } });
    if (!h) throw new NotFoundException('Không tìm thấy nhà trọ');
    if (h.owner_id !== owner.user_id) throw new ForbiddenException('Không có quyền');
    return h;
  }

  private async ownedRoom(owner: User, id: number) {
    const r = await this.prisma.rooms.findUnique({ where: { room_id: BigInt(id) }, include: { house: true } });
    if (!r) throw new NotFoundException('Không tìm thấy phòng');
    if (r.house.owner_id !== owner.user_id) throw new ForbiddenException('Không có quyền');
    return r;
  }

  private async assertType(id: number) {
    const t = await this.prisma.room_types.findUnique({ where: { room_type_id: BigInt(id) } });
    if (!t) throw new BadRequestException('Loại phòng không tồn tại');
  }

  private async ratingSummary(ids: bigint[]) {
    const map = new Map<string, { avg: number; count: number }>();
    if (!ids.length) return map;
    const rows = await this.prisma.room_ratings.groupBy({
      by: ['room_id'],
      where: { room_id: { in: ids } },
      _avg: { stars: true },
      _count: { _all: true },
    });
    for (const r of rows) map.set(String(r.room_id), { avg: round1(r._avg.stars ?? 0), count: r._count._all });
    return map;
  }

  private toCard(r: CardRow, ratings: Map<string, { avg: number; count: number }>, km: number | null) {
    const rt = ratings.get(String(r.room_id));
    return {
      id: toNum(r.room_id),
      houseId: toNum(r.house_id),
      title: r.title,
      price: r.price,
      area: r.area,
      roomTypeId: toNum(r.room_type.room_type_id),
      roomType: r.room_type.name,
      houseName: r.house.name,
      street: r.house.street,
      ward: r.house.ward,
      district: r.house.district,
      // vị trí gần đúng (~100 m) để hiện trên bản đồ kết quả
      latitude: approx(r.house.latitude),
      longitude: approx(r.house.longitude),
      distanceKm: km == null ? null : Math.round(km * 10) / 10,
      coverUrl: r.images[0]?.url ?? null,
      ratingAvg: rt?.avg ?? 0,
      ratingCount: rt?.count ?? 0,
      isListed: r.is_listed,
      isRented: r.is_rented,
      createdAt: toLocalDateTime(r.created_at),
    };
  }
}

const round1 = (v: number) => Math.round(v * 10) / 10;

const splitAmenities = (s: string) => s.split(',').map((x) => x.trim()).filter(Boolean);

function houseData(b: HouseBody) {
  return {
    name: b.name,
    address_detail: b.addressDetail,
    street: b.street,
    ward: b.ward,
    district: b.district,
    latitude: b.latitude,
    longitude: b.longitude,
    contact_phone: b.contactPhone,
  };
}

function toHouse(h: {
  house_id: bigint; name: string; address_detail: string; street: string; ward: string; district: string;
  latitude: number; longitude: number; contact_phone: string;
}) {
  return {
    id: toNum(h.house_id),
    name: h.name,
    addressDetail: h.address_detail,
    street: h.street,
    ward: h.ward,
    district: h.district,
    latitude: h.latitude,
    longitude: h.longitude,
    contactPhone: h.contact_phone,
  };
}

function roomData(b: RoomUpdate) {
  const d: Record<string, unknown> = {};
  if (b.roomTypeId !== undefined) d.room_type_id = BigInt(b.roomTypeId);
  if (b.title !== undefined) d.title = b.title;
  if (b.description !== undefined) d.description = b.description;
  if (b.price !== undefined) d.price = b.price;
  if (b.area !== undefined) d.area = b.area;
  if (b.electricityPrice !== undefined) d.electricity_price = b.electricityPrice;
  if (b.waterPrice !== undefined) d.water_price = b.waterPrice;
  if (b.maxPeople !== undefined) d.max_people = b.maxPeople;
  if (b.amenities !== undefined) d.amenities = b.amenities.map((a) => a.replace(/,/g, ' ')).join(',');
  return d as {
    room_type_id: bigint; title: string; description: string; price: number; area: number;
    electricity_price: number; water_price: number; max_people: number; amenities: string;
  };
}
