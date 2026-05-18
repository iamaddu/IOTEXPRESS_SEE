package com.example.iotexpress.repository

import com.example.iotexpress.models.Category
import com.example.iotexpress.models.Product
import com.example.iotexpress.utils.Resource
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ProductRepository {
    private val db = FirebaseFirestore.getInstance()

    suspend fun getAllProducts(): Resource<List<Product>> {
        return try {
            val snapshot = db.collection("products").get().await()
            val products = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(
                    id = doc.id,
                    productId = doc.id
                )
            }
            Resource.Success(products)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to load products")
        }
    }

    // ✅ FIX: Try document lookup first, then fallback to field search
    suspend fun getProductById(productId: String): Resource<Product> {
        return try {
            // Try direct document fetch first (fast)
            val doc = db.collection("products").document(productId).get().await()
            if (doc.exists()) {
                val product = doc.toObject(Product::class.java)
                    ?.copy(id = doc.id, productId = doc.id)
                if (product != null) return Resource.Success(product)
            }

            // Fallback: search by productId field in case IDs differ
            val snapshot = db.collection("products")
                .whereEqualTo("productId", productId)
                .get().await()

            if (!snapshot.isEmpty) {
                val doc2 = snapshot.documents[0]
                val product = doc2.toObject(Product::class.java)
                    ?.copy(id = doc2.id, productId = doc2.id)
                if (product != null) return Resource.Success(product)
            }

            Resource.Error("Product not found")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Error loading product")
        }
    }

    suspend fun getCategories(): Resource<List<Category>> {
        return try {
            val snapshot = db.collection("categories").get().await()
            val categories = snapshot.documents.mapNotNull {
                it.toObject(Category::class.java)
            }
            Resource.Success(categories)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to load categories")
        }
    }

    suspend fun searchProducts(query: String): Resource<List<Product>> {
        return try {
            val allResult = getAllProducts()
            if (allResult is Resource.Success) {
                val filtered = allResult.data.filter {
                    it.name.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
                }
                Resource.Success(filtered)
            } else allResult
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Search failed")
        }
    }

    suspend fun filterByCategory(category: String): Resource<List<Product>> {
        return try {
            val snapshot = db.collection("products")
                .whereEqualTo("category", category)
                .get().await()
            val products = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(id = doc.id, productId = doc.id)
            }
            Resource.Success(products)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Filter failed")
        }
    }
}
