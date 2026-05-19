package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.databinding.ActivityForgotPasswordBinding
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.utils.Validators
import com.example.iotexpress.viewmodels.AuthViewModel
import com.google.android.material.snackbar.Snackbar

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnReset.setOnClickListener { attemptReset() }

        observeReset()
    }

    private fun attemptReset() {
        val email = binding.etEmail.text.toString()
        binding.tilEmail.error = null

        if (!Validators.isEmailValid(email)) {
            binding.tilEmail.error = "Enter a valid email"
            return
        }

        viewModel.resetPassword(email)
    }

    private fun observeReset() {
        viewModel.resetState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    showLoading(false)
                    showMessage("Reset link sent! Check your email.")
                    binding.etEmail.text?.clear()
                }
                is Resource.Error -> {
                    showLoading(false)
                    showMessage(state.message ?: "Something went wrong")
                }
                else -> showLoading(false)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnReset.isEnabled = !isLoading
    }

    private fun showMessage(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }
}