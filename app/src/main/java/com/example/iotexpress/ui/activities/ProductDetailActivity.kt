package com.example.iotexpress.ui.activities

import android.content.Context
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivityProductDetailBinding
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.models.Product
import com.example.iotexpress.repository.ProductRepository
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.viewmodels.CartViewModel
import kotlinx.coroutines.launch

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private val cartViewModel: CartViewModel by viewModels()
    private val repository = ProductRepository()
    private var currentProduct: Product? = null
    private val wishlistIds = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ✅ KEY FIX: Accept both "product_id" AND "productId" — solves "Product not found"
        val productId = intent.getStringExtra("product_id")
            ?: intent.getStringExtra("productId")
            ?: run {
                Toast.makeText(this, "Unable to load product", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

        loadWishlistIds()
        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddToCart.setOnClickListener { currentProduct?.let { addToCart(it) } }
        binding.btnWishlist.setOnClickListener { currentProduct?.let { toggleWishlist(it) } }
        binding.btnRentNow.setOnClickListener { currentProduct?.let { showRentDialog(it) } }

        loadProduct(productId)
    }

    private fun loadWishlistIds() {
        val prefs = getSharedPreferences("wishlist_prefs", Context.MODE_PRIVATE)
        wishlistIds.addAll(prefs.getStringSet("wishlist_ids", emptySet()) ?: emptySet())
    }

    private fun toggleWishlist(product: Product) {
        val id = product.productId.ifEmpty { product.id }
        val isNowInWishlist = if (wishlistIds.contains(id)) {
            wishlistIds.remove(id); false
        } else {
            wishlistIds.add(id); true
        }
        getSharedPreferences("wishlist_prefs", Context.MODE_PRIVATE)
            .edit().putStringSet("wishlist_ids", wishlistIds.toSet()).apply()
        binding.btnWishlist.text = if (isNowInWishlist) "♥" else "♡"
        Toast.makeText(this,
            if (isNowInWishlist) "Saved to Wishlist" else "Removed from Wishlist",
            Toast.LENGTH_SHORT).show()
    }

    private fun loadProduct(productId: String) {
        showLoading(true)
        lifecycleScope.launch {
            when (val result = repository.getProductById(productId)) {
                is Resource.Success -> {
                    showLoading(false)
                    result.data?.let { displayProduct(it) } ?: run {
                        Toast.makeText(this@ProductDetailActivity,
                            "Product not found", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                is Resource.Error -> {
                    showLoading(false)
                    Toast.makeText(this@ProductDetailActivity,
                        result.message ?: "Failed to load", Toast.LENGTH_SHORT).show()
                    finish()
                }
                else -> {}
            }
        }
    }

    private fun displayProduct(product: Product) {
        currentProduct = product
        val id = product.productId.ifEmpty { product.id }

        binding.tvName.text = product.name
        binding.tvDescription.text = product.description.ifBlank { "No description available." }
        binding.tvPrice.text = "₹${product.price.toInt()}"
        binding.tvCategory.text = product.category
        binding.tvRating.text = "${product.rating} ★"
        binding.tvRatingCount.text = "(${product.ratingCount} ratings)"
        binding.tvDelivery.text = "Delivery: ${product.deliveryTime}"

        // Discount
        val discount = product.getDiscountPercentage()
        if (discount > 0) {
            binding.tvOriginalPrice.text = "₹${product.originalPrice.toInt()}"
            binding.tvOriginalPrice.paintFlags =
                binding.tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            binding.tvOriginalPrice.visibility = View.VISIBLE
            binding.tvDiscount.text = "$discount% OFF"
            binding.tvDiscount.visibility = View.VISIBLE
        } else {
            binding.tvOriginalPrice.visibility = View.GONE
            binding.tvDiscount.visibility = View.GONE
        }

        // Stock
        if (product.stock > 0) {
            binding.tvStock.text = "In Stock — ${product.stock} units available"
            binding.tvStock.setTextColor(getColor(R.color.success))
            binding.btnAddToCart.isEnabled = true
            binding.btnAddToCart.alpha = 1f
        } else {
            binding.tvStock.text = "Out of Stock"
            binding.tvStock.setTextColor(getColor(R.color.error))
            binding.btnAddToCart.isEnabled = false
            binding.btnAddToCart.alpha = 0.5f
        }

        // Wishlist state
        binding.btnWishlist.text = if (wishlistIds.contains(id)) "♥" else "♡"

        Glide.with(this)
            .load(product.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .into(binding.ivProduct)
    }

    private fun addToCart(product: Product) {
        val cartItem = CartItem(
            productId = product.productId.ifEmpty { product.id },
            name = product.name, price = product.price,
            imageUrl = product.imageUrl, quantity = 1
        )
        cartViewModel.addToCart(cartItem)
        Toast.makeText(this, "${product.name} added to cart!", Toast.LENGTH_SHORT).show()
    }

    private fun showRentDialog(product: Product) {
        val rentPerDay = (product.price * 0.10).toInt().coerceAtLeast(1)
        AlertDialog.Builder(this)
            .setTitle("Rent ${product.name}")
            .setMessage(
                "Selling Price: ₹${product.price.toInt()}\n" +
                "Rental: ₹$rentPerDay per day\n\n" +
                "Save ₹${product.price.toInt() - rentPerDay} vs buying!"
            )
            .setPositiveButton("1 Day — ₹$rentPerDay") { _, _ ->
                Toast.makeText(this, "Rental booked for 1 day!", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("3 Days — ₹${rentPerDay * 3}") { _, _ ->
                Toast.makeText(this, "Rental booked for 3 days!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.scrollView.visibility = if (show) View.GONE else View.VISIBLE
    }
}
