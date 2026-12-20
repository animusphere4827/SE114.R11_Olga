import type { ExecutionContext } from '@nestjs/common';
import type { User } from '../src/generated/prisma/client';
import type { FoodRow } from '../src/fooditems/food.mapper';

/** User giả dùng chung cho các test (chỉ các trường service đọc tới). */
export function makeUser(over: Partial<User> = {}): User {
  return {
    user_id: 1n,
    supabase_uid: 'uid-1',
    phone_number: '0900000001',
    full_name: 'Khach Test',
    role: 'User',
    profile_image_url: null,
    ...over,
  } as unknown as User;
}

/** ExecutionContext tối thiểu cho guard: chỉ có request HTTP + handler/class. */
export function httpContext(req: Record<string, unknown>): ExecutionContext {
  return {
    switchToHttp: () => ({ getRequest: () => req }),
    getHandler: () => function handler() {},
    getClass: () => class Ctrl {},
  } as unknown as ExecutionContext;
}

/** Bắt lỗi của promise để kiểm tra kiểu exception + mã HTTP. */
export async function statusOf(p: Promise<unknown> | (() => unknown)): Promise<number | 'ok'> {
  try {
    await (typeof p === 'function' ? p() : p);
    return 'ok';
  } catch (e) {
    const s = (e as { getStatus?: () => number }).getStatus?.();
    if (s === undefined) throw e;
    return s;
  }
}

/** Dòng kết quả FOOD_SELECT giả. */
export function foodRow(over: Partial<FoodRow> = {}): FoodRow {
  return {
    food_item_id: 3n, name: 'Com suon', description: null, sold_amount: 12, available: true, price: '45000',
    image_url: null, category_id: 1n, category_name: 'Com',
    restaurant_id: 1n, restaurant_name: 'Quan A', restaurant_image: null,
    restaurant_address: 'Thu Duc', latitude: '10.87', longitude: '106.8',
    ...over,
  };
}
