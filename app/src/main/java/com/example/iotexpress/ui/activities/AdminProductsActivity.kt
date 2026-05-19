package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.ActivityAdminProductBinding
import com.example.iotexpress.models.Product
import com.example.iotexpress.ui.adapters.AdminProductAdapter
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AdminProductsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminProductBinding
    private val db = FirebaseFirestore.getInstance()
    private val productList = mutableListOf<Product>()
    private lateinit var adapter: AdminProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AdminProductAdapter(
            products = productList,
            onEditClick = { product ->
                val intent = Intent(this, AdminEditProductActivity::class.java)
                intent.putExtra("productId", product.id)
                startActivity(intent)
            },
            onDeleteClick = { product -> confirmDelete(product) }
        )

        binding.recyclerProducts.layoutManager = LinearLayoutManager(this)
        binding.recyclerProducts.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddProduct.setOnClickListener {
            startActivity(Intent(this, AddProductActivity::class.java))
        }

        loadProducts()
    }

    override fun onResume() {
        super.onResume()
        loadProducts()
    }

    private fun loadProducts() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = db.collection("products").get().await()
                val fetched = mutableListOf<Product>()
                for (doc in snapshot.documents) {
                    val product = doc.toObject(Product::class.java)
                    if (product != null) {
                        product.id = doc.id
                        fetched.add(product)
                    }
                }
                withContext(Dispatchers.Main) {
                    productList.clear()
                    productList.addAll(fetched)
                    adapter.updateProducts(productList)
                    binding.tvEmpty.visibility =
                        if (productList.isEmpty()) View.VISIBLE else View.GONE
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvEmpty.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun confirmDelete(product: Product) {
        AlertDialog.Builder(this)
            .setTitle("Delete Product")
            .setMessage("Delete \"${product.name}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        db.collection("products").document(product.id).delete().await()
                        withContext(Dispatchers.Main) { loadProducts() }
                    } catch (e: Exception) {
                        // handle silently
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}