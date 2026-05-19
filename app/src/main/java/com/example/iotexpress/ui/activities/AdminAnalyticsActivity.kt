package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivityAdminAnalyticsBinding
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AdminAnalyticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminAnalyticsBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminAnalyticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.rvTopProducts.layoutManager = LinearLayoutManager(this)
        loadAnalytics()
    }

    private fun loadAnalytics() {
        binding.progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val orders = db.collection("orders").get().await()

                var totalRevenue = 0.0
                var acceptedCount = 0
                var rejectedCount = 0
                var codCount = 0
                var onlineCount = 0
                val productSales = mutableMapOf<String, Int>()

                for (doc in orders.documents) {
                    val total = doc.getDouble("totalAmount") ?: 0.0
                    totalRevenue += total
                    when (doc.getString("status")) {
                        "Accepted" -> acceptedCount++
                        "Rejected" -> rejectedCount++
                    }
                    when (doc.getString("paymentMethod")) {
                        "COD" -> codCount++
                        else -> onlineCount++
                    }
                    @Suppress("UNCHECKED_CAST")
                    val items = doc.get("items") as? List<Map<String, Any>> ?: continue
                    for (item in items) {
                        val name = item["name"] as? String ?: continue
                        val qty = (item["quantity"] as? Long)?.toInt() ?: 1
                        productSales[name] = (productSales[name] ?: 0) + qty
                    }
                }

                val totalOrders = orders.size()
                val avgOrder = if (totalOrders > 0) totalRevenue / totalOrders else 0.0
                val topProducts = productSales.entries
                    .sortedByDescending { it.value }
                    .take(10)
                    .map { it.key to it.value }

                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.tvStatTotalOrders.text = totalOrders.toString()
                    binding.tvStatRevenue.text = "₹${totalRevenue.toInt()}"
                    binding.tvStatAccepted.text = acceptedCount.toString()
                    binding.tvStatRejected.text = rejectedCount.toString()
                    binding.tvStatAvgOrder.text = "₹${avgOrder.toInt()}"
                    binding.tvCodCount.text = codCount.toString()
                    binding.tvOnlineCount.text = onlineCount.toString()
                    binding.rvTopProducts.adapter = TopProductsAdapter(topProducts)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                }
            }
        }
    }
}

class TopProductsAdapter(private val items: List<Pair<String, Int>>) :
    RecyclerView.Adapter<TopProductsAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvRank: TextView = view.findViewById(R.id.tvRank)
        val tvName: TextView = view.findViewById(R.id.tvTopName)
        val tvCount: TextView = view.findViewById(R.id.tvTopCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_top_product, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val (name, count) = items[position]
        holder.tvRank.text = "#${position + 1}"
        holder.tvName.text = name
        holder.tvCount.text = "$count sold"
    }

    override fun getItemCount() = items.size
}