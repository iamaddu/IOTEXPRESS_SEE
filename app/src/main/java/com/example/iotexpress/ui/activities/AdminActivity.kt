package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.databinding.ActivityAdminBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.cardAnalytics.setOnClickListener {
            startActivity(Intent(this, AdminAnalyticsActivity::class.java))
        }
        binding.cardManageProducts.setOnClickListener {
            startActivity(Intent(this, AdminProductsActivity::class.java))
        }
        binding.cardApprovals.setOnClickListener {
            startActivity(Intent(this, AdminProductApprovalActivity::class.java))
        }
        binding.cardDemand.setOnClickListener {
            startActivity(Intent(this, AdminProductSearchActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout as Admin?")
                .setPositiveButton("Logout") { _, _ -> logout() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        loadStats()
    }

    private fun loadStats() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val products = db.collection("products").get().await()
                val orders = db.collection("orders").get().await()
                val pending = db.collection("pending_products")
                    .whereEqualTo("status", "pending").get().await()

                val revenue = orders.documents.sumOf { it.getDouble("totalAmount") ?: 0.0 }
                val pendingCount = pending.size()

                withContext(Dispatchers.Main) {
                    binding.tvTotalProducts.text = products.size().toString()
                    binding.tvTotalOrders.text = orders.size().toString()
                    binding.tvTotalRevenue.text = "₹${revenue.toInt()}"

                    if (pendingCount > 0) {
                        binding.tvPendingBadge.visibility = View.VISIBLE
                        binding.tvPendingBadge.text = pendingCount.toString()
                    } else {
                        binding.tvPendingBadge.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvTotalProducts.text = "—"
                    binding.tvTotalOrders.text = "—"
                    binding.tvTotalRevenue.text = "₹—"
                }
            }
        }
    }

    private fun logout() {
        getSharedPreferences("IotExpressPrefs", MODE_PRIVATE).edit().clear().apply()
        FirebaseAuth.getInstance().signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finishAffinity()
    }
}