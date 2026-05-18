package com.example.iotexpress.repository

import com.example.iotexpress.models.Order
import com.example.iotexpress.utils.Resource
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class OrderRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val ordersCollection = db.collection("orders")

    suspend fun placeOrder(order: Order): Resource<String> {
        return try {
            val user = auth.currentUser ?: return Resource.Error("User not logged in")
            val orderWithDetails = order.copy(
                userId = user.uid,
                userName = user.displayName ?: "User",
                userEmail = user.email ?: "",
                orderDate = Timestamp.now()
            )
            val docRef = ordersCollection.add(orderWithDetails).await()
            Resource.Success(docRef.id)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to place order")
        }
    }

    suspend fun getUserOrders(): Resource<List<Order>> {
        return try {
            val user = auth.currentUser ?: return Resource.Error("User not logged in")
            val snapshot = ordersCollection
                .whereEqualTo("userId", user.uid)
                .orderBy("orderDate", Query.Direction.DESCENDING)
                .get()
                .await()
            val orders = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Order::class.java)?.copy(orderId = doc.id)
            }
            Resource.Success(orders)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to load orders")
        }
    }
}