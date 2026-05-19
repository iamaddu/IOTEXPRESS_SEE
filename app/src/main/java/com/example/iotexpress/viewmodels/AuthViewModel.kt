package com.example.iotexpress.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.iotexpress.repository.AuthRepository
import com.example.iotexpress.utils.Resource
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _loginState = MutableLiveData<Resource<FirebaseUser>>(Resource.Idle)
    val loginState: LiveData<Resource<FirebaseUser>> = _loginState

    private val _signupState = MutableLiveData<Resource<FirebaseUser>>(Resource.Idle)
    val signupState: LiveData<Resource<FirebaseUser>> = _signupState

    private val _resetState = MutableLiveData<Resource<Boolean>>(Resource.Idle)
    val resetState: LiveData<Resource<Boolean>> = _resetState

    fun login(email: String, password: String) {
        _loginState.value = Resource.Loading
        viewModelScope.launch {
            _loginState.value = repository.login(email.trim(), password)
        }
    }

    fun signup(name: String, email: String, password: String) {
        _signupState.value = Resource.Loading
        viewModelScope.launch {
            _signupState.value = repository.signup(name.trim(), email.trim(), password)
        }
    }

    fun resetPassword(email: String) {
        _resetState.value = Resource.Loading
        viewModelScope.launch {
            _resetState.value = repository.sendPasswordResetEmail(email.trim())
        }
    }

    fun isUserLoggedIn(): Boolean = repository.currentUser != null
}