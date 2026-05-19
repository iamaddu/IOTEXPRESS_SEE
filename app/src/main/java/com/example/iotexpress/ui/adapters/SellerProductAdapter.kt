package com.example.iotexpress.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.models.Product
import com.google.firebase.firestore.FirebaseFirestore

class SellerProductAdapter(
    private var products: List<Product>,
    private val onClick: (Product) -> Unit
) : RecyclerView.Adapter<SellerProductAdapter.ViewHolder>() {

    private val db = FirebaseFirestore.getInstance()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivProduct)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvPrice: TextView = view.findViewById(R.id.tvPrice)
        val tvStock: TextView = view.findViewById(R.id.tvStock)
        val tvCategory: TextView = view.findViewById(R.id.tvCategory)
        val btnMinus: TextView = view.findViewById(R.id.btnStockMinus)
        val btnPlus: TextView = view.findViewById(R.id.btnStockPlus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_seller_product, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = products[position]
        holder.tvName.text = product.name
        holder.tvPrice.text = "₹${product.price.toInt()}"
        holder.tvStock.text = "Stock: ${product.stock}"
        holder.tvCategory.text = product.category

        Glide.with(holder.itemView.context)
            .load(product.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.ivImage)

        holder.itemView.setOnClickListener { onClick(product) }

        val docId = product.id.ifEmpty { product.productId }

        holder.btnPlus.setOnClickListener {
            val newStock = product.stock + 1
            db.collection("products").document(docId)
                .update("stock", newStock)
                .addOnSuccessListener {
                    holder.tvStock.text = "Stock: $newStock"
                    Toast.makeText(holder.itemView.context, "Stock updated to $newStock", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(holder.itemView.context, "Update failed", Toast.LENGTH_SHORT).show()
                }
        }

        holder.btnMinus.setOnClickListener {
            if (product.stock <= 0) {
                Toast.makeText(holder.itemView.context, "Stock can't go below 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val newStock = product.stock - 1
            db.collection("products").document(docId)
                .update("stock", newStock)
                .addOnSuccessListener {
                    holder.tvStock.text = "Stock: $newStock"
                    Toast.makeText(holder.itemView.context, "Stock updated to $newStock", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(holder.itemView.context, "Update failed", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun getItemCount(): Int = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }
}