import { Body, Controller, Get, Param, ParseIntPipe, Post, Put, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { Roles } from '../auth/roles.guard';
import { RatingsService } from '../ratings/ratings.service';
import { FoodItemsService } from './fooditems.service';
import { Public } from '../auth/public.decorator';
import { CreateFoodSchema, UpdateFoodSchema, parseBody } from './food-item.dto';

@ApiTags('fooditems')
@ApiBearerAuth()
@Controller('fooditems')
export class FoodItemsController {
    constructor(
        private readonly foods: FoodItemsService,
        private readonly ratings: RatingsService,
    ) { }

    @Get()
    list(@Query() q: Record<string, string>) {
        return this.foods.list(q);
    }

    @Roles('Owner')
    @Post()
    create(@CurrentDbUser() user: User, @Body() body: unknown) {
        return this.foods.create(user, parseBody(CreateFoodSchema, body));
    }

    @Roles('Owner')
    @Put(':id')
    update(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
        return this.foods.update(user, id, parseBody(UpdateFoodSchema, body));
    }

    // App gọi 3 route này KHÔNG gửi token nên để @Public().
    // Phải khai báo TRƯỚC ':id', nếu không "recommended" bị hiểu là id.
    @Public()
    @Get('recommended/bylocation')
    byLocation(@Query() q: Record<string, string>) {
        return this.foods.byLocation(q);
    }

    @Public()
    @Get('recommended/bysoldamount')
    bySoldAmount(@Query() q: Record<string, string>) {
        return this.foods.bySoldAmount(q);
    }

    @Public()
    @Get('recommended/byrating')
    byRating(@Query() q: Record<string, string>) {
        return this.foods.byRating(q);
    }

    @Get(':id')
    getOne(@Param('id', ParseIntPipe) id: number) {
        return this.foods.getById(id);
    }

    @Get(':id/ratings')
    ratingsOfFood(@Param('id', ParseIntPipe) id: number) {
        return this.ratings.forFoodItem(id);
    }

    @Get(':id/ratings/summary')
    ratingSummary(@Param('id', ParseIntPipe) id: number) {
        return this.ratings.summaryForFoodItem(id);
    }
}
