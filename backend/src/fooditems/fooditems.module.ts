import { Module } from '@nestjs/common';
import { FoodItemsController } from './fooditems.controller';
import { FoodItemsService } from './fooditems.service';

@Module({ controllers: [FoodItemsController], providers: [FoodItemsService] })
export class FoodItemsModule { }