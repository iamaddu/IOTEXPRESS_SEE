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
import com.example.iotexpress.models.Product
import com.example.iotexpress.repository.ProductRepository
import com.example.iotexpress.ui.adapters.SellerProductAdapter
import com.example.iotexpress.utils.Resource
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class SellerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerDashboardBinding
    private lateinit var adapter: SellerProductAdapter
    private var sortByStock = false
    private var allProducts: List<Product> = emptyList()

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
        binding.btnBack.setOnClickListener { finish() }

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    getSharedPreferences("IotExpressPrefs", MODE_PRIVATE).edit().clear().apply()
                    FirebaseAuth.getInstance().signOut()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finishAffinity()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnAddProduct.setOnClickListener {
            startActivity(Intent(this, AddProductActivity::class.java))
        }

        binding.btnViewOrders.setOnClickListener {
            startActivity(Intent(this, SellerOrdersActivity::class.java))
        }
        binding.btnIncomingOrders.setOnClickListener {
            startActivity(Intent(this, SellerIncomingOrdersActivity::class.java))
        }

        // My Analytics button — Member 4's screen
        binding.btnMyAnalytics.setOnClickListener {
            startActivity(Intent(this, SellerAnalyticsActivity::class.java))
        }

        binding.tvSortLabel.setOnClickListener {
            sortByStock = !sortByStock
            binding.tvSortLabel.text = if (sortByStock) "Sort by name" else "Sort by stock"
            loadProducts()
        }

        // Filter tabs
        binding.btnFilterAll.setOnClickListener { applyFilter("all") }
        binding.btnFilterLowStock.setOnClickListener { applyFilter("low") }
        binding.btnFilterOutOfStock.setOnClickListener { applyFilter("out") }

        adapter = SellerProductAdapter(emptyList()) { product ->
            // Tap on product — open Edit screen (Member 5 feature)
            val docId = product.id.ifEmpty { product.productId }
            val intent = Intent(this, SellerEditProductActivity::class.java).apply {
                putExtra("productId", docId)
                putExtra("name", product.name)
                putExtra("description", product.description)
                putExtra("price", product.price)
                putExtra("mrp", product.originalPrice)
                putExtra("stock", product.stock)
                putExtra("category", product.category)
            }
            startActivity(intent)
        }

        binding.rvProducts.layoutManager = LinearLayoutManager(this)
        binding.rvProducts.adapter = adapter
    }

    private fun applyFilter(filter: String) {
        val filtered = when (filter) {
            "low" -> allProducts.filter { it.stock in 1..9 }
            "out" -> allProducts.filter { it.stock == 0 }
            else -> allProducts
        }
        showProducts(filtered)
    }

    private fun loadProducts() {
        lifecycleScope.launch {
            when (val result = ProductRepository().getAllProducts()) {
                is Resource.Success -> {
                    var products = result.data ?: emptyList()

                    products = if (sortByStock)
                        products.sortedBy { it.stock }
                    else
                        products.sortedBy { it.name }

                    allProducts = products

                    // Stats
                    binding.tvTotalProducts.text = products.size.toString()
                    binding.tvTotalStock.text = products.sumOf { it.stock }.toString()
                    binding.tvTotalValue.text = "₹${products.sumOf { it.price * it.stock }.toInt()}"

                    // Low stock alert
                    val lowStockProducts = products.filter { it.stock < 10 && it.stock > 0 }
                    if (lowStockProducts.isNotEmpty()) {
                        binding.cardLowStock.visibility = View.VISIBLE
                        val names = lowStockProducts.joinToString(", ") { it.name }
                        binding.tvLowStockMsg.text = "Low stock: $names"
                    } else {
                        binding.cardLowStock.visibility = View.GONE
                    }

                    showProducts(products)
                }
                is Resource.Error -> {
                    Toast.makeText(this@SellerDashboardActivity,
                        result.message ?: "Failed to load products", Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }

    private fun showProducts(products: List<Product>) {
        if (products.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.rvProducts.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.rvProducts.visibility = View.VISIBLE
            adapter.updateProducts(products)
        }
    }
}