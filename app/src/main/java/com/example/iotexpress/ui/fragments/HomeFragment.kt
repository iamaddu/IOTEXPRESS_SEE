package com.example.iotexpress.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.FragmentHomeBinding
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.ui.activities.ProductDetailActivity
import com.example.iotexpress.ui.adapters.CategoryAdapter
import com.example.iotexpress.ui.adapters.ProductAdapter
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.viewmodels.CartViewModel
import com.example.iotexpress.viewmodels.ProductViewModel
import com.google.firebase.auth.FirebaseAuth

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val productViewModel: ProductViewModel by viewModels()
    private val cartViewModel: CartViewModel by activityViewModels()

    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var productAdapter: ProductAdapter
    private var selectedCategory: String? = null
    private var flashTimer: CountDownTimer? = null

    // Wishlist stored in SharedPreferences
    private val wishlistIds = mutableSetOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = FirebaseAuth.getInstance().currentUser
        val name = user?.displayName?.split(" ")?.firstOrNull() ?: "Maker"
        binding.tvLocation.text = "👋 Hi, $name!"

        loadWishlistIds()
        setupRecyclerViews()
        setupSearchBar()
        observeViewModel()
        startFlashTimer()

        binding.btnNotifications.setOnClickListener {
            Toast.makeText(requireContext(), "🔔 No new notifications", Toast.LENGTH_SHORT).show()
        }

        productViewModel.loadCategories()
        productViewModel.loadProducts()
        cartViewModel.loadCart()
    }

    private fun loadWishlistIds() {
        val prefs = requireContext().getSharedPreferences("wishlist_prefs", android.content.Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("wishlist_ids", emptySet()) ?: emptySet()
        wishlistIds.clear()
        wishlistIds.addAll(saved)
    }

    private fun toggleWishlist(productId: String): Boolean {
        val added = if (wishlistIds.contains(productId)) {
            wishlistIds.remove(productId)
            false
        } else {
            wishlistIds.add(productId)
            true
        }
        requireContext()
            .getSharedPreferences("wishlist_prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .putStringSet("wishlist_ids", wishlistIds.toSet())
            .apply()
        return added
    }

    private fun startFlashTimer() {
        flashTimer = object : CountDownTimer(7200000L, 1000L) {
            override fun onTick(ms: Long) {
                val h = ms / 3600000
                val m = (ms % 3600000) / 60000
                val s = (ms % 60000) / 1000
                _binding?.tvFlashTimer?.text = String.format("%02d:%02d:%02d", h, m, s)
            }
            override fun onFinish() { _binding?.tvFlashTimer?.text = "00:00:00" }
        }.start()
    }

    fun setSearchQuery(query: String) {
        binding.etSearch.setText(query)
        productViewModel.searchProducts(query)
    }

    private fun setupRecyclerViews() {
        categoryAdapter = CategoryAdapter(emptyList()) { category ->
            if (selectedCategory == category.name) {
                selectedCategory = null
                binding.tvProductsTitle.text = "🔥 Popular Components"
                productViewModel.loadProducts()
            } else {
                selectedCategory = category.name
                binding.tvProductsTitle.text = "${category.emoji} ${category.name}"
                productViewModel.filterByCategory(category.name)
            }
        }
        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = categoryAdapter
        }

        productAdapter = ProductAdapter(
            emptyList(),
            onProductClick = { product ->
                val id = product.productId.ifEmpty { product.id }
                val intent = Intent(requireContext(), ProductDetailActivity::class.java)
                intent.putExtra("product_id", id) // ✅ matches ProductDetailActivity
                startActivity(intent)
            },
            onAddClick = { product ->
                val id = product.productId.ifEmpty { product.id }
                val cartItem = CartItem(productId = id, name = product.name,
                    price = product.price, imageUrl = product.imageUrl, quantity = 1)
                cartViewModel.addToCart(cartItem)
                Toast.makeText(requireContext(), "✅ ${product.name} added to cart!", Toast.LENGTH_SHORT).show()
            },
            onIncrement = { product ->
                val id = product.productId.ifEmpty { product.id }
                val current = getCurrentQty(id)
                cartViewModel.updateQuantity(id, current + 1)
            },
            onDecrement = { product ->
                val id = product.productId.ifEmpty { product.id }
                val current = getCurrentQty(id)
                if (current > 1) cartViewModel.updateQuantity(id, current - 1)
                else cartViewModel.removeItem(id)
            },
            onWishlistClick = { product ->
                val id = product.productId.ifEmpty { product.id }
                val added = toggleWishlist(id)
                val msg = if (added) "❤️ Saved to Wishlist!" else "💔 Removed from Wishlist"
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                productAdapter.notifyDataSetChanged()
            },
            getIsWishlisted = { product ->
                val id = product.productId.ifEmpty { product.id }
                wishlistIds.contains(id)
            }
        )

        binding.rvProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = productAdapter
        }
    }

    private fun getCurrentQty(productId: String): Int {
        val state = cartViewModel.cartState.value
        return if (state is Resource.Success) {
            state.data.find { it.productId == productId }?.quantity ?: 0
        } else 0
    }

    private fun setupSearchBar() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                if (query.isEmpty()) {
                    // ✅ FIXED: search cleared → reload products correctly
                    binding.tvProductsTitle.text = "🔥 Popular Components"
                    selectedCategory?.let {
                        productViewModel.filterByCategory(it)
                    } ?: productViewModel.loadProducts()
                } else {
                    binding.tvProductsTitle.text = "🔍 Results for \"$query\""
                    productViewModel.searchProducts(query)
                }
            }
        })
    }

    private fun observeViewModel() {
        productViewModel.categoriesState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) categoryAdapter.updateCategories(state.data)
        }

        productViewModel.productsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.rvProducts.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.rvProducts.visibility = View.VISIBLE
                    productAdapter.updateProducts(state.data)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), state.message ?: "Failed to load products", Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }

        cartViewModel.cartState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) {
                val quantities = state.data.associate { it.productId to it.quantity }
                productAdapter.updateCartQuantities(quantities)
            }
        }
    }

    override fun onDestroyView() {
        flashTimer?.cancel()
        super.onDestroyView()
        _binding = null
    }
}
