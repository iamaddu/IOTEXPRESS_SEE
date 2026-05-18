package com.example.iotexpress.models

data class CartItem(
    val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val quantity: Int = 1
) {
    fun getTotalPrice(): Double {
        return price * quantity
    }
}