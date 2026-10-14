import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import { Prisma } from '../generated/prisma/client';
import { PrismaService } from '../prisma/prisma.service';
import { qInt } from '../common/serialize';
import { FOOD_SELECT, FoodRow, NEARBY_COLS, NEARBY_FROM, NearbyRow, toFoodItemResponse, toNearby } from './food.mapper';

const ORDER: Record<string, Prisma.Sql> = {
    priceAsc: Prisma.sql`f.price ASC`,
    priceDesc: Prisma.sql`f.price DESC`,
    soldDesc: Prisma.sql`f.sold_amount DESC`,
    newest: Prisma.sql`f.created_at DESC`,
};

@Injectable()
export class FoodItemsService {
    constructor(private readonly prisma: PrismaService) { }

    async list(q: Record<string, string | undefined>) {
        const page = Math.max(0, qInt(q.pageNumber, 0));              // app bắt đầu từ trang 0
        const size = Math.min(100, Math.max(1, qInt(q.pageSize, 30)));
        const conds: Prisma.Sql[] = [Prisma.sql`TRUE`];

        const categoryId = qInt(q.categoryId, -1);                     // -1 = không lọc
        if (categoryId > 0) conds.push(Prisma.sql`f.category_id = ${categoryId}::bigint`);
        const restaurantId = qInt(q.restaurantId, -1);
        if (restaurantId > 0) conds.push(Prisma.sql`f.restaurant_id = ${restaurantId}::bigint`);
        const name = q.nameContains?.trim();
        if (name) conds.push(Prisma.sql`f.name ILIKE ${'%' + name + '%'}`);
        if (q.isAvailableOnly !== 'false') conds.push(Prisma.sql`f.available = TRUE`);
        const max = qInt(q.priceLowerThan, 0);
        if (max > 0) conds.push(Prisma.sql`f.price <= ${max}::numeric`);
        const min = qInt(q.priceHigherThan, 0);
        if (min > 0) conds.push(Prisma.sql`f.price >= ${min}::numeric`);

        const order = ORDER[q.sortBy ?? ''] ?? ORDER.priceAsc;
        const rows = await this.prisma.$queryRaw<FoodRow[]>`
      ${FOOD_SELECT}
      WHERE ${Prisma.join(conds, ' AND ')}
      ORDER BY ${order}, f.food_item_id
      LIMIT ${size} OFFSET ${page * size}`;
        return rows.map(toFoodItemResponse);                            // hết dữ liệu -> []
    }

    async getById(id: number) {
        const rows = await this.prisma.$queryRaw<FoodRow[]>`
      ${FOOD_SELECT} WHERE f.food_item_id = ${id}::bigint`;
        if (!rows.length) throw new NotFoundException('Không tìm thấy món');
        return toFoodItemResponse(rows[0]);
    }

    private paging(q: Record<string, string | undefined>) {
        const page = Math.max(0, qInt(q.pageNumber, 0));
        const size = Math.min(100, Math.max(1, qInt(q.pageSize, 10)));
        return { size, offset: page * size };
    }

    async byLocation(q: Record<string, string | undefined>) {
        const lat = Number(q.latitude);
        const lng = Number(q.longitude);
        if (!q.latitude || !q.longitude || !Number.isFinite(lat) || !Number.isFinite(lng)) {
            throw new BadRequestException('Thiếu latitude hoặc longitude');
        }
        const { size, offset } = this.paging(q);
        // Công thức Haversine, đơn vị km
        const dist = Prisma.sql`6371 * acos(LEAST(1,
      cos(radians(${lat}::float8)) * cos(radians(r.latitude::float8)) *
      cos(radians(r.longitude::float8) - radians(${lng}::float8)) +
      sin(radians(${lat}::float8)) * sin(radians(r.latitude::float8))))`;
        const rows = await this.prisma.$queryRaw<NearbyRow[]>`
      SELECT ${NEARBY_COLS}, ${dist} AS distance_km
      ${NEARBY_FROM} AND r.latitude IS NOT NULL AND r.longitude IS NOT NULL
      ORDER BY distance_km, f.food_item_id
      LIMIT ${size} OFFSET ${offset}`;
        return rows.map(toNearby);
    }

    async bySoldAmount(q: Record<string, string | undefined>) {
        const { size, offset } = this.paging(q);
        const rows = await this.prisma.$queryRaw<NearbyRow[]>`
      SELECT ${NEARBY_COLS} ${NEARBY_FROM}
      ORDER BY f.sold_amount DESC, f.food_item_id
      LIMIT ${size} OFFSET ${offset}`;
        return rows.map(toNearby);
    }

    async byRating(q: Record<string, string | undefined>) {
        const { size, offset } = this.paging(q);
        const rows = await this.prisma.$queryRaw<NearbyRow[]>`
      SELECT ${NEARBY_COLS} ${NEARBY_FROM}
      ORDER BY avg_rating DESC, rating_count DESC, f.food_item_id
      LIMIT ${size} OFFSET ${offset}`;
        return rows.map(toNearby);
    }
}
