package com.example.iotexpress.ui.adapters

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.models.Product
import com.google.android.material.button.MaterialButton

class ProductAdapter(
    private var products: List<Product>,
    private val onProductClick: (Product) -> Unit,
    private val onAddClick: (Product) -> Unit,
    private val onIncrement: (Product) -> Unit = {},
    private val onDecrement: (Product) -> Unit = {},
    private val onWishlistClick: (Product) -> Unit = {},
    private val getIsWishlisted: (Product) -> Boolean = { false }
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    private var cartQuantities: Map<String, Int> = emptyMap()

    class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivProduct: ImageView = view.findViewById(R.id.ivProduct)
        val tvProductName: TextView = view.findViewById(R.id.tvProductName)
        val tvPrice: TextView = view.findViewById(R.id.tvPrice)
        val tvOriginalPrice: TextView = view.findViewById(R.id.tvOriginalPrice)
        val tvDiscount: TextView = view.findViewById(R.id.tvDiscount)
        val tvRating: TextView = view.findViewById(R.id.tvRating)
        val tvDeliveryTime: TextView = view.findViewById(R.id.tvDeliveryTime)
        val btnAdd: MaterialButton = view.findViewById(R.id.btnAdd)
        val quantityLayout: LinearLayout = view.findViewById(R.id.quantityLayout)
        val btnMinus: TextView = view.findViewById(R.id.btnMinus)
        val btnPlus: TextView = view.findViewById(R.id.btnPlus)
        val tvQty: TextView = view.findViewById(R.id.tvQty)
        val btnWishlist: TextView = view.findViewById(R.id.btnWishlist)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        val productId = product.productId.ifEmpty { product.id }
        val qty = cartQuantities[productId] ?: 0

        holder.tvProductName.text = product.name
        holder.tvPrice.text = "₹${product.price.toInt()}"
        holder.tvDeliveryTime.text = "⚡ ${product.deliveryTime}"
        holder.tvRating.text = "⭐ ${product.rating}"

        val discount = product.getDiscountPercentage()
        if (discount > 0) {
            holder.tvOriginalPrice.text = "₹${product.originalPrice.toInt()}"
            holder.tvOriginalPrice.paintFlags = holder.tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.tvOriginalPrice.visibility = View.VISIBLE
            holder.tvDiscount.text = "$discount% OFF"
            holder.tvDiscount.visibility = View.VISIBLE
        } else {
            holder.tvOriginalPrice.visibility = View.GONE
            holder.tvDiscount.visibility = View.GONE
        }

        Glide.with(holder.itemView.context)
            .load(product.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .centerCrop()
            .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
            .into(holder.ivProduct)

        // Wishlist
        holder.btnWishlist.text = if (getIsWishlisted(product)) "❤️" else "♡"

        // ADD vs qty counter
        if (qty == 0) {
            holder.btnAdd.visibility = View.VISIBLE
            holder.quantityLayout.visibility = View.GONE
        } else {
            holder.btnAdd.visibility = View.GONE
            holder.quantityLayout.visibility = View.VISIBLE
            holder.tvQty.text = qty.toString()
        }

        holder.itemView.setOnClickListener { onProductClick(product) }
        holder.btnAdd.setOnClickListener { onAddClick(product) }
        holder.btnPlus.setOnClickListener { onIncrement(product) }
        holder.btnMinus.setOnClickListener { onDecrement(product) }
        holder.btnWishlist.setOnClickListener { onWishlistClick(product) }
    }

    override fun getItemCount() = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }

    fun updateCartQuantities(quantities: Map<String, Int>) {
        cartQuantities = quantities
        notifyDataSetChanged()
    }
}
