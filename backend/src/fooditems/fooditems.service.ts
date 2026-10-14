import { Injectable, NotFoundException } from '@nestjs/common';
import { Prisma } from '../generated/prisma/client';
import { PrismaService } from '../prisma/prisma.service';
import { qInt } from '../common/serialize';
import { FOOD_SELECT, FoodRow, toFoodItemResponse } from './food.mapper';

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
}