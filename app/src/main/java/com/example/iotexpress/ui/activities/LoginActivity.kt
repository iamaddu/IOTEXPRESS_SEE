package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.databinding.ActivityLoginBinding
import com.example.iotexpress.utils.Resource
import com.example.iotexpress.utils.Validators
import com.example.iotexpress.viewmodels.AuthViewModel
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    private val ADMIN_EMAIL = "admin@iotexpress.com"
    private val ADMIN_PASSWORD = "Admin@123"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ✅ Auto-login using saved session
        val prefs = getSharedPreferences("IotExpressPrefs", MODE_PRIVATE)
        if (FirebaseAuth.getInstance().currentUser != null &&
            prefs.getBoolean("isLoggedIn", false)) {
            val email = prefs.getString("userEmail", "") ?: ""
            val role  = prefs.getString("userRole", "buyer") ?: "buyer"
            routeByRole(email, role)
            return
        }

        setupClickListeners()
        observeLogin()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.tvSignup.setOnClickListener { startActivity(Intent(this, SignupActivity::class.java)) }
        binding.tvForgotPassword.setOnClickListener { startActivity(Intent(this, ForgotPasswordActivity::class.java)) }
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        binding.tilEmail.error = null
        binding.tilPassword.error = null

        when {
            email.isBlank() -> { binding.tilEmail.error = "Email is required"; return }
            !Validators.isEmailValid(email) -> { binding.tilEmail.error = "Enter valid email"; return }
            password.isBlank() -> { binding.tilPassword.error = "Password required"; return }
            password.length < 6 -> { binding.tilPassword.error = "Min 6 characters"; return }
        }

        // ✅ Admin hardcoded — does NOT go through Firebase Auth
        if (email.equals(ADMIN_EMAIL, true)) {
            if (password == ADMIN_PASSWORD) {
                saveSession(email, "Admin", "admin")
                startActivity(Intent(this, AdminActivity::class.java))
                finish()
            } else {
                showMessage("Invalid admin credentials")
            }
            return
        }

        showLoading(true)
        viewModel.login(email, password)
    }

    private fun observeLogin() {
        viewModel.loginState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    val user = state.data ?: run { showLoading(false); return@observe }
                    val email = user.email ?: ""
                    val name  = user.displayName ?: "User"

                    // ✅ Fetch role from Firestore — source of truth
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(user.uid)
                        .get()
                        .addOnSuccessListener { doc ->
                            showLoading(false)
                            val role = doc.getString("role") ?: "buyer"
                            saveSession(email, name, role)
                            showMessage("Welcome, $name!")
                            routeByRole(email, role)
                        }
                        .addOnFailureListener {
                            // Firestore fetch failed — fallback to buyer
                            showLoading(false)
                            saveSession(email, name, "buyer")
                            routeByRole(email, "buyer")
                        }
                }
                is Resource.Error -> {
                    showLoading(false)
                    showMessage(state.message ?: "Login failed")
                }
                else -> {}
            }
        }
    }

    private fun saveSession(email: String, name: String, role: String) {
        getSharedPreferences("IotExpressPrefs", MODE_PRIVATE).edit()
            .putString("userEmail", email)
            .putString("userName", name)
            .putString("userRole", role)
            .putBoolean("isLoggedIn", true)
            .apply()
    }

    // ✅ Strict role routing — no overlap between roles
    private fun routeByRole(email: String, role: String) {
        val dest = when {
            email.equals(ADMIN_EMAIL, true) || role == "admin" -> AdminActivity::class.java
            role == "seller" -> SellerDashboardActivity::class.java
            else -> MainActivity::class.java   // buyer
        }
        startActivity(Intent(this, dest))
        finish()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !show
    }

    private fun showMessage(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
    }
}
