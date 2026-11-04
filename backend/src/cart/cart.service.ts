import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import type { User } from '../generated/prisma/client';
import { Prisma } from '../generated/prisma/client';
import { PrismaService } from '../prisma/prisma.service';
import { FOOD_SELECT, FoodRow, toFoodItemResponse } from '../fooditems/food.mapper';

type CartLine = { restaurant_id: bigint; food_item_id: bigint; quantity: number };

/**
 * Giỏ hàng tách theo nhà hàng: mỗi cặp (user, restaurant) là một dòng carts,
 * các món nằm ở cart_items. Mỗi giỏ sau này thành một đơn riêng.
 */
@Injectable()
export class CartService {
  constructor(private readonly prisma: PrismaService) { }

  /** GET cart: mọi giỏ của user, dạng List<CartItem> */
  async getAll(user: User) {
    return this.load(user, null);
  }

  /** GET cart/:restaurantId: giỏ của một quán, dạng CartItem */
  async getOne(user: User, restaurantId: number) {
    const [cart] = await this.load(user, restaurantId);
    if (!cart) throw new NotFoundException('Giỏ hàng của quán này đang trống');
    return cart;
  }

  /**
   * POST cart?foodItemId&amount
   * amount = 0: cộng thêm 1 (màn chi tiết món gửi 0)
   * amount > 0: đặt đúng số lượng (màn xác nhận đơn gửi số mới)
   */
  async add(user: User, foodItemId: number, amount: number) {
    if (!Number.isInteger(foodItemId) || foodItemId <= 0) throw new BadRequestException('Thiếu foodItemId');
    if (!Number.isInteger(amount) || amount < 0) throw new BadRequestException('amount không hợp lệ');

    const food = await this.prisma.food_items.findUnique({ where: { food_item_id: BigInt(foodItemId) } });
    if (!food) throw new NotFoundException('Không tìm thấy món');
    if (!food.available) throw new BadRequestException('Món đang tạm hết');

    await this.prisma.$transaction(async (tx) => {
      const [cart] = await tx.$queryRaw<{ cart_id: bigint }[]>`
        INSERT INTO carts (user_id, restaurant_id) VALUES (${user.user_id}, ${food.restaurant_id})
        ON CONFLICT (user_id, restaurant_id) DO UPDATE SET user_id = EXCLUDED.user_id
        RETURNING cart_id`;
      const addOne = amount === 0;
      await tx.$executeRaw`
        INSERT INTO cart_items (cart_id, food_item_id, quantity)
        VALUES (${cart.cart_id}, ${food.food_item_id}, ${addOne ? 1 : amount})
        ON CONFLICT (cart_id, food_item_id) DO UPDATE
        SET quantity = CASE WHEN ${addOne} THEN cart_items.quantity + 1 ELSE EXCLUDED.quantity END`;
    });
  }

  /** DELETE cart/item?foodItemId: bỏ một món khỏi giỏ (app mới dùng khi giảm về 0) */
  async removeItem(user: User, foodItemId: number) {
    if (!Number.isInteger(foodItemId) || foodItemId <= 0) throw new BadRequestException('Thiếu foodItemId');
    await this.prisma.$executeRaw`
      DELETE FROM cart_items ci USING carts c
      WHERE ci.cart_id = c.cart_id AND c.user_id = ${user.user_id}
        AND ci.food_item_id = ${foodItemId}::bigint`;
    // Giỏ không còn món nào thì xóa luôn
    await this.prisma.$executeRaw`
      DELETE FROM carts c WHERE c.user_id = ${user.user_id}
        AND NOT EXISTS (SELECT 1 FROM cart_items ci WHERE ci.cart_id = c.cart_id)`;
  }

  /** DELETE cart/ordered?restaurantId: xóa cả giỏ của một quán (cart_items tự xóa theo CASCADE) */
  async clear(user: User, restaurantId: number) {
    if (!Number.isInteger(restaurantId) || restaurantId <= 0) throw new BadRequestException('Thiếu restaurantId');
    await this.prisma.carts.deleteMany({
      where: { user_id: user.user_id, restaurant_id: BigInt(restaurantId) },
    });
  }

  private async load(user: User, restaurantId: number | null) {
    const lines = await this.prisma.$queryRaw<CartLine[]>`
      SELECT c.restaurant_id, ci.food_item_id, ci.quantity
      FROM carts c JOIN cart_items ci ON ci.cart_id = c.cart_id
      WHERE c.user_id = ${user.user_id}
        ${restaurantId === null ? Prisma.empty : Prisma.sql`AND c.restaurant_id = ${restaurantId}::bigint`}
      ORDER BY c.created_at, ci.food_item_id`;
    if (!lines.length) return [];

    const ids = [...new Set(lines.map((l) => l.food_item_id))];
    const foods = await this.prisma.$queryRaw<FoodRow[]>`
      ${FOOD_SELECT} WHERE f.food_item_id IN (${Prisma.join(ids)})`;
    const foodById = new Map(foods.map((f) => [String(f.food_item_id), toFoodItemResponse(f)]));

    // Gom theo nhà hàng, đúng tên trường CartItem trong ApiService.kt
    const carts = new Map<string, { restaurant: unknown; orderDetails: unknown[]; totalAmount: number }>();
    for (const line of lines) {
      const foodItem = foodById.get(String(line.food_item_id));
      if (!foodItem) continue;
      const key = String(line.restaurant_id);
      let cart = carts.get(key);
      if (!cart) {
        cart = { restaurant: foodItem.restaurant, orderDetails: [], totalAmount: 0 };
        carts.set(key, cart);
      }
      cart.orderDetails.push({ foodItem, amount: line.quantity });
      cart.totalAmount += foodItem.price * line.quantity;
    }
    // Làm tròn để tránh số lẻ kiểu 89999.99999 khi cộng giá
    return [...carts.values()].map((c) => ({ ...c, totalAmount: Math.round(c.totalAmount) }));
  }
}
