import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { randomInt } from 'crypto';
import type { User } from '../generated/prisma/client';
import { toLocalDateTime, toNum } from '../common/serialize';
import { NotificationsService } from '../notifications/notifications.service';
import { PrismaService } from '../prisma/prisma.service';
import { approx, HOUR, isFkViolation, isUniqueViolation, vnDateTime, vnDayRange } from './roomcy.util';

export type ApptStatus = 'Pending' | 'Confirmed' | 'Completed' | 'NoShow' | 'Cancelled' | 'Rejected' | 'Expired';
export const ACTIVE: ApptStatus[] = ['Pending', 'Confirmed'];
const ALL: ApptStatus[] = ['Pending', 'Confirmed', 'Completed', 'NoShow', 'Cancelled', 'Rejected', 'Expired'];

/** Quy tắc đặt lịch (đề cương RoomCy, mục 6) */
export const MIN_LEAD_MS = 2 * HOUR; // đặt trước giờ hẹn ít nhất 2 giờ
export const MAX_AHEAD_MS = 14 * 24 * HOUR; // không quá 14 ngày
export const MAX_PENDING = 3; // tối đa 3 lịch đang chờ
export const NO_SHOW_AFTER_MS = 30 * 60 * 1000; // báo khách không đến sau giờ hẹn 30 phút
export const CODE_FROM_MS = 30 * 60 * 1000; // nhập mã gặp mặt sớm nhất 30 phút trước giờ hẹn
export const CONFIRMED_EXPIRE_MS = 24 * HOUR; // đã xác nhận mà không hoàn tất sau 24 giờ -> hết hạn
export const REMIND_BEFORE_MS = 2 * HOUR;

const LABEL: Record<ApptStatus, string> = {
  Pending: 'đang chờ xác nhận',
  Confirmed: 'đã được xác nhận',
  Completed: 'đã hoàn tất',
  NoShow: 'được ghi là khách không đến',
  Cancelled: 'đã bị hủy',
  Rejected: 'đã bị từ chối',
  Expired: 'đã hết hạn',
};

const APPT_INCLUDE = {
  slot: true,
  user: true,
  rating: true,
  room: { include: { house: { include: { owner: true } }, images: { orderBy: { position: 'asc' as const }, take: 1 } } },
} as const;

type ApptRow = {
  appointment_id: bigint;
  user_id: bigint;
  room_id: bigint;
  status: string;
  note: string;
  party_size: number;
  cancel_reason: string | null;
  meet_code: string;
  created_at: Date;
  slot: { slot_id: bigint; start_time: Date; end_time: Date };
  user: User;
  rating: { stars: number; comment: string } | null;
  room: {
    room_id: bigint;
    title: string;
    price: number;
    images: { url: string }[];
    house: {
      house_id: bigint;
      owner_id: bigint;
      name: string;
      address_detail: string;
      street: string;
      ward: string;
      district: string;
      latitude: number;
      longitude: number;
      contact_phone: string;
      owner: User;
    };
  };
};

