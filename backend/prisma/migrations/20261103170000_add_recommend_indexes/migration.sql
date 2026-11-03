-- B07: index cho API gợi ý
CREATE INDEX "idx_food_items_sold" ON "food_items"("sold_amount" DESC, "food_item_id");
CREATE INDEX "idx_restaurants_location" ON "restaurants"("latitude", "longitude");