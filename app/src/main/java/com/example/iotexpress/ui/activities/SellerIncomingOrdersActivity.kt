package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivitySellerIncomingOrdersBinding
import com.google.android.material.button.MaterialButton
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class SellerIncomingOrdersActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerIncomingOrdersBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySellerIncomingOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.rvIncomingOrders.layoutManager = LinearLayoutManager(this)
        loadIncomingOrders()
    }

    override fun onResume() {
        super.onResume()
        loadIncomingOrders()
    }

    private fun loadIncomingOrders() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvEmpty.visibility = View.GONE
        binding.rvIncomingOrders.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = db.collection("orders")
                    .whereEqualTo("status", "Placed")
                    .get().await()
                val orders = snapshot.documents

                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.tvOrderCount.text = "${orders.size} new"

                    if (orders.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                    } else {
                        binding.rvIncomingOrders.visibility = View.VISIBLE
                        binding.rvIncomingOrders.adapter = IncomingOrderAdapter(
                            orders = orders.toMutableList(),
                            onStatusChanged = { loadIncomingOrders() }
                        )
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(
                        this@SellerIncomingOrdersActivity,
                        "Failed to load orders: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}

class IncomingOrderAdapter(
    private val orders: MutableList<DocumentSnapshot>,
    private val onStatusChanged: () -> Unit
) : RecyclerView.Adapter<IncomingOrderAdapter.VH>() {

    private val db = FirebaseFirestore.getInstance()

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val vStatusStrip: View = view.findViewById(R.id.vStatusStrip)
        val tvOrderId: TextView = view.findViewById(R.id.tvOrderId)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvCustomer: TextView = view.findViewById(R.id.tvCustomer)
        val tvAddress: TextView = view.findViewById(R.id.tvAddress)
        val tvItems: TextView = view.findViewById(R.id.tvItems)
        val btnAccept: MaterialButton = view.findViewById(R.id.btnAccept)
        val btnReject: MaterialButton = view.findViewById(R.id.btnReject)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_incoming_order, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val doc = orders[position]
        val orderId = (doc.getString("orderId") ?: doc.id).take(8).uppercase()
        val total = doc.getDouble("totalAmount") ?: 0.0
        val customer = doc.getString("userName") ?: doc.getString("userEmail") ?: "Customer"
        val address = doc.getString("deliveryAddress") ?: "No address"
        val status = doc.getString("status") ?: "Placed"

        @Suppress("UNCHECKED_CAST")
        val items = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
        val itemText = if (items.isEmpty()) "No items" else items.joinToString("\n") { item ->
            val name = item["name"] as? String ?: "Item"
            val qty = (item["quantity"] as? Long)?.toInt() ?: 1
            val price = item["price"] as? Double ?: 0.0
            "• $name  ×$qty  →  ₹${(price * qty).toInt()}"
        }

        holder.tvOrderId.text = "Order #$orderId"
        holder.tvAmount.text = "₹${total.toInt()}"
        holder.tvCustomer.text = customer
        holder.tvAddress.text = address
        holder.tvItems.text = itemText
        holder.tvStatus.text = status

        val statusColor = when (status) {
            "Accepted" -> 0xFF1D9E75.toInt()
            "Rejected" -> 0xFFD32F2F.toInt()
            else -> 0xFFFF9800.toInt()
        }
        holder.tvStatus.setBackgroundColor(statusColor)
        holder.vStatusStrip.setBackgroundColor(statusColor)

        val actioned = status == "Accepted" || status == "Rejected"
        holder.btnAccept.isEnabled = !actioned
        holder.btnReject.isEnabled = !actioned
        holder.btnAccept.alpha = if (actioned) 0.5f else 1f
        holder.btnReject.alpha = if (actioned) 0.5f else 1f

        holder.btnAccept.setOnClickListener {
            updateOrderStatus(doc.id, "Accepted", holder, status)
        }
        holder.btnReject.setOnClickListener {
            updateOrderStatus(doc.id, "Rejected", holder, status)
        }
    }

    private fun updateOrderStatus(docId: String, newStatus: String, holder: VH, oldStatus: String) {
        holder.btnAccept.isEnabled = false
        holder.btnReject.isEnabled = false

        db.collection("orders").document(docId)
            .update("status", newStatus)
            .addOnSuccessListener {
                onStatusChanged()
            }
            .addOnFailureListener {
                holder.btnAccept.isEnabled = oldStatus == "Placed"
                holder.btnReject.isEnabled = oldStatus == "Placed"
                Toast.makeText(holder.itemView.context, "Update failed", Toast.LENGTH_SHORT).show()
            }
    }

    override fun getItemCount() = orders.size
}