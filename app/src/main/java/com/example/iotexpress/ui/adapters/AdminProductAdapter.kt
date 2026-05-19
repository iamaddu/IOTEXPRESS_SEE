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

class AdminProductAdapter(
    private var products: List<Product>,
    private val onEditClick: (Product) -> Unit,
    private val onDeleteClick: (Product) -> Unit
) : RecyclerView.Adapter<AdminProductAdapter.AdminProductViewHolder>() {

    class AdminProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivProduct: ImageView = view.findViewById(R.id.ivAdminProduct)
        val tvName: TextView = view.findViewById(R.id.tvAdminProductName)
        val tvPrice: TextView = view.findViewById(R.id.tvAdminProductPrice)
        val tvStock: TextView = view.findViewById(R.id.tvAdminProductStock)
        val tvCategory: TextView = view.findViewById(R.id.tvAdminProductCategory)
        val btnEdit: MaterialButton = view.findViewById(R.id.btnEditProduct)
        val btnDelete: MaterialButton = view.findViewById(R.id.btnDeleteProduct)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_product, parent, false)
        return AdminProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: AdminProductViewHolder, position: Int) {
        val product = products[position]

        holder.tvName.text = product.name
        holder.tvPrice.text = "₹${product.price.toInt()}"
        holder.tvStock.text = "Stock: ${product.stock}"
        holder.tvCategory.text = product.category

        Glide.with(holder.itemView.context)
            .load(product.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .centerCrop()
            .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
            .into(holder.ivProduct)

        holder.btnEdit.setOnClickListener { onEditClick(product) }
        holder.btnDelete.setOnClickListener { onDeleteClick(product) }
        holder.itemView.setOnClickListener { onEditClick(product) }
    }

    override fun getItemCount() = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }
}