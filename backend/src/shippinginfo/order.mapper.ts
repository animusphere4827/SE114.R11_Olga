import type {
  restaurants,
  shipping_info,
  shipping_info_details,
  User,
  payments,
} from '../generated/prisma/client';
import { toLocalDateTime, toNum } from '../common/serialize';
import { toFoodItemResponse, type FoodRow } from '../fooditems/food.mapper';
import { toUserInfo } from '../users/users.service';

export type OrderWithRelations = shipping_info & {
  users: User;
  restaurants: restaurants;
  shipping_info_details: shipping_info_details[];
  payments: payments | null;
};

export const ORDER_INCLUDE = { users: true, restaurants: true, shipping_info_details: true, payments: true } as const;

/** Đúng tên trường Restaurant trong ApiService.kt */
export function toRestaurantDto(r: restaurants) {
  return {
    id: toNum(r.restaurant_id),
    name: r.name,
    cldnrUrl: r.image_url,
    address: r.address
      ? { name: r.address, longitude: toNum(r.longitude), latitude: toNum(r.latitude) }
      : null,
  };
}

/** Đúng tên trường ShippingInfo trong ApiService.kt */
export function toShippingInfo(o: OrderWithRelations, foods: Map<string, FoodRow>) {
  return {
    id: toNum(o.shipping_info_id),
    orderTime: toLocalDateTime(o.order_time),
    arrivedTime: toLocalDateTime(o.arrived_time),
    totalPrice: toNum(o.total_price),
    userNote: o.user_note ?? '',
    restaurant: toRestaurantDto(o.restaurants),
    status: o.status,
    paymentMethod: o.payment_method,
    paymentStatus: o.payments?.status ?? null,
    address: { name: o.address_name, longitude: toNum(o.longitude), latitude: toNum(o.latitude) },
    shippingInfoDetails: o.shipping_info_details.flatMap((d) => {
      const row = foods.get(String(d.food_item_id));
      if (!row) return [];
      // Giữ tên và giá lúc đặt, không lấy giá hiện tại của món
      const foodItem = {
        ...toFoodItemResponse(row),
        foodName: d.food_name_snapshot,
        price: toNum(d.unit_price),
      };
      return [{ foodItem, amount: d.quantity }];
    }),
    user: toUserInfo(o.users),
  };
}
