package com.example.ophelia_phamrsolone.ui

import com.example.ophelia_phamrsolone.api.dto.*
import org.junit.Assert.*
import org.junit.Test

class RestaurantMenuTest {
    private val menu = RestaurantMenu("Kryptchi Seoul", null)

    private fun item(id: Long, shop: String, amount: Double?) = FoodItemDetailDto().apply {
        this.id = id
        foodName = "Bibimbap"
        restaurant = RestaurantDto().apply { name = shop }
        price = amount
        available = true
    }

    @Test fun priceAndRatingJoinByFoodId() {
        val summary = FoodNearbyDto().apply {
            foodId = 7L
            rating = RatingSummaryDto().apply { avgRating = 4.5 }
        }
        val foods = menu.items(listOf(summary), listOf(
            item(3, "Bếp Busan", 50000.0), item(7, "Kryptchi Seoul", 65000.0),
            item(9, "Kryptchi Seoul", 88000.0).apply { available = false }
        ))
        assertEquals("65.000 ₫", foods.single().priceLabel)
        assertEquals(4.5f, foods.single().rating, 0f)
    }

    @Test fun guestOnlySeesThisRestaurantAndNoInventedPrice() {
        val food = FoodNearbyDto().apply { foodId = 2L; restaurantName = "Kryptchi Seoul" }
        val other = FoodNearbyDto().apply { foodId = 3L; restaurantName = "Bếp Busan" }
        assertNull(menu.items(listOf(other, food), null).single().priceLabel)
        food.price = 15000.0
        assertEquals("15.000 ₫", menu.items(listOf(food), null).single().priceLabel)
    }

    @Test fun explicitIdWinsOverName() {
        val selected = RestaurantMenu("Kryptchi Seoul", 4L)
        assertTrue(selected.matches(4L, "Quán đã đổi tên"))
        assertFalse(selected.matches(8L, "Kryptchi Seoul"))
    }

    @Test fun sortingUsesOnlyVisibleItems() {
        val foods = listOf(HomeFoodUi("1","B",null,4f,12,null), HomeFoodUi("2","A",null,5f,5,null))
        assertEquals("2", foods.sortedMenu(0).first().id)
        assertEquals("1", foods.sortedMenu(1).first().id)
        assertEquals("2", foods.sortedMenu(2).first().id)
    }
}
