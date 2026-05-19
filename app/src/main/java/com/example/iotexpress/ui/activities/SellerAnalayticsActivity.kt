package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.iotexpress.databinding.ActivitySellerAnalyticsBinding
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class SellerAnalyticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerAnalyticsBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySellerAnalyticsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        loadAnalytics()
    }

    private fun loadAnalytics() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val snapshot = db.collection("orders").get().await()

                var totalEarnings = 0.0
                var thisMonthEarnings = 0.0
                var totalOrders = 0
                val productCount = mutableMapOf<String, Int>()
                val productNames = mutableMapOf<String, String>()
                val weekOrderCount = mutableMapOf<Int, Int>()

                val now = Calendar.getInstance()
                val currentMonth = now.get(Calendar.MONTH)
                val currentYear = now.get(Calendar.YEAR)

                for (doc in snapshot.documents) {
                    val amount = (doc.getDouble("totalAmount") ?: 0.0)
                    totalEarnings += amount
                    totalOrders++

                    // This month
                    val ts = doc.getTimestamp("orderDate")
                    if (ts != null) {
                        val cal = Calendar.getInstance()
                        cal.time = ts.toDate()
                        if (cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear) {
                            thisMonthEarnings += amount
                        }
                        // Week grouping — last 4 weeks
                        val weekOfYear = cal.get(Calendar.WEEK_OF_YEAR)
                        val currentWeek = now.get(Calendar.WEEK_OF_YEAR)
                        val diff = currentWeek - weekOfYear
                        if (diff in 0..3) {
                            weekOrderCount[diff] = (weekOrderCount[diff] ?: 0) + 1
                        }
                    }

                    // Top products
                    val items = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
                    for (item in items) {
                        val pid = item["productId"] as? String ?: continue
                        val pname = item["name"] as? String ?: "Unknown"
                        productCount[pid] = (productCount[pid] ?: 0) + 1
                        productNames[pid] = pname
                    }
                }

                val avgOrder = if (totalOrders > 0) totalEarnings / totalOrders else 0.0

                // Stat cards
                binding.tvTotalEarnings.text = "₹${totalEarnings.toInt()}"
                binding.tvThisMonth.text = "₹${thisMonthEarnings.toInt()}"
                binding.tvTotalOrders.text = totalOrders.toString()
                binding.tvAvgOrder.text = "₹${avgOrder.toInt()}"

                // Top 5 products
                val top5 = productCount.entries
                    .sortedByDescending { it.value }
                    .take(5)

                val sb = StringBuilder()
                top5.forEachIndexed { index, entry ->
                    val name = productNames[entry.key] ?: entry.key
                    sb.append("${index + 1}. $name — ${entry.value} units\n")
                }
                binding.tvTopProducts.text = if (sb.isNotEmpty()) sb.toString().trimEnd() else "No data yet"

                // Weekly bars (last 4 weeks, week 0 = this week)
                val maxWeek = (weekOrderCount.values.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
                val weekViews = listOf(
                    Pair(binding.progressWeek1, binding.tvWeek1),
                    Pair(binding.progressWeek2, binding.tvWeek2),
                    Pair(binding.progressWeek3, binding.tvWeek3),
                    Pair(binding.progressWeek4, binding.tvWeek4)
                )
                for (i in 0..3) {
                    val count = weekOrderCount[i] ?: 0
                    val (progress, label) = weekViews[i]
                    progress.max = maxWeek.toInt()
                    progress.progress = count
                    label.text = "Week ${i + 1}: $count orders"
                }

                // Share button
                val topProduct = top5.firstOrNull()?.let { productNames[it.key] } ?: "N/A"
                val summary = "My Sales This Month:\nOrders: $totalOrders\nRevenue: ₹${thisMonthEarnings.toInt()}\nTop Product: $topProduct"
                binding.btnShareReport.setOnClickListener {
                    startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            },
                            "Share Report"
                        )
                    )
                }

                binding.progressBar.visibility = View.GONE

            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@SellerAnalyticsActivity, "Failed to load analytics: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}