import { z } from 'zod';

const text = (max: number) => z.string().trim().max(max);
const phone = z.string().trim().regex(/^0\d{9,10}$/, 'Số điện thoại không hợp lệ');

export const HouseSchema = z.object({
  name: text(100).min(1, 'Tên nhà trọ không được trống'),
  addressDetail: text(200).min(1, 'Thiếu số nhà'),
  street: text(100).min(1, 'Thiếu tên đường'),
  ward: text(100).min(1, 'Thiếu phường'),
  district: text(100).min(1, 'Thiếu quận'),
  latitude: z.coerce.number().min(-90).max(90),
  longitude: z.coerce.number().min(-180).max(180),
  contactPhone: phone,
});

export const RoomSchema = z.object({
  houseId: z.coerce.number().int().positive(),
  roomTypeId: z.coerce.number().int().positive(),
  title: text(150).min(1, 'Tiêu đề không được trống'),
  description: text(2000).default(''),
  price: z.coerce.number().int().positive('Giá phải > 0').max(1_000_000_000),
  area: z.coerce.number().positive('Diện tích phải > 0').max(1000),
  electricityPrice: z.coerce.number().int().min(0).max(100_000).default(0),
  waterPrice: z.coerce.number().int().min(0).max(1_000_000).default(0),
  maxPeople: z.coerce.number().int().min(1).max(20).default(1),
  amenities: z.array(text(40).min(1)).max(20).default([]),
  imageUrls: z.array(z.string().url('Ảnh phải là URL')).max(10, 'Tối đa 10 ảnh').default([]),
});
export const RoomUpdateSchema = RoomSchema.omit({ houseId: true }).partial();

export const FlagSchema = z.object({ value: z.boolean() });

export const SlotsSchema = z.object({
  date: z.string(),
  times: z.array(z.string()).min(1, 'Chọn ít nhất 1 giờ').max(48),
  durationMinutes: z.coerce.number().int().min(15).max(120).default(30),
});

export const BookSchema = z.object({
  slotId: z.coerce.number().int().positive(),
  note: text(500).default(''),
  partySize: z.coerce.number().int().min(1).max(10).default(1),
});

export const ReasonSchema = z.object({ reason: text(500).optional() });
export const CodeSchema = z.object({ code: z.string().trim().regex(/^\d{4}$/, 'Mã gặp mặt gồm 4 chữ số') });
export const RatingSchema = z.object({
  stars: z.coerce.number().int().min(1, 'Số sao từ 1 đến 5').max(5, 'Số sao từ 1 đến 5'),
  comment: text(1000).default(''),
});
