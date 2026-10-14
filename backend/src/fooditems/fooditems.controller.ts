import { Controller, Get, Param, ParseIntPipe, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { FoodItemsService } from './fooditems.service';
import { Public } from '../auth/public.decorator';

@ApiTags('fooditems')
@ApiBearerAuth()
@Controller('fooditems')
export class FoodItemsController {
    constructor(private readonly foods: FoodItemsService) { }

    @Get()
    list(@Query() q: Record<string, string>) {
        return this.foods.list(q);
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
}
