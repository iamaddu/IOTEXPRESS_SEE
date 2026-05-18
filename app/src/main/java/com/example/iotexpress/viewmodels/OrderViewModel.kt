package com.example.iotexpress.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.iotexpress.models.Order
import com.example.iotexpress.repository.OrderRepository
import com.example.iotexpress.utils.Resource
import kotlinx.coroutines.launch

class OrderViewModel(
    private val repository: OrderRepository = OrderRepository()
) : ViewModel() {

    private val _ordersState = MutableLiveData<Resource<List<Order>>>(Resource.Idle)
    val ordersState: LiveData<Resource<List<Order>>> = _ordersState

    private val _placeOrderState = MutableLiveData<Resource<String>>(Resource.Idle)
    val placeOrderState: LiveData<Resource<String>> = _placeOrderState

    fun loadOrders() {
        _ordersState.value = Resource.Loading
        viewModelScope.launch {
            _ordersState.value = repository.getUserOrders()
        }
    }

    fun placeOrder(order: Order) {
        _placeOrderState.value = Resource.Loading
        viewModelScope.launch {
            _placeOrderState.value = repository.placeOrder(order)
        }
    }
}