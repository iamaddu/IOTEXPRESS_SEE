package com.example.iotexpress.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.FragmentCartBinding
import com.example.iotexpress.ui.activities.CheckoutActivity
import com.example.iotexpress.ui.adapters.CartAdapter
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.viewmodels.CartViewModel

class CartFragment : Fragment() {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CartViewModel by activityViewModels()
    private lateinit var adapter: CartAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = CartAdapter(
            emptyList(),
            onQuantityChange = { id, qty -> viewModel.updateQuantity(id, qty) },
            onRemove = { id ->
                viewModel.removeItem(id)
                Toast.makeText(requireContext(), "Item removed from cart", Toast.LENGTH_SHORT).show()
            }
        )

        binding.rvCart.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCart.adapter = adapter

        binding.btnCheckout.setOnClickListener {
            val state = viewModel.cartState.value
            if (state is Resource.Success && state.data.isNotEmpty()) {
                startActivity(Intent(requireContext(), CheckoutActivity::class.java))
            } else {
                Toast.makeText(requireContext(), "Your cart is empty! Add some components first.", Toast.LENGTH_SHORT).show()
            }
        }

        observeCart()
        viewModel.loadCart()
    }

    private fun observeCart() {
        viewModel.cartState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Success -> {
                    if (state.data.isEmpty()) {
                        binding.tvEmptyCart.visibility = View.VISIBLE
                        binding.rvCart.visibility = View.GONE
                        binding.totalLayout.visibility = View.GONE
                    } else {
                        binding.tvEmptyCart.visibility = View.GONE
                        binding.rvCart.visibility = View.VISIBLE
                        binding.totalLayout.visibility = View.VISIBLE
                        adapter.updateItems(state.data)
                        val total = state.data.sumOf { it.getTotalPrice() }
                        val itemCount = state.data.sumOf { it.quantity }
                        binding.tvTotal.text = "₹${total.toInt()}"
                        // Update item count if the view exists
                        try { binding.tvCartCount.text = "$itemCount item${if (itemCount != 1) "s" else ""}" } catch (_: Exception) {}
                    }
                }
                is Resource.Error -> Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                else -> {}
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
