package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.example.iotexpress.databinding.ActivityAdminBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // ✅ FIX: View Orders goes to ALL ORDERS page, NOT seller dashboard
        binding.cardSellers.setOnClickListener {
            startActivity(Intent(this, SellerOrdersActivity::class.java))
        }

        // ✅ Demand Insights
        binding.cardDemand.setOnClickListener {
            startActivity(Intent(this, DemandInsightsActivity::class.java))
        }

        binding.cardAnalytics.setOnClickListener {
            startActivity(
                Intent(this, AdminAnalyticsActivity::class.java)
            )
        }

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout as Admin?")
                .setPositiveButton("Logout") { _, _ -> logout() }
                .setNegativeButton("Cancel", null)
                .show()
        }

        loadStats()
    }

    private fun logout() {
        getSharedPreferences("IotExpressPrefs", MODE_PRIVATE).edit().clear().apply()
        FirebaseAuth.getInstance().signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finishAffinity()
    }

    private fun loadStats() {
        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val products = db.collection("products").get().await()
                val orders = db.collection("orders").get().await()

                binding.tvTotalProducts.text = products.size().toString()
                binding.tvTotalOrders.text = orders.size().toString()

                val revenue = orders.documents.sumOf {
                    it.getDouble("totalAmount") ?: 0.0
                }
                binding.tvTotalRevenue.text = "₹${revenue.toInt()}"

            } catch (e: Exception) {
                binding.tvTotalProducts.text = "0"
                binding.tvTotalOrders.text = "0"
                binding.tvTotalRevenue.text = "₹0"
            }
        }
    }
}
