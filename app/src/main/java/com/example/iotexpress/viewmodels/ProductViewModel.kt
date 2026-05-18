package com.example.iotexpress.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.iotexpress.models.Category
import com.example.iotexpress.models.Product
import com.example.iotexpress.repository.ProductRepository
import com.example.iotexpress.utils.Resource
import kotlinx.coroutines.launch

class ProductViewModel(
    private val repository: ProductRepository = ProductRepository()
) : ViewModel() {

    private val _productsState = MutableLiveData<Resource<List<Product>>>(Resource.Idle)
    val productsState: LiveData<Resource<List<Product>>> = _productsState

    private val _categoriesState = MutableLiveData<Resource<List<Category>>>(Resource.Idle)
    val categoriesState: LiveData<Resource<List<Category>>> = _categoriesState

    fun loadProducts() {
        _productsState.value = Resource.Loading
        viewModelScope.launch {
            _productsState.value = repository.getAllProducts()
        }
    }

    fun loadCategories() {
        _categoriesState.value = Resource.Loading
        viewModelScope.launch {
            // ✅ FIX: was getAllCategories() — now getCategories()
            _categoriesState.value = repository.getCategories()
        }
    }

    fun searchProducts(query: String) {
        _productsState.value = Resource.Loading
        viewModelScope.launch {
            _productsState.value = if (query.isBlank()) {
                repository.getAllProducts()
            } else {
                repository.searchProducts(query)
            }
        }
    }

    fun filterByCategory(category: String) {
        _productsState.value = Resource.Loading
        viewModelScope.launch {
            // ✅ FIX: was getProductsByCategory() — now filterByCategory()
            _productsState.value = repository.filterByCategory(category)
        }
    }
}