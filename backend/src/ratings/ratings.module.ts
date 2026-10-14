import { Module } from '@nestjs/common';
import { RatingsService } from './ratings.service';
import { RestaurantsController } from './restaurants.controller';

@Module({
  controllers: [RestaurantsController],
  providers: [RatingsService],
  exports: [RatingsService],
})
export class RatingsModule {}
