import { Controller, Get, Param, ParseIntPipe } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { RatingsService } from './ratings.service';

@ApiTags('restaurants')
@ApiBearerAuth()
@Controller('restaurants')
export class RestaurantsController {
  constructor(private readonly ratings: RatingsService) {}

  /** Màn "Đánh giá" của chủ quán */
  @Get(':restaurantId/ratings')
  ratingsOfRestaurant(@Param('restaurantId', ParseIntPipe) restaurantId: number) {
    return this.ratings.forRestaurant(restaurantId);
  }
}
