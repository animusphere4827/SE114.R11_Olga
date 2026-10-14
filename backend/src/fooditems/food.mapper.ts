import { Prisma } from '../generated/prisma/client';
import { toNum } from '../common/serialize';

export const FOOD_SELECT = Prisma.sql`
  SELECT f.food_item_id, f.name, f.description, f.sold_amount, f.available, f.price, f.image_url,
         c.category_id, c.name AS category_name,
         r.restaurant_id, r.name AS restaurant_name, r.image_url AS restaurant_image,
         r.address AS restaurant_address, r.latitude, r.longitude
  FROM food_items f
  JOIN food_categories c ON c.category_id = f.category_id
  JOIN restaurants r     ON r.restaurant_id = f.restaurant_id`;

export type FoodRow = {
    food_item_id: bigint; name: string; description: string | null; sold_amount: number;
    available: boolean; price: unknown; image_url: string | null;
    category_id: bigint; category_name: string;
    restaurant_id: bigint; restaurant_name: string; restaurant_image: string | null;
    restaurant_address: string | null; latitude: unknown; longitude: unknown;
};

// Đúng tên trường FoodItemResponse trong ApiService.kt
export function toFoodItemResponse(r: FoodRow) {
    return {
        id: toNum(r.food_item_id),
        foodName: r.name,
        description: r.description,
        soldAmount: toNum(r.sold_amount),
        available: r.available,
        price: toNum(r.price),
        foodCategory: { id: toNum(r.category_id), name: r.category_name },
        restaurant: {
            id: toNum(r.restaurant_id),
            name: r.restaurant_name,
            cldnrUrl: r.restaurant_image,
            address: r.restaurant_address
                ? { name: r.restaurant_address, longitude: toNum(r.longitude), latitude: toNum(r.latitude) }
                : null,
        },
        cldnrUrl: r.image_url,
    };
}