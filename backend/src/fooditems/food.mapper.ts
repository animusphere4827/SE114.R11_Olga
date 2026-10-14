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

// Điểm đánh giá của món = trung bình sao của các đơn có chứa món đó
export const NEARBY_COLS = Prisma.sql`
  f.food_item_id, f.name, f.image_url, f.sold_amount, r.name AS restaurant_name,
  COALESCE(rt.avg_rating, 0) AS avg_rating, COALESCE(rt.cnt, 0) AS rating_count`;

export const NEARBY_FROM = Prisma.sql`
  FROM food_items f
  JOIN restaurants r ON r.restaurant_id = f.restaurant_id
  LEFT JOIN LATERAL (
    SELECT AVG(ra.star) AS avg_rating, COUNT(*) AS cnt
    FROM ratings ra
    JOIN shipping_info_details d ON d.shipping_info_id = ra.shipping_info_id
    WHERE d.food_item_id = f.food_item_id
  ) rt ON TRUE
  WHERE f.available = TRUE`;

export type NearbyRow = {
    food_item_id: bigint; name: string; image_url: string | null; sold_amount: number;
    restaurant_name: string; avg_rating: unknown; rating_count: unknown; distance_km?: unknown;
};

// Đúng tên trường FoodItemNearByResponse trong ApiService.kt
export function toNearby(r: NearbyRow) {
    const km = r.distance_km == null ? 0 : Math.round(Number(r.distance_km) * 10) / 10;
    return {
        foodId: toNum(r.food_item_id),
        name: r.name,
        rating: { avgRating: Math.round(toNum(r.avg_rating) * 10) / 10, number: toNum(r.rating_count) },
        distanceInKm: km,
        distanceInTime: km ? Math.ceil((km / 25) * 60) + 10 : 0, // phút: chạy 25 km/h + 10 phút chuẩn bị
        imgUrl: r.image_url,
        soldAmount: toNum(r.sold_amount),
        restaurantName: r.restaurant_name,
    };
}
