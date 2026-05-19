package com.example.iotexpress.repository

import com.example.iotexpress.models.CartItem
import com.example.iotexpress.utils.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class CartRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun getCartCollection() = auth.currentUser?.uid?.let { uid ->
        db.collection("carts").document(uid).collection("items")
    }

    suspend fun addToCart(cartItem: CartItem): Resource<Boolean> {
        return try {
            val collection = getCartCollection() ?: return Resource.Error("User not logged in")

            val existingItem = collection.document(cartItem.productId).get().await()
            if (existingItem.exists()) {
                val currentQuantity = existingItem.getLong("quantity")?.toInt() ?: 0
                collection.document(cartItem.productId)
                    .update("quantity", currentQuantity + 1).await()
            } else {
                collection.document(cartItem.productId).set(cartItem).await()
            }
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to add to cart")
        }
    }

    suspend fun getCartItems(): Resource<List<CartItem>> {
        return try {
            val collection = getCartCollection() ?: return Resource.Error("User not logged in")
            val snapshot = collection.get().await()
            val items = snapshot.documents.mapNotNull { it.toObject(CartItem::class.java) }
            Resource.Success(items)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to load cart")
        }
    }

    suspend fun updateQuantity(productId: String, quantity: Int): Resource<Boolean> {
        return try {
            val collection = getCartCollection() ?: return Resource.Error("User not logged in")
            if (quantity <= 0) {
                collection.document(productId).delete().await()
            } else {
                collection.document(productId).update("quantity", quantity).await()
            }
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to update")
        }
    }

    suspend fun removeFromCart(productId: String): Resource<Boolean> {
        return try {
            val collection = getCartCollection() ?: return Resource.Error("User not logged in")
            collection.document(productId).delete().await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to remove")
        }
    }

    suspend fun clearCart(): Resource<Boolean> {
        return try {
            val collection = getCartCollection() ?: return Resource.Error("User not logged in")
            val snapshot = collection.get().await()
            for (doc in snapshot.documents) {
                doc.reference.delete().await()
            }
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to clear cart")
        }
    }
}