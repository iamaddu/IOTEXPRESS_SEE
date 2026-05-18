package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.databinding.ActivitySellerOrdersBinding
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

class SellerOrdersActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerOrdersBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySellerOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        loadOrders()
    }

    private fun loadOrders() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val snapshot = FirebaseFirestore.getInstance()
                    .collection("orders")
                    .get().await()

                binding.progressBar.visibility = View.GONE
                val orders = snapshot.documents.mapNotNull { it.data }

                if (orders.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.rvOrders.visibility = View.GONE
                } else {
                    binding.tvEmpty.visibility = View.GONE
                    binding.rvOrders.visibility = View.VISIBLE
                    binding.rvOrders.layoutManager = LinearLayoutManager(this@SellerOrdersActivity)
                    binding.rvOrders.adapter = SellerOrderAdapter(orders)
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@SellerOrdersActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

class SellerOrderAdapter(private val orders: List<Map<String, Any>>) :
    RecyclerView.Adapter<SellerOrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvOrderId: TextView = view.findViewById(android.R.id.text1)
        val tvDetails: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        val orderId = (order["orderId"] as? String ?: "").take(8).uppercase()
        val total = order["totalAmount"]
        val status = order["status"] as? String ?: "Placed"
        holder.tvOrderId.text = "Order #$orderId  |  ₹$total  |  $status"
        val items = (order["items"] as? List<*>)?.size ?: 0
        holder.tvDetails.text = "$items item(s)  •  ${order["deliveryAddress"] as? String ?: ""}"
    }

    override fun getItemCount() = orders.size
}
