package com.example.iotexpress.utils

import android.util.Patterns

object Validators {

    fun isEmailValid(email: String): Boolean {
        return email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    fun isPasswordValid(password: String): Boolean {
        return password.length >= 6
    }

    fun isNameValid(name: String): Boolean {
        return name.trim().length >= 3
    }
}