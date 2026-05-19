package com.example.iotexpress.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.iotexpress.models.CartItem
import com.example.iotexpress.repository.CartRepository
import com.example.iotexpress.utils.Resource
import kotlinx.coroutines.launch

class CartViewModel(
    private val repository: CartRepository = CartRepository()
) : ViewModel() {

    private val _cartState = MutableLiveData<Resource<List<CartItem>>>(Resource.Idle)
    val cartState: LiveData<Resource<List<CartItem>>> = _cartState

    private val _addState = MutableLiveData<Resource<Boolean>>(Resource.Idle)
    val addState: LiveData<Resource<Boolean>> = _addState

    fun addToCart(cartItem: CartItem) {
        viewModelScope.launch {
            val result = repository.addToCart(cartItem)
            _addState.value = result
            if (result is Resource.Success) {
                loadCart()
            }
        }
    }

    fun loadCart() {
        _cartState.value = Resource.Loading
        viewModelScope.launch {
            _cartState.value = repository.getCartItems()
        }
    }

    fun updateQuantity(productId: String, quantity: Int) {
        viewModelScope.launch {
            repository.updateQuantity(productId, quantity)
            loadCart()
        }
    }

    fun removeItem(productId: String) {
        viewModelScope.launch {
            repository.removeFromCart(productId)
            loadCart()
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
            loadCart()
        }
    }
}