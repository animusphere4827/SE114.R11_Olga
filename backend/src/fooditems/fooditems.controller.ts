import { Controller, Get, Param, ParseIntPipe, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { FoodItemsService } from './fooditems.service';
import { Public } from '../auth/public.decorator';

//@Public()  // <--- để không cần token
@ApiTags('fooditems')
@ApiBearerAuth()
@Controller('fooditems')
export class FoodItemsController {
    constructor(private readonly foods: FoodItemsService) { }
    //@Public()
    @Get()
    list(@Query() q: Record<string, string>) {
        return this.foods.list(q);
    }

    // Lượt sau thêm recommended/* PHÍA TRÊN route này
    //@Public()
    @Get(':id')
    getOne(@Param('id', ParseIntPipe) id: number) {
        return this.foods.getById(id);
    }
}