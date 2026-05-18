package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.ActivityDemandInsightsBinding
import com.example.iotexpress.ui.adapters.DemandAdapter
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class DemandInsightsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDemandInsightsBinding
    private lateinit var adapter: DemandAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDemandInsightsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = DemandAdapter(emptyList())
        binding.rvDemand.layoutManager = LinearLayoutManager(this)
        binding.rvDemand.adapter = adapter

        loadDemandData()
    }

    private fun loadDemandData() {
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val orders = FirebaseFirestore.getInstance().collection("orders").get().await()

                val productDemand = mutableMapOf<String, Int>()
                var totalOrders = 0

                for (doc in orders.documents) {
                    @Suppress("UNCHECKED_CAST")
                    val items = doc.get("items") as? List<Map<String, Any>> ?: continue
                    totalOrders++
                    for (item in items) {
                        val name = item["name"] as? String ?: continue
                        val qty = (item["quantity"] as? Long)?.toInt() ?: 1
                        productDemand[name] = (productDemand[name] ?: 0) + qty
                    }
                }

                binding.tvTotalOrders.text = totalOrders.toString()
                binding.tvTotalProducts.text = productDemand.size.toString()

                val sortedDemand = productDemand.entries
                    .sortedByDescending { it.value }
                    .map { Pair(it.key, it.value) }

                binding.progressBar.visibility = View.GONE

                if (sortedDemand.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.rvDemand.visibility = View.GONE
                } else {
                    binding.tvEmpty.visibility = View.GONE
                    binding.rvDemand.visibility = View.VISIBLE
                    adapter.updateData(sortedDemand)
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = "Error: ${e.message}"
            }
        }
    }
}