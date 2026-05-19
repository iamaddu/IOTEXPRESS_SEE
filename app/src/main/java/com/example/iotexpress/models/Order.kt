package com.example.iotexpress.models

import com.google.firebase.Timestamp

data class Order(
    val orderId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val items: List<CartItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val deliveryAddress: String = "",
    val phoneNumber: String = "",
    val status: String = "Placed",
    val paymentMethod: String = "COD",
    val estimatedDelivery: String = "30-45 mins",
    val orderDate: Timestamp = Timestamp.now(),
    val timestamp: Long = 0L
) {
    constructor() : this("", "", "", "", emptyList(), 0.0, "", "", "Placed", "COD", "30-45 mins", Timestamp.now(), 0L)
}
