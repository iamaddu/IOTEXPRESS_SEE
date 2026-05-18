package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.ActivitySellerDashboardBinding
import com.example.iotexpress.repository.ProductRepository
import com.example.iotexpress.ui.adapters.SellerProductAdapter
import com.example.iotexpress.utils.Resource
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class SellerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerDashboardBinding
    private lateinit var adapter: SellerProductAdapter
    private var sortByStock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySellerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupUI()
        loadProducts()
    }

    override fun onResume() {
        super.onResume()
        loadProducts()
    }

    private fun setupUI() {
        // ✅ Back button
        binding.btnBack.setOnClickListener { finish() }

        // ✅ Logout button
        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    getSharedPreferences("IotExpressPrefs", MODE_PRIVATE)
                        .edit().clear().apply()
                    FirebaseAuth.getInstance().signOut()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finishAffinity()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // ✅ Add product
        binding.btnAddProduct.setOnClickListener {
            startActivity(Intent(this, AddProductActivity::class.java))
        }

        // ✅ View orders (goes to order history)
        binding.btnViewOrders.setOnClickListener {
            startActivity(Intent(this, SellerOrdersActivity::class.java))
        }

        // ✅ Sort toggle
        binding.tvSortLabel.setOnClickListener {
            sortByStock = !sortByStock
            binding.tvSortLabel.text = if (sortByStock) "Sort by name" else "Sort by stock"
            loadProducts()
        }

        adapter = SellerProductAdapter(emptyList()) { product ->
            // Tap on product — show quick options
            AlertDialog.Builder(this)
                .setTitle(product.name)
                .setItems(arrayOf("View Details", "Update Stock")) { _, which ->
                    when (which) {
                        0 -> Toast.makeText(this, "${product.name} — Stock: ${product.stock} | Price: ₹${product.price.toInt()}", Toast.LENGTH_LONG).show()
                        1 -> showUpdateStockDialog(product.id.ifEmpty { product.productId }, product.name, product.stock)
                    }
                }
                .show()
        }

        binding.rvProducts.layoutManager = LinearLayoutManager(this)
        binding.rvProducts.adapter = adapter
    }

    private fun showUpdateStockDialog(productId: String, name: String, currentStock: Int) {
        val input = android.widget.EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentStock.toString())
            setPadding(40, 20, 40, 20)
        }
        AlertDialog.Builder(this)
            .setTitle("Update Stock — $name")
            .setMessage("Current stock: $currentStock units")
            .setView(input)
            .setPositiveButton("Update") { _, _ ->
                val newStock = input.text.toString().toIntOrNull()
                if (newStock != null && newStock >= 0) {
                    updateStock(productId, newStock)
                } else {
                    Toast.makeText(this, "Enter a valid number", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateStock(productId: String, newStock: Int) {
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("products")
            .document(productId)
            .update("stock", newStock)
            .addOnSuccessListener {
                Toast.makeText(this, "Stock updated to $newStock units", Toast.LENGTH_SHORT).show()
                loadProducts()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to update stock", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadProducts() {
        lifecycleScope.launch {
            when (val result = ProductRepository().getAllProducts()) {
                is Resource.Success -> {
                    var products = result.data ?: emptyList()

                    // Sort if needed
                    products = if (sortByStock)
                        products.sortedBy { it.stock }
                    else
                        products.sortedBy { it.name }

                    // Stats
                    binding.tvTotalProducts.text = products.size.toString()
                    binding.tvTotalStock.text = products.sumOf { it.stock }.toString()
                    binding.tvTotalValue.text = "₹${products.sumOf { it.price * it.stock }.toInt()}"

                    // Low stock alert — products with < 10 units
                    val lowStockProducts = products.filter { it.stock < 10 && it.stock > 0 }
                    if (lowStockProducts.isNotEmpty()) {
                        binding.cardLowStock.visibility = View.VISIBLE
                        val names = lowStockProducts.joinToString(", ") { it.name }
                        binding.tvLowStockMsg.text = "Low stock: $names"
                    } else {
                        binding.cardLowStock.visibility = View.GONE
                    }

                    if (products.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.rvProducts.visibility = View.GONE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                        binding.rvProducts.visibility = View.VISIBLE
                        adapter.updateProducts(products)
                    }
                }
                is Resource.Error -> {
                    Toast.makeText(this@SellerDashboardActivity,
                        result.message ?: "Failed to load products", Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }
}
