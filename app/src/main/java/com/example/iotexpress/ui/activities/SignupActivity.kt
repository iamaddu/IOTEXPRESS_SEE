package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivitySignupBinding
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.utils.Validators
import com.example.iotexpress.viewmodels.AuthViewModel
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private val viewModel: AuthViewModel by viewModels()
    private var selectedRole = "buyer"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupRoleSelection()
        setupClickListeners()
        observeSignup()
    }

    private fun setupRoleSelection() {
        updateRoleUI("buyer")
        binding.layoutBuyer.setOnClickListener { selectedRole = "buyer"; updateRoleUI("buyer") }
        binding.layoutSeller.setOnClickListener { selectedRole = "seller"; updateRoleUI("seller") }
    }

    private fun updateRoleUI(role: String) {
        if (role == "buyer") {
            binding.layoutBuyer.setBackgroundResource(R.drawable.bg_qty_counter)
            binding.layoutSeller.setBackgroundResource(R.drawable.bg_search)
        } else {
            binding.layoutSeller.setBackgroundResource(R.drawable.bg_qty_counter)
            binding.layoutBuyer.setBackgroundResource(R.drawable.bg_search)
        }
    }

    private fun setupClickListeners() {
        binding.btnSignup.setOnClickListener { attemptSignup() }
        binding.tvLogin.setOnClickListener { finish() }
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun attemptSignup() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        binding.tilName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        when {
            !Validators.isNameValid(name) -> { binding.tilName.error = "Name must be at least 3 characters"; return }
            email.isBlank() -> { binding.tilEmail.error = "Email is required"; return }
            !Validators.isEmailValid(email) -> { binding.tilEmail.error = "Enter a valid email"; return }
            !Validators.isPasswordValid(password) -> { binding.tilPassword.error = "Min 6 characters"; return }
            password != confirmPassword -> { binding.tilConfirmPassword.error = "Passwords do not match"; return }
        }

        viewModel.signup(name, email, password)
    }

    private fun observeSignup() {
        viewModel.signupState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    showLoading(false)
                    val user = FirebaseAuth.getInstance().currentUser ?: return@observe

                    // ✅ Save role to Firestore — permanent, works across devices
                    val userDoc = mapOf(
                        "uid" to user.uid,
                        "name" to (user.displayName ?: ""),
                        "email" to (user.email ?: ""),
                        "role" to selectedRole,
                        "createdAt" to com.google.firebase.Timestamp.now()
                    )
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(user.uid)
                        .set(userDoc)

                    // ✅ Also save to SharedPreferences as cache
                    getSharedPreferences("IotExpressPrefs", MODE_PRIVATE).edit()
                        .putString("userRole", selectedRole)
                        .putString("userEmail", user.email ?: "")
                        .putString("userName", user.displayName ?: "")
                        .putBoolean("isLoggedIn", true)
                        .apply()

                    Toast.makeText(this,
                        if (selectedRole == "seller") "Seller account created!"
                        else "Account created! Happy shopping",
                        Toast.LENGTH_SHORT).show()

                    val intent = when (selectedRole) {
                        "seller" -> Intent(this, SellerDashboardActivity::class.java)
                        else -> Intent(this, MainActivity::class.java)
                    }
                    startActivity(intent)
                    finishAffinity()
                }
                is Resource.Error -> {
                    showLoading(false)
                    Snackbar.make(binding.root, state.message ?: "Signup failed", Snackbar.LENGTH_LONG).show()
                }
                else -> showLoading(false)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSignup.isEnabled = !isLoading
        binding.btnSignup.text = if (isLoading) "" else "Create Account"
    }
}
