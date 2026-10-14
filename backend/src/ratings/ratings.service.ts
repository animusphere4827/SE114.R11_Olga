import { Injectable } from '@nestjs/common';
import { Prisma } from '../generated/prisma/client';
import { toNum } from '../common/serialize';
import { PrismaService } from '../prisma/prisma.service';

type RatingRow = { user_name: string; user_pfp: string | null; star: number; comment: string | null };

/** Đúng tên trường RatingFood trong ApiService.kt */
const toRatingFood = (r: RatingRow) => ({
  userName: r.user_name,
  userPfp: r.user_pfp,
  star: toNum(r.star),
  comment: r.comment,
});

const RATING_SELECT = Prisma.sql`
  SELECT u.full_name AS user_name, u.profile_image_url AS user_pfp, ra.star, ra.comment
  FROM ratings ra
  JOIN users u ON u.user_id = ra.user_id`;

/**
 * Bảng ratings gắn với ĐƠN (shipping_info), không gắn với món.
 * Đánh giá của một món = đánh giá của các đơn có chứa món đó.
 */
@Injectable()
export class RatingsService {
  constructor(private readonly prisma: PrismaService) {}

  async forFoodItem(foodItemId: number) {
    const rows = await this.prisma.$queryRaw<RatingRow[]>`
      ${RATING_SELECT}
      WHERE EXISTS (
        SELECT 1 FROM shipping_info_details d
        WHERE d.shipping_info_id = ra.shipping_info_id AND d.food_item_id = ${foodItemId}::bigint)
      ORDER BY ra.created_at DESC`;
    return rows.map(toRatingFood);
  }

  /** Đúng tên trường AverageRating: {number, avgRating}; chưa có đánh giá thì 0, 0 */
  async summaryForFoodItem(foodItemId: number) {
    const [row] = await this.prisma.$queryRaw<{ cnt: unknown; avg: unknown }[]>`
      SELECT COUNT(*) AS cnt, COALESCE(AVG(ra.star), 0) AS avg
      FROM ratings ra
      WHERE EXISTS (
        SELECT 1 FROM shipping_info_details d
        WHERE d.shipping_info_id = ra.shipping_info_id AND d.food_item_id = ${foodItemId}::bigint)`;
    return { number: toNum(row?.cnt), avgRating: Math.round(toNum(row?.avg) * 10) / 10 };
  }

  async forRestaurant(restaurantId: number) {
    const rows = await this.prisma.$queryRaw<RatingRow[]>`
      ${RATING_SELECT}
      JOIN shipping_info s ON s.shipping_info_id = ra.shipping_info_id
      WHERE s.restaurant_id = ${restaurantId}::bigint
      ORDER BY ra.created_at DESC`;
    return rows.map(toRatingFood);
  }
}
