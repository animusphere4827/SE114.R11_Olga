import { Controller, Delete, Get, Param, ParseIntPipe, Post, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { qInt } from '../common/serialize';
import { CartService } from './cart.service';

@ApiTags('cart')
@ApiBearerAuth()
@Controller('cart')
export class CartController {
  constructor(private readonly cart: CartService) {}

  @Get()
  getAll(@CurrentDbUser() user: User) {
    return this.cart.getAll(user);
  }

  // Khai báo route cố định trước ':restaurantId'
  @Delete('ordered')
  clear(@CurrentDbUser() user: User, @Query('restaurantId') restaurantId?: string) {
    return this.cart.clear(user, qInt(restaurantId, -1));
  }

  @Delete('item')
  removeItem(@CurrentDbUser() user: User, @Query('foodItemId') foodItemId?: string) {
    return this.cart.removeItem(user, qInt(foodItemId, -1));
  }

  @Get(':restaurantId')
  getOne(@CurrentDbUser() user: User, @Param('restaurantId', ParseIntPipe) restaurantId: number) {
    return this.cart.getOne(user, restaurantId);
  }

  @Post()
  add(
    @CurrentDbUser() user: User,
    @Query('foodItemId') foodItemId?: string,
    @Query('amount') amount?: string,
  ) {
    return this.cart.add(user, qInt(foodItemId, -1), qInt(amount, 0));
  }
}
