import { Controller, Delete, Get, Param, ParseIntPipe, Post, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { qInt } from '../common/serialize';
import { CartService } from './cart.service';
import { ApiDoc, EX } from '../common/api-docs';

@ApiTags('cart')
@ApiBearerAuth()
@Controller('cart')
export class CartController {
  constructor(private readonly cart: CartService) {}

  @ApiDoc('Mọi giỏ của user, tách theo quán', { res: [EX.cart] })
  @Get()
  getAll(@CurrentDbUser() user: User) {
    return this.cart.getAll(user);
  }

  // Khai báo route cố định trước ':restaurantId'
  @ApiDoc('Xóa cả giỏ của 1 quán sau khi đặt đơn', { query: [{ name: 'restaurantId', type: 'number' }] })
  @Delete('ordered')
  clear(@CurrentDbUser() user: User, @Query('restaurantId') restaurantId?: string) {
    return this.cart.clear(user, qInt(restaurantId, -1));
  }

  @ApiDoc('Bỏ 1 món khỏi giỏ', { query: [{ name: 'foodItemId', type: 'number' }] })
  @Delete('item')
  removeItem(@CurrentDbUser() user: User, @Query('foodItemId') foodItemId?: string) {
    return this.cart.removeItem(user, qInt(foodItemId, -1));
  }

  @ApiDoc('Giỏ của 1 quán', { res: EX.cart })
  @Get(':restaurantId')
  getOne(@CurrentDbUser() user: User, @Param('restaurantId', ParseIntPipe) restaurantId: number) {
    return this.cart.getOne(user, restaurantId);
  }

  @ApiDoc('Thêm món vào giỏ', { query: [{ name: 'foodItemId', type: 'number' }, { name: 'amount', type: 'number', desc: '0 = cộng thêm 1; >0 = đặt đúng số lượng' }] })
  @Post()
  add(
    @CurrentDbUser() user: User,
    @Query('foodItemId') foodItemId?: string,
    @Query('amount') amount?: string,
  ) {
    return this.cart.add(user, qInt(foodItemId, -1), qInt(amount, 0));
  }
}
