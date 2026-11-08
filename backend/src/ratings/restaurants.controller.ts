import { Controller, Get, Param, ParseIntPipe } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { RatingsService } from './ratings.service';
import { ApiDoc } from '../common/api-docs';

@ApiTags('restaurants')
@ApiBearerAuth()
@Controller('restaurants')
export class RestaurantsController {
  constructor(private readonly ratings: RatingsService) {}

  /** Màn "Đánh giá" của chủ quán */
  @ApiDoc('Đánh giá của quán', { res: [{ userName: 'Khach hang mau', userPfp: null, star: 5, comment: 'Ngon' }] })
  @Get(':restaurantId/ratings')
  ratingsOfRestaurant(@Param('restaurantId', ParseIntPipe) restaurantId: number) {
    return this.ratings.forRestaurant(restaurantId);
  }
}
