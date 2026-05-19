package com.example.iotexpress.models

data class Product(
    var id: String = "",
    val productId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val imageUrl: String = "",
    val stock: Int = 0,
    val rating: Float = 0f,
    val ratingCount: Int = 0,
    val deliveryTime: String = "30 mins",
    val isAvailable: Boolean = true
) {
    fun getDiscountPercentage(): Int {
        if (originalPrice <= 0 || originalPrice <= price) return 0
        return ((originalPrice - price) / originalPrice * 100).toInt()
    }
}
