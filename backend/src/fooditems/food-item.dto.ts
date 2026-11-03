import { BadRequestException } from '@nestjs/common';
import { z } from 'zod';

// Tên trường giống FoodItemResponse để app dùng chung model
export const CreateFoodSchema = z.object({
    foodName: z.string().trim().min(1, 'Tên món không được trống').max(150),
    description: z.string().trim().max(1000).nullish(),
    price: z.coerce.number().positive('Giá phải > 0').max(100_000_000),
    categoryId: z.coerce.number().int().positive(),
    cldnrUrl: z.string().url('cldnrUrl phải là URL').nullish(),
    available: z.boolean().optional(),
});

export const UpdateFoodSchema = CreateFoodSchema.partial().refine(
    (v) => Object.keys(v).length > 0,
    'Cần ít nhất 1 trường để cập nhật',
);

export type CreateFoodDto = z.infer<typeof CreateFoodSchema>;
export type UpdateFoodDto = z.infer<typeof UpdateFoodSchema>;

/** Kiểm tra body theo schema, sai thì trả 400 kèm danh sách lỗi. */
export function parseBody<T>(schema: z.ZodType<T>, body: unknown): T {
    const r = schema.safeParse(body ?? {});
    if (!r.success) {
        throw new BadRequestException(r.error.issues.map((i) => `${i.path.join('.') || 'body'}: ${i.message}`));
    }
    return r.data;
}