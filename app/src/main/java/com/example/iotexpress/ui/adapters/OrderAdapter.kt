package com.example.iotexpress.ui.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R
import com.example.iotexpress.models.Order
import java.text.SimpleDateFormat
import java.util.Locale

class OrderAdapter(private var orders: List<Order>) :
    RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvOrderId: TextView = view.findViewById(R.id.tvOrderId)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvOrderDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvOrderItems: TextView = view.findViewById(R.id.tvOrderItems)
        val tvOrderTotal: TextView = view.findViewById(R.id.tvOrderTotal)
        val tvEstDelivery: TextView = view.findViewById(R.id.tvEstDelivery)
        // Step tracker icons
        val step1Icon: TextView = view.findViewById(R.id.step1Icon)
        val step2Icon: TextView = view.findViewById(R.id.step2Icon)
        val step3Icon: TextView = view.findViewById(R.id.step3Icon)
        val step4Icon: TextView = view.findViewById(R.id.step4Icon)
        val line1: View = view.findViewById(R.id.line1)
        val line2: View = view.findViewById(R.id.line2)
        val line3: View = view.findViewById(R.id.line3)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]

        holder.tvOrderId.text = "Order #${order.orderId.take(8).uppercase()}"
        holder.tvOrderTotal.text = "₹${order.totalAmount.toInt()}"

        try {
            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            holder.tvOrderDate.text = sdf.format(order.orderDate.toDate())
        } catch (e: Exception) {
            holder.tvOrderDate.text = "Recent order"
        }

        val itemsSummary = order.items.joinToString(" • ") { "${it.name} ×${it.quantity}" }
        holder.tvOrderItems.text = if (itemsSummary.isNotEmpty()) itemsSummary else "No items"
        holder.tvEstDelivery.text = "⚡ ETA: ${order.estimatedDelivery}"

        // Map status to step number
        val stepNum = when (order.status.lowercase()) {
            "placed", "ordered" -> 1
            "confirmed", "packed" -> 2
            "out for delivery", "shipped" -> 3
            "delivered" -> 4
            else -> 1
        }

        // Color active steps blue, inactive grey
        val activeColor = Color.parseColor("#2979FF")
        val inactiveColor = Color.parseColor("#E8EDF2")

        holder.line1.setBackgroundColor(if (stepNum >= 2) activeColor else inactiveColor)
        holder.line2.setBackgroundColor(if (stepNum >= 3) activeColor else inactiveColor)
        holder.line3.setBackgroundColor(if (stepNum >= 4) activeColor else inactiveColor)

        // Status badge
        val (statusText, statusColor, bgColor) = when (stepNum) {
            1 -> Triple("Ordered", "#2979FF", "#E3F2FD")
            2 -> Triple("Packed", "#E65100", "#FFF3E0")
            3 -> Triple("Shipped", "#6A1B9A", "#F3E5F5")
            4 -> Triple("Delivered ✓", "#00695C", "#E0F2F1")
            else -> Triple(order.status, "#546E7A", "#ECEFF1")
        }
        holder.tvStatus.text = statusText
        holder.tvStatus.setTextColor(Color.parseColor(statusColor))
        holder.tvStatus.setBackgroundColor(Color.parseColor(bgColor))
    }

    override fun getItemCount() = orders.size

    fun updateOrders(newOrders: List<Order>) {
        orders = newOrders
        notifyDataSetChanged()
    }
}
