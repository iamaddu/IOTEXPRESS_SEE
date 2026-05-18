package com.example.iotexpress.ui.adapters

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.models.CartItem
import com.google.android.material.button.MaterialButton

class CartAdapter(
    private var items: List<CartItem>,
    private val onQuantityChange: (String, Int) -> Unit,
    private val onRemove: (String) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivCartItem)
        val tvName: TextView = view.findViewById(R.id.tvCartName)
        val tvPrice: TextView = view.findViewById(R.id.tvCartPrice)
        val tvQuantity: TextView = view.findViewById(R.id.tvQuantity)
        val btnMinus: MaterialButton = view.findViewById(R.id.btnMinus)
        val btnPlus: MaterialButton = view.findViewById(R.id.btnPlus)
        val btnRemove: ImageView = view.findViewById(R.id.btnRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = items[position]

        holder.tvName.text = item.name
        holder.tvPrice.text = "₹${item.price.toInt()} × ${item.quantity} = ₹${item.getTotalPrice().toInt()}"
        holder.tvQuantity.text = item.quantity.toString()

        Glide.with(holder.itemView.context)
            .load(item.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.ivImage)

        holder.btnPlus.setOnClickListener {
            onQuantityChange(item.productId, item.quantity + 1)
        }

        holder.btnMinus.setOnClickListener {
            if (item.quantity > 1) {
                onQuantityChange(item.productId, item.quantity - 1)
            } else {
                confirmDelete(holder, item)
            }
        }

        holder.btnRemove.setOnClickListener {
            confirmDelete(holder, item)
        }
    }

    private fun confirmDelete(holder: CartViewHolder, item: CartItem) {
        AlertDialog.Builder(holder.itemView.context)
            .setTitle("Remove Item")
            .setMessage("Remove \"${item.name}\" from your cart?")
            .setPositiveButton("Yes, Remove") { _, _ -> onRemove(item.productId) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun getItemCount() = items.size

    fun updateItems(newItems: List<CartItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
