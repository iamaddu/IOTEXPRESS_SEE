package com.example.iotexpress.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.models.Product
import com.google.android.material.button.MaterialButton

class RentalAdapter(
    private var rentals: List<Product>,
    private val onRentClick: (Product) -> Unit
) : RecyclerView.Adapter<RentalAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivProduct)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvRentPrice: TextView = view.findViewById(R.id.tvRentPrice)
        val tvBuyPrice: TextView = view.findViewById(R.id.tvBuyPrice)
        val btnRent: MaterialButton = view.findViewById(R.id.btnRent)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_rental, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = rentals[position]
        holder.tvName.text = product.name

        // Rent price = 10% of buy price per day
        val rentPerDay = (product.price * 0.10).toInt()
        holder.tvRentPrice.text = "₹$rentPerDay/day"
        holder.tvBuyPrice.text = "Buy: ₹${product.price.toInt()}"

        Glide.with(holder.itemView.context)
            .load(product.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.ivImage)

        holder.btnRent.setOnClickListener { onRentClick(product) }
    }

    override fun getItemCount(): Int = rentals.size

    fun updateRentals(newList: List<Product>) {
        rentals = newList
        notifyDataSetChanged()
    }
}