@Injectable()
export class AppointmentsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notifications: NotificationsService,
  ) { }

  // ------------------------------------------------------------------ khung giờ

  /** UC16: chủ trọ mở các khung giờ trong một ngày cho một phòng. Giờ trùng thì bỏ qua. */
  async createSlots(owner: User, roomId: number, body: { date: string; times: string[]; durationMinutes: number }, now = new Date()) {
    await this.ownedRoom(owner, roomId);
    const starts = [...new Set(body.times)].map((t) => vnDateTime(body.date, t));
    if (starts.some((s) => s.getTime() <= now.getTime())) throw new BadRequestException('Không mở khung giờ trong quá khứ');
    if (starts.some((s) => s.getTime() > now.getTime() + MAX_AHEAD_MS + 24 * HOUR)) {
      throw new BadRequestException('Chỉ mở khung giờ trong vòng 14 ngày tới');
    }
    const dur = body.durationMinutes * 60 * 1000;
    const { count } = await this.prisma.viewing_slots.createMany({
      data: starts.map((s) => ({ room_id: BigInt(roomId), start_time: s, end_time: new Date(s.getTime() + dur) })),
      skipDuplicates: true,
    });
    return { created: count, slots: await this.ownerSlots(owner, roomId, now) };
  }

  /** Khung giờ từ hôm nay trở đi của phòng, kèm lịch hẹn đang hoạt động (cho chủ trọ). */
  async ownerSlots(owner: User, roomId: number, now = new Date()) {
    await this.ownedRoom(owner, roomId);
    const rows = await this.prisma.viewing_slots.findMany({
      where: { room_id: BigInt(roomId), start_time: { gte: vnDayRange(now)[0] } },
      orderBy: { start_time: 'asc' },
      include: { appointments: { where: { status: { in: ACTIVE } }, include: { user: true } } },
    });
    return rows.map((s) => {
      const a = s.appointments[0];
      return {
        id: toNum(s.slot_id),
        startTime: toLocalDateTime(s.start_time),
        endTime: toLocalDateTime(s.end_time),
        appointmentId: a ? toNum(a.appointment_id) : null,
        appointmentStatus: a?.status ?? null,
        tenantName: a?.user.full_name ?? null,
      };
    });
  }

  /** Khung giờ khách còn đặt được: trống, cách giờ hẹn ≥ 2 giờ và trong 14 ngày tới. */
  async openSlots(roomId: bigint, now = new Date()) {
    const rows = await this.prisma.viewing_slots.findMany({
      where: {
        room_id: roomId,
        start_time: { gte: new Date(now.getTime() + MIN_LEAD_MS), lte: new Date(now.getTime() + MAX_AHEAD_MS) },
        appointments: { none: { status: { in: ACTIVE } } },
      },
      orderBy: { start_time: 'asc' },
    });
    return rows.map((s) => ({ id: toNum(s.slot_id), startTime: toLocalDateTime(s.start_time), endTime: toLocalDateTime(s.end_time) }));
  }

  /** Xóa khung giờ chưa từng có lịch hẹn. */
  async deleteSlot(owner: User, slotId: number) {
    const slot = await this.prisma.viewing_slots.findUnique({
      where: { slot_id: BigInt(slotId) },
      include: { room: { include: { house: true } }, _count: { select: { appointments: true } } },
    });
    if (!slot) throw new NotFoundException('Không tìm thấy khung giờ');
    if (slot.room.house.owner_id !== owner.user_id) throw new ForbiddenException('Không có quyền');
    if (slot._count.appointments > 0) {
      throw new ConflictException('Khung giờ đã có lịch hẹn, hãy hủy lịch hẹn thay vì xóa khung giờ');
    }
    try {
      await this.prisma.viewing_slots.delete({ where: { slot_id: slot.slot_id } });
    } catch (e) {
      if (isFkViolation(e)) throw new ConflictException('Khung giờ vừa có người đặt');
      throw e;
    }
    return { deleted: true };
  }

  // ------------------------------------------------------------------ đặt lịch

  /** UC09: khách đặt một khung giờ trống. */
  async book(user: User, body: { slotId: number; note: string; partySize: number }, now = new Date()) {
    const slot = await this.prisma.viewing_slots.findUnique({
      where: { slot_id: BigInt(body.slotId) },
      include: { room: { include: { house: true } } },
    });
    if (!slot) throw new NotFoundException('Không tìm thấy khung giờ');
    const room = slot.room;
    if (!room.is_listed || room.is_rented) throw new ConflictException('Phòng không còn nhận lịch xem');
    if (room.house.owner_id === user.user_id) throw new BadRequestException('Không đặt lịch xem phòng của chính mình');
    const start = slot.start_time.getTime();
    if (start < now.getTime() + MIN_LEAD_MS) throw new BadRequestException('Phải đặt trước giờ hẹn ít nhất 2 giờ');
    if (start > now.getTime() + MAX_AHEAD_MS) throw new BadRequestException('Chỉ đặt lịch trong vòng 14 ngày tới');
    if (body.partySize > room.max_people + 3) throw new BadRequestException('Số người đi cùng quá nhiều');

    const [pending, sameRoom, taken] = await Promise.all([
      this.prisma.appointments.count({ where: { user_id: user.user_id, status: 'Pending' } }),
      this.prisma.appointments.count({ where: { user_id: user.user_id, room_id: room.room_id, status: { in: ACTIVE } } }),
      this.prisma.appointments.count({ where: { slot_id: slot.slot_id, status: { in: ACTIVE } } }),
    ]);
    if (pending >= MAX_PENDING) throw new ConflictException(`Bạn đang có ${MAX_PENDING} lịch chờ xác nhận, hãy đợi hoặc hủy bớt`);
    if (sameRoom > 0) throw new ConflictException('Bạn đã có lịch xem phòng này');
    if (taken > 0) throw new ConflictException('Khung giờ này vừa có người đặt, hãy chọn giờ khác');

    let created;
    try {
      created = await this.prisma.$transaction(async (tx) => {
        const a = await tx.appointments.create({
          data: {
            user_id: user.user_id,
            room_id: room.room_id,
            slot_id: slot.slot_id,
            note: body.note,
            party_size: body.partySize,
            status: 'Pending',
            meet_code: String(randomInt(0, 10000)).padStart(4, '0'),
          },
        });
        await tx.appointment_status_history.create({
          data: { appointment_id: a.appointment_id, old_status: null, new_status: 'Pending', changed_by: user.user_id },
        });
        return a;
      });
    } catch (e) {
      // Hai khách bấm cùng lúc: chỉ mục unique một phần trong DB chặn lại
      if (isUniqueViolation(e)) throw new ConflictException('Khung giờ này vừa có người đặt, hãy chọn giờ khác');
      throw e;
    }
    await this.notifications.notify(
      room.house.owner_id,
      'Có lịch hẹn xem phòng mới',
      `${user.full_name} muốn xem "${room.title}" lúc ${this.fmt(slot.start_time)}. Vào ứng dụng để xác nhận. (Lịch hẹn #${created.appointment_id})`,
    );
    return this.detail(user, Number(created.appointment_id));
  }

  // ------------------------------------------------------------------ xem lịch hẹn

  /** UC10: lịch hẹn của khách. */
  async mine(user: User, status?: string) {
    const rows = await this.prisma.appointments.findMany({
      where: { user_id: user.user_id, ...this.statusFilter(status) },
      include: APPT_INCLUDE,
      orderBy: { slot: { start_time: 'desc' } },
      take: 100,
    });
    return rows.map((a) => this.toDto(a as ApptRow, user));
  }

  /** UC17: lịch hẹn các phòng của chủ trọ. */
  async forLandlord(owner: User, status?: string) {
    const rows = await this.prisma.appointments.findMany({
      where: { room: { house: { owner_id: owner.user_id } }, ...this.statusFilter(status) },
      include: APPT_INCLUDE,
      orderBy: { slot: { start_time: status === 'Pending' || status === 'Confirmed' ? 'asc' : 'desc' } },
      take: 100,
    });
    return rows.map((a) => this.toDto(a as ApptRow, owner));
  }

  async detail(user: User, id: number) {
    const a = await this.load(id);
    this.assertParty(user, a);
    const history = await this.prisma.appointment_status_history.findMany({
      where: { appointment_id: a.appointment_id },
      orderBy: { changed_at: 'asc' },
    });
    return {
      ...this.toDto(a, user),
      history: history.map((h) => ({
        oldStatus: h.old_status,
        newStatus: h.new_status,
        reason: h.reason,
        changedAt: toLocalDateTime(h.changed_at),
        bySystem: h.changed_by == null,
      })),
    };
  }

  /** UC12: tổng quan cho chủ trọ. */
  async dashboard(owner: User, now = new Date()) {
    const [from, to] = vnDayRange(now);
    const mine = { room: { house: { owner_id: owner.user_id } } };
    const [today, pending, vacantRooms, totalRooms] = await Promise.all([
      this.prisma.appointments.findMany({
        where: { ...mine, status: { in: ACTIVE }, slot: { start_time: { gte: from, lt: to } } },
        include: APPT_INCLUDE,
        orderBy: { slot: { start_time: 'asc' } },
      }),
      this.prisma.appointments.count({ where: { ...mine, status: 'Pending' } }),
      this.prisma.rooms.count({ where: { house: { owner_id: owner.user_id }, is_listed: true, is_rented: false } }),
      this.prisma.rooms.count({ where: { house: { owner_id: owner.user_id } } }),
    ]);
    return { today: today.map((a) => this.toDto(a as ApptRow, owner)), pendingCount: pending, vacantRooms, totalRooms };
  }

  // ------------------------------------------------------------------ đổi trạng thái

  async confirm(owner: User, id: number) {
    const a = await this.load(id);
    this.assertLandlord(owner, a);
    await this.apply(a, 'Pending', 'Confirmed', owner.user_id, null);
    return this.detail(owner, id);
  }

  async reject(owner: User, id: number, reason?: string) {
    const a = await this.load(id);
    this.assertLandlord(owner, a);
    if (!reason?.trim()) throw new BadRequestException('Vui lòng nhập lý do từ chối');
    await this.apply(a, 'Pending', 'Rejected', owner.user_id, reason.trim());
    return this.detail(owner, id);
  }

  /** Khách hủy (Pending/Confirmed, trước giờ hẹn) hoặc chủ trọ hủy lịch đã xác nhận (phải có lý do). */
  async cancel(user: User, id: number, reason?: string, now = new Date()) {
    const a = await this.load(id);
    this.assertParty(user, a);
    const isTenant = a.user_id === user.user_id;
    if (a.slot.start_time.getTime() <= now.getTime()) throw new ConflictException('Đã tới giờ hẹn, không hủy được nữa');
    if (isTenant) {
      if (!ACTIVE.includes(a.status as ApptStatus)) throw this.badStep(a.status);
      await this.apply(a, a.status as ApptStatus, 'Cancelled', user.user_id, reason?.trim() || 'Khách hủy lịch');
    } else {
      if (!reason?.trim()) throw new BadRequestException('Vui lòng nhập lý do hủy');
      if (a.status === 'Pending') throw new BadRequestException('Lịch đang chờ thì dùng Từ chối');
      await this.apply(a, 'Confirmed', 'Cancelled', user.user_id, reason.trim());
    }
    return this.detail(user, id);
  }

  /** UC18: chủ trọ nhập mã gặp mặt của khách. */
  async complete(owner: User, id: number, code: string, now = new Date()) {
    const a = await this.load(id);
    this.assertLandlord(owner, a);
    if (a.status !== 'Confirmed') throw this.badStep(a.status);
    if (now.getTime() < a.slot.start_time.getTime() - CODE_FROM_MS) {
      throw new BadRequestException('Chưa tới giờ hẹn, chỉ nhập mã khi gặp khách');
    }
    if (code !== a.meet_code) throw new BadRequestException('Mã gặp mặt không đúng');
    await this.apply(a, 'Confirmed', 'Completed', owner.user_id, null);
    return this.detail(owner, id);
  }

  async noShow(owner: User, id: number, now = new Date()) {
    const a = await this.load(id);
    this.assertLandlord(owner, a);
    if (now.getTime() < a.slot.start_time.getTime() + NO_SHOW_AFTER_MS) {
      throw new BadRequestException('Chỉ báo khách không đến sau giờ hẹn 30 phút');
    }
    await this.apply(a, 'Confirmed', 'NoShow', owner.user_id, 'Khách không đến');
    return this.detail(owner, id);
  }

  /** UC11: khách đánh giá phòng sau buổi xem đã hoàn tất, mỗi lịch hẹn một lần. */
  async rate(user: User, id: number, body: { stars: number; comment: string }) {
    const a = await this.load(id);
    if (a.user_id !== user.user_id) throw new ForbiddenException('Không có quyền');
    if (a.status !== 'Completed') throw new ConflictException('Chỉ đánh giá sau khi buổi xem đã hoàn tất');
    try {
      await this.prisma.room_ratings.create({
        data: { appointment_id: a.appointment_id, room_id: a.room_id, user_id: user.user_id, stars: body.stars, comment: body.comment },
      });
    } catch (e) {
      if (isUniqueViolation(e)) throw new ConflictException('Bạn đã đánh giá lịch hẹn này');
      throw e;
    }
    return this.detail(user, id);
  }

  /** UC15: phòng hạ tin hoặc đã cho thuê -> hủy mọi lịch đang hoạt động. Trả về số lịch đã hủy. */
  async cancelActiveForRoom(roomId: bigint, by: bigint, reason: string): Promise<number> {
    const rows = await this.prisma.appointments.findMany({
      where: { room_id: roomId, status: { in: ACTIVE } },
      include: APPT_INCLUDE,
    });
    let n = 0;
    for (const a of rows) {
      if (await this.applyQuietly(a as ApptRow, a.status as ApptStatus, 'Cancelled', by, reason)) n++;
    }
    return n;
  }

  // ------------------------------------------------------------------ việc tự động

  /** UC19: Pending tới giờ hẹn, hoặc Confirmed quá 24 giờ sau giờ hẹn -> Expired. */
  async expire(now = new Date()): Promise<number> {
    const rows = await this.prisma.appointments.findMany({
      where: {
        OR: [
          { status: 'Pending', slot: { start_time: { lte: now } } },
          { status: 'Confirmed', slot: { start_time: { lte: new Date(now.getTime() - CONFIRMED_EXPIRE_MS) } } },
        ],
      },
      include: APPT_INCLUDE,
      take: 200,
    });
    let n = 0;
    for (const a of rows) {
      const reason = a.status === 'Pending' ? 'Chủ trọ chưa xác nhận trước giờ hẹn' : 'Buổi xem không được xác nhận hoàn tất';
      if (await this.applyQuietly(a as ApptRow, a.status as ApptStatus, 'Expired', null, reason)) n++;
    }
    return n;
  }

  /** UC20: nhắc khách và chủ trọ trước giờ hẹn 2 giờ (mỗi lịch một lần). */
  async remind(now = new Date()): Promise<number> {
    const rows = await this.prisma.appointments.findMany({
      where: {
        status: 'Confirmed',
        reminded: false,
        slot: { start_time: { gt: now, lte: new Date(now.getTime() + REMIND_BEFORE_MS) } },
      },
      include: APPT_INCLUDE,
      take: 200,
    });
    let n = 0;
    for (const a of rows as ApptRow[]) {
      const { count } = await this.prisma.appointments.updateMany({
        where: { appointment_id: a.appointment_id, reminded: false },
        data: { reminded: true },
      });
      if (!count) continue;
      const when = this.fmt(a.slot.start_time);
      await this.notifications.notify(a.user_id, 'Sắp tới giờ xem phòng', `Bạn có hẹn xem "${a.room.title}" lúc ${when}. Mã gặp mặt: ${a.meet_code}. (Lịch hẹn #${a.appointment_id})`);
      await this.notifications.notify(a.room.house.owner_id, 'Sắp có khách xem phòng', `${a.user.full_name} sẽ xem "${a.room.title}" lúc ${when}. (Lịch hẹn #${a.appointment_id})`);
      n++;
    }
    return n;
  }

  // ------------------------------------------------------------------ nội bộ

  /** Đổi trạng thái có điều kiện "đang ở from": hai thao tác cùng lúc thì chỉ một cái thắng. */
  private async apply(a: ApptRow, from: ApptStatus, to: ApptStatus, by: bigint | null, reason: string | null) {
    if (a.status !== from) throw this.badStep(a.status);
    await this.prisma.$transaction(async (tx) => {
      const { count } = await tx.appointments.updateMany({
        where: { appointment_id: a.appointment_id, status: from },
        data: { status: to, ...(reason && (to === 'Cancelled' || to === 'Rejected' || to === 'Expired') ? { cancel_reason: reason } : {}) },
      });
      if (!count) throw new ConflictException('Lịch hẹn vừa được cập nhật bởi người khác, hãy tải lại');
      await tx.appointment_status_history.create({
        data: { appointment_id: a.appointment_id, old_status: from, new_status: to, changed_by: by, reason },
      });
    });
    await this.notifyChange(a, to, by, reason);
  }

  private async applyQuietly(a: ApptRow, from: ApptStatus, to: ApptStatus, by: bigint | null, reason: string) {
    try {
      await this.apply(a, from, to, by, reason);
      return true;
    } catch (e) {
      if (e instanceof ConflictException) return false;
      throw e;
    }
  }

  /** UC21: báo cho bên còn lại (hệ thống đổi thì báo cả hai bên). */
  private async notifyChange(a: ApptRow, to: ApptStatus, by: bigint | null, reason: string | null) {
    const owner = a.room.house.owner_id;
    const targets = by == null ? [a.user_id, owner] : by === a.user_id ? [owner] : [a.user_id];
    let content = `Lịch xem "${a.room.title}" lúc ${this.fmt(a.slot.start_time)} ${LABEL[to]}.`;
    if (reason) content += ` Lý do: ${reason}.`;
    if (to === 'Confirmed') content += ` Mã gặp mặt của bạn: ${a.meet_code}.`;
    if (to === 'Completed') content += ' Hãy để lại đánh giá cho phòng.';
    for (const uid of targets) {
      // mã gặp mặt chỉ gửi cho khách
      const text = to === 'Confirmed' && uid !== a.user_id ? content.replace(/ Mã gặp mặt.*$/, '') : content;
      await this.notifications.notify(uid, 'Cập nhật lịch hẹn', `${text} (Lịch hẹn #${a.appointment_id})`);
    }
  }

  private async load(id: number): Promise<ApptRow> {
    const a = await this.prisma.appointments.findUnique({ where: { appointment_id: BigInt(id) }, include: APPT_INCLUDE });
    if (!a) throw new NotFoundException('Không tìm thấy lịch hẹn');
    return a as ApptRow;
  }

  private async ownedRoom(owner: User, roomId: number) {
    const room = await this.prisma.rooms.findUnique({ where: { room_id: BigInt(roomId) }, include: { house: true } });
    if (!room) throw new NotFoundException('Không tìm thấy phòng');
    if (room.house.owner_id !== owner.user_id) throw new ForbiddenException('Không có quyền');
    return room;
  }

  private assertLandlord(user: User, a: ApptRow) {
    if (a.room.house.owner_id !== user.user_id) throw new ForbiddenException('Không có quyền');
  }

  private assertParty(user: User, a: ApptRow) {
    if (a.user_id !== user.user_id && a.room.house.owner_id !== user.user_id) throw new ForbiddenException('Không có quyền');
  }

  private badStep(status: string) {
    return new ConflictException(`Lịch hẹn ${LABEL[status as ApptStatus] ?? status}, không thực hiện được thao tác này`);
  }

  private statusFilter(status?: string) {
    if (!status) return {};
    if (!ALL.includes(status as ApptStatus)) throw new BadRequestException(`status phải là một trong: ${ALL.join(', ')}`);
    return { status };
  }

  /** "09:30 24/12" theo giờ Việt Nam */
  private fmt(d: Date) {
    const s = toLocalDateTime(d);
    return `${s.slice(11, 16)} ${s.slice(8, 10)}/${s.slice(5, 7)}`;
  }

  /** Số nhà và SĐT chủ trọ chỉ hiện cho khách khi lịch đã xác nhận hoặc đã xem xong. */
  private toDto(a: ApptRow, viewer: User) {
    const isTenant = a.user_id === viewer.user_id;
    const h = a.room.house;
    const reveal = a.status === 'Confirmed' || a.status === 'Completed';
    return {
      id: toNum(a.appointment_id),
      status: a.status,
      startTime: toLocalDateTime(a.slot.start_time),
      endTime: toLocalDateTime(a.slot.end_time),
      note: a.note,
      partySize: a.party_size,
      cancelReason: a.cancel_reason,
      createdAt: toLocalDateTime(a.created_at),
      meetCode: isTenant ? a.meet_code : null,
      room: {
        id: toNum(a.room.room_id),
        title: a.room.title,
        price: a.room.price,
        coverUrl: a.room.images[0]?.url ?? null,
      },
      house: {
        id: toNum(h.house_id),
        name: h.name,
        street: h.street,
        ward: h.ward,
        district: h.district,
        addressDetail: !isTenant || reveal ? h.address_detail : null,
        contactPhone: !isTenant || reveal ? h.contact_phone : null,
        latitude: isTenant && !reveal ? approx(h.latitude) : h.latitude,
        longitude: isTenant && !reveal ? approx(h.longitude) : h.longitude,
      },
      landlordName: h.owner.full_name,
      tenant: isTenant ? null : { name: a.user.full_name, phoneNumber: a.status === 'Pending' ? null : a.user.phone_number },
      rating: a.rating ? { stars: a.rating.stars, comment: a.rating.comment } : null,
      canRate: isTenant && a.status === 'Completed' && !a.rating,
    };
  }
}
