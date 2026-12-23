package com.example.ophelia_phamrsolone.ui

import com.example.ophelia_phamrsolone.BuildConfig
import com.example.ophelia_phamrsolone.api.dto.FoodItemDetailDto
import com.example.ophelia_phamrsolone.api.dto.FoodNearbyDto
import com.example.ophelia_phamrsolone.util.Money

data class HomeFoodUi(
    val id: String, val name: String, val price: Double?,
    val rating: Float, val sold: Int, val imageUrl: String?,
) {
    val priceLabel: String? get() = price?.let { Money.vnd(it) }
}

internal class RestaurantMenu(
    private val name: String = BuildConfig.MENU_RESTAURANT_NAME,
    val restaurantId: Long? = BuildConfig.MENU_RESTAURANT_ID.takeIf { it > 0 },
) {
    fun matches(id: Long?, restaurant: String?): Boolean =
        if (restaurantId != null) restaurantId == id else restaurant?.trim().equals(name.trim(), true)

    fun items(publicItems: List<FoodNearbyDto>, details: List<FoodItemDetailDto>?): List<HomeFoodUi> {
        val byId = publicItems.filter { it.foodId != null }.associateBy { it.foodId }
        if (details == null) {
            // API công khai chỉ trả tên quán, không có mã quán.
            return byId.values.filter { it.restaurantName?.trim().equals(name.trim(), true) }.map {
                HomeFoodUi(it.foodId.toString(), it.name.orEmpty(), it.price,
                    it.rating?.avgRating?.toFloat() ?: 0f, it.soldAmount ?: 0, it.imgUrl)
            }
        }
        return details.filter {
            it.id != null && it.available != false && matches(it.restaurant?.id, it.restaurant?.name)
        }.distinctBy { it.id }.map {
            val summary = byId[it.id]
            HomeFoodUi(it.id.toString(), it.foodName.orEmpty(), it.price,
                summary?.rating?.avgRating?.toFloat() ?: 0f, it.soldAmount ?: 0, it.cldnrUrl ?: summary?.imgUrl)
        }
    }
}

internal fun List<HomeFoodUi>.sortedMenu(tab: Int) = when (tab) {
    1 -> sortedByDescending { it.sold }
    2 -> sortedByDescending { it.rating }
    else -> sortedBy { it.name.lowercase() }
}
