package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.ui.activities.MainActivity
import com.example.iotexpress.databinding.ActivityCheckoutBinding
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.models.Order
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.viewmodels.CartViewModel
import com.example.iotexpress.viewmodels.OrderViewModel
import com.google.firebase.auth.FirebaseAuth
class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private val cartViewModel: CartViewModel by viewModels()
    private val orderViewModel: OrderViewModel by viewModels()

    private var cartItems: List<CartItem> = emptyList()
    private var totalAmount: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPlaceOrder.setOnClickListener { placeOrder() }

        observeCart()
        observeOrder()
        cartViewModel.loadCart()
    }

    private fun observeCart() {
        cartViewModel.cartState.observe(this) { state ->
            when (state) {
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    cartItems = state.data ?: emptyList()
                    totalAmount = cartItems.sumOf { it.getTotalPrice() }
                    binding.tvTotalAmount.text = "₹${totalAmount.toInt()}"
                    if (::binding.isInitialized) try { binding.tvGrandTotal.text = "₹${totalAmount.toInt()}" } catch (_: Exception) {}
                    binding.tvItemsList.text = cartItems.joinToString("\n") {
                        "${it.name} × ${it.quantity} = ₹${it.getTotalPrice().toInt()}"
                    }
                }

                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }

                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, state.message ?: "Error loading cart", Toast.LENGTH_SHORT)
                        .show()
                }

                else -> {
                    binding.progressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun observeOrder() {
        orderViewModel.placeOrderState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.btnPlaceOrder.isEnabled = false
                    binding.btnPlaceOrder.text = "Placing order..."
                }

                is Resource.Success -> {
                    cartViewModel.clearCart()
                    Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_LONG).show()
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                    finish()
                }

                is Resource.Error -> {
                    binding.btnPlaceOrder.isEnabled = true
                    binding.btnPlaceOrder.text = "Place Order"
                    Toast.makeText(
                        this,
                        state.message ?: "Failed to place order",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                else -> {
                    binding.btnPlaceOrder.isEnabled = true
                }
            }
        }
    }

    private fun placeOrder() {
        val address = binding.etAddress.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        if (address.isBlank() || phone.length < 10 || cartItems.isEmpty()) {
            Toast.makeText(this, "Please check your inputs and cart", Toast.LENGTH_SHORT).show()
            return
        }

        val order = Order(
            userId = userId,
            items = cartItems,
            totalAmount = totalAmount,
            deliveryAddress = address,
            phoneNumber = phone,
            status = "Placed",
            paymentMethod = "COD",
            estimatedDelivery = "30-45 mins",
            timestamp = System.currentTimeMillis()
        )
        orderViewModel.placeOrder(order)
    }
}