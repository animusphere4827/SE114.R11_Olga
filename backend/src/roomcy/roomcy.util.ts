import { BadRequestException } from '@nestjs/common';

export const VN_OFFSET_MS = 7 * 3600 * 1000;
export const HOUR = 3600 * 1000;

/** "2026-12-24" + "09:30" giờ Việt Nam -> Date (UTC). Sai định dạng thì 400. */
export function vnDateTime(date: string, time: string): Date {
  const d = /^(\d{4})-(\d{2})-(\d{2})$/.exec(date);
  const t = /^(\d{2}):(\d{2})$/.exec(time);
  if (!d || !t) throw new BadRequestException('Ngày phải dạng yyyy-MM-dd, giờ dạng HH:mm');
  const [y, m, day, h, mi] = [+d[1], +d[2], +d[3], +t[1], +t[2]];
  if (m < 1 || m > 12 || day < 1 || day > 31 || h > 23 || mi > 59) throw new BadRequestException('Ngày giờ không hợp lệ');
  const ms = Date.UTC(y, m - 1, day, h, mi) - VN_OFFSET_MS;
  if (new Date(ms + VN_OFFSET_MS).getUTCDate() !== day) throw new BadRequestException('Ngày không tồn tại');
  return new Date(ms);
}

/** Đầu và cuối ngày (giờ VN) chứa thời điểm now. */
export function vnDayRange(now: Date): [Date, Date] {
  const local = new Date(now.getTime() + VN_OFFSET_MS);
  const start = Date.UTC(local.getUTCFullYear(), local.getUTCMonth(), local.getUTCDate()) - VN_OFFSET_MS;
  return [new Date(start), new Date(start + 24 * HOUR)];
}

/** Khoảng cách (km) giữa hai điểm theo công thức haversine. */
export function distanceKm(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const r = (x: number) => (x * Math.PI) / 180;
  const a = Math.sin(r(lat2 - lat1) / 2) ** 2 + Math.cos(r(lat1)) * Math.cos(r(lat2)) * Math.sin(r(lng2 - lng1) / 2) ** 2;
  return 6371 * 2 * Math.asin(Math.sqrt(a));
}

/** Vị trí gần đúng (~100 m) cho khách chưa được xác nhận lịch hẹn. */
export const approx = (v: number) => Math.round(v * 1000) / 1000;

export const isUniqueViolation = (e: unknown) => (e as { code?: string })?.code === 'P2002';
export const isFkViolation = (e: unknown) => (e as { code?: string })?.code === 'P2003';
