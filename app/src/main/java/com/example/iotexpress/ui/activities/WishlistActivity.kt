package com.example.iotexpress.ui.activities

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivityWishlistBinding
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.repository.CartRepository
import com.example.iotexpress.repository.ProductRepository
import com.example.iotexpress.utils.Resource
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class WishlistActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWishlistBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWishlistBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        loadWishlist()
    }

    private fun loadWishlist() {
        val prefs = getSharedPreferences("wishlist_prefs", Context.MODE_PRIVATE)
        val savedIds = prefs.getStringSet("wishlist_ids", emptySet()) ?: emptySet()

        binding.tvWishlistCount.text = "${savedIds.size} item${if (savedIds.size != 1) "s" else ""}"

        if (savedIds.isEmpty()) {
            binding.emptyLayout.visibility = View.VISIBLE
            binding.rvWishlist.visibility = View.GONE
            return
        }

        lifecycleScope.launch {
            when (val result = ProductRepository().getAllProducts()) {
                is Resource.Success -> {
                    val wishlistProducts = result.data?.filter {
                        val id = it.productId.ifEmpty { it.id }
                        savedIds.contains(id)
                    } ?: emptyList()

                    if (wishlistProducts.isEmpty()) {
                        binding.emptyLayout.visibility = View.VISIBLE
                        binding.rvWishlist.visibility = View.GONE
                    } else {
                        binding.emptyLayout.visibility = View.GONE
                        binding.rvWishlist.visibility = View.VISIBLE
                        binding.rvWishlist.layoutManager = LinearLayoutManager(this@WishlistActivity)
                        binding.rvWishlist.adapter = WishlistAdapter(
                            wishlistProducts.toMutableList(),
                            onAddToCart = { product ->
                                lifecycleScope.launch {
                                    CartRepository().addToCart(
                                        CartItem(
                                            productId = product.productId.ifEmpty { product.id },
                                            name = product.name, price = product.price,
                                            imageUrl = product.imageUrl, quantity = 1
                                        )
                                    )
                                    Toast.makeText(this@WishlistActivity,
                                        "${product.name} added to cart", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onRemove = { product, position ->
                                val id = product.productId.ifEmpty { product.id }
                                val updatedIds = savedIds.toMutableSet().also { it.remove(id) }
                                prefs.edit().putStringSet("wishlist_ids", updatedIds).apply()
                                binding.tvWishlistCount.text = "${updatedIds.size} item${if (updatedIds.size != 1) "s" else ""}"
                                Toast.makeText(this@WishlistActivity, "Removed from saved", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
                else -> {}
            }
        }
    }
}

class WishlistAdapter(
    private val items: MutableList<com.example.iotexpress.models.Product>,
    private val onAddToCart: (com.example.iotexpress.models.Product) -> Unit,
    private val onRemove: (com.example.iotexpress.models.Product, Int) -> Unit
) : RecyclerView.Adapter<WishlistAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivWishlistImage)
        val tvName: TextView = view.findViewById(R.id.tvWishlistName)
        val tvPrice: TextView = view.findViewById(R.id.tvWishlistPrice)
        val tvCategory: TextView = view.findViewById(R.id.tvWishlistCategory)
        val btnAdd: MaterialButton = view.findViewById(R.id.btnAddToCartFromWishlist)
        val btnRemove: TextView = view.findViewById(R.id.btnRemoveWishlist)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_wishlist, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = items[position]
        holder.tvName.text = product.name
        holder.tvPrice.text = "₹${product.price.toInt()}"
        holder.tvCategory.text = product.category
        Glide.with(holder.itemView.context).load(product.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery).into(holder.ivImage)
        holder.btnAdd.setOnClickListener { onAddToCart(product) }
        holder.btnRemove.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_ID.toInt()) {
                onRemove(product, pos)
                items.removeAt(pos)
                notifyItemRemoved(pos)
            }
        }
    }

    override fun getItemCount() = items.size
}
