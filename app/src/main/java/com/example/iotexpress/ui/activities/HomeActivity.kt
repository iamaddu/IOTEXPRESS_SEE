package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.ActivityHomeBinding
import com.example.iotexpress.ui.adapters.CategoryAdapter
import com.example.iotexpress.ui.adapters.ProductAdapter
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.viewmodels.ProductViewModel
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val viewModel: ProductViewModel by viewModels()
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var productAdapter: ProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        categoryAdapter = CategoryAdapter(emptyList()) {}
        productAdapter = ProductAdapter(
            emptyList(),
            onProductClick = {},
            onAddClick = {},
            onIncrement = {},
            onDecrement = {},
            onWishlistClick = {}
        )
        binding.rvCategories.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvCategories.adapter = categoryAdapter
        binding.rvProducts.layoutManager = GridLayoutManager(this, 2)
        binding.rvProducts.adapter = productAdapter

        binding.btnLogout?.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
        viewModel.loadCategories()
        viewModel.loadProducts()
        viewModel.productsState.observe(this) { state ->
            when (state) {
                is Resource.Success -> productAdapter.updateProducts(state.data)
                else -> {}
            }
        }
    }
}
