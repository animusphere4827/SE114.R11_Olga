import { Body, Controller, Get, Param, ParseIntPipe, Post, Put, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { Roles } from '../auth/roles.guard';
import { RatingsService } from '../ratings/ratings.service';
import { FoodItemsService } from './fooditems.service';
import { Public } from '../auth/public.decorator';
import { CreateFoodSchema, UpdateFoodSchema, parseBody } from './food-item.dto';
import { ApiDoc, EX, Q } from '../common/api-docs';

@ApiTags('fooditems')
@ApiBearerAuth()
@Controller('fooditems')
export class FoodItemsController {
    constructor(
        private readonly foods: FoodItemsService,
        private readonly ratings: RatingsService,
    ) { }

    @ApiDoc('Danh sách món (lọc + phân trang)', { query: [...Q.PAGE, { name: 'categoryId', type: 'number' }, { name: 'restaurantId', type: 'number' }, { name: 'nameContains' }, { name: 'isAvailableOnly', type: 'boolean' }, { name: 'priceLowerThan', type: 'number' }, { name: 'priceHigherThan', type: 'number' }, { name: 'sortBy' }], res: [EX.food] })
    @Get()
    list(@Query() q: Record<string, string>) {
        return this.foods.list(q);
    }

    @ApiDoc('Owner thêm món cho quán của mình', { body: EX.foodBody, res: EX.food })
    @Roles('Owner')
    @Post()
    create(@CurrentDbUser() user: User, @Body() body: unknown) {
        return this.foods.create(user, parseBody(CreateFoodSchema, body));
    }

    @ApiDoc('Owner sửa món, gửi trường nào sửa trường đó', { body: { price: 50000, available: false }, res: EX.food })
    @Roles('Owner')
    @Put(':id')
    update(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
        return this.foods.update(user, id, parseBody(UpdateFoodSchema, body));
    }

    // App gọi 3 route này KHÔNG gửi token nên để @Public().
    // Phải khai báo TRƯỚC ':id', nếu không "recommended" bị hiểu là id.
    @ApiDoc('Món gần vị trí', { query: [{ name: 'latitude', type: 'number' }, { name: 'longitude', type: 'number' }, ...Q.PAGE] })
    @Public()
    @Get('recommended/bylocation')
    byLocation(@Query() q: Record<string, string>) {
        return this.foods.byLocation(q);
    }

    @ApiDoc('Món bán chạy', { query: Q.PAGE })
    @Public()
    @Get('recommended/bysoldamount')
    bySoldAmount(@Query() q: Record<string, string>) {
        return this.foods.bySoldAmount(q);
    }

    @ApiDoc('Món đánh giá cao', { query: Q.PAGE })
    @Public()
    @Get('recommended/byrating')
    byRating(@Query() q: Record<string, string>) {
        return this.foods.byRating(q);
    }

    @ApiDoc('Chi tiết món', { res: EX.food })
    @Get(':id')
    getOne(@Param('id', ParseIntPipe) id: number) {
        return this.foods.getById(id);
    }

    @ApiDoc('Đánh giá của món')
    @Get(':id/ratings')
    ratingsOfFood(@Param('id', ParseIntPipe) id: number) {
        return this.ratings.forFoodItem(id);
    }

    @ApiDoc('Điểm trung bình và số lượt đánh giá của món')
    @Get(':id/ratings/summary')
    ratingSummary(@Param('id', ParseIntPipe) id: number) {
        return this.ratings.summaryForFoodItem(id);
    }
}
