import { Module } from '@nestjs/common';
import { RatingsModule } from '../ratings/ratings.module';
import { FoodItemsController } from './fooditems.controller';
import { FoodItemsService } from './fooditems.service';

@Module({
  imports: [RatingsModule],
  controllers: [FoodItemsController],
  providers: [FoodItemsService],
})
export class FoodItemsModule { }
