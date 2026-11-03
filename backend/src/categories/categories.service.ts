import { Injectable } from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service';

@Injectable()
export class CategoriesService {
    constructor(private readonly prisma: PrismaService) { }

    async list() {
        const rows = await this.prisma.food_categories.findMany({ orderBy: { category_id: 'asc' } });
        // category_id là BigInt, JSON không in được BigInt nên đổi sang number
        return rows.map((c) => ({ categoryId: Number(c.category_id), name: c.name }));
    }
}