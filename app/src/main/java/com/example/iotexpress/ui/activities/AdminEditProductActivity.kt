package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.databinding.ActivityAdminEditProductBinding
import com.google.firebase.firestore.FirebaseFirestore

class AdminEditProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminEditProductBinding
    private val db = FirebaseFirestore.getInstance()
    private var productId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminEditProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // ── Pre-fill all fields from Intent ──
        productId = intent.getStringExtra("productId") ?: ""
        binding.etName.setText(intent.getStringExtra("name") ?: "")
        binding.etDescription.setText(intent.getStringExtra("description") ?: "")
        binding.etPrice.setText(intent.getDoubleExtra("price", 0.0).let {
            if (it > 0) it.toInt().toString() else ""
        })
        binding.etOriginalPrice.setText(intent.getDoubleExtra("originalPrice", 0.0).let {
            if (it > 0) it.toInt().toString() else ""
        })
        binding.etStock.setText(intent.getIntExtra("stock", 0).toString())

        binding.btnSave.setOnClickListener { saveProduct() }
    }

    private fun saveProduct() {
        val name = binding.etName.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val priceStr = binding.etPrice.text.toString().trim()
        val mrpStr = binding.etOriginalPrice.text.toString().trim()
        val stockStr = binding.etStock.text.toString().trim()

        when {
            name.isBlank() -> { Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show(); return }
            priceStr.isBlank() -> { Toast.makeText(this, "Price cannot be empty", Toast.LENGTH_SHORT).show(); return }
            stockStr.isBlank() -> { Toast.makeText(this, "Stock cannot be empty", Toast.LENGTH_SHORT).show(); return }
        }

        val price = priceStr.toDoubleOrNull() ?: run {
            Toast.makeText(this, "Enter valid price", Toast.LENGTH_SHORT).show(); return
        }
        val mrp = mrpStr.toDoubleOrNull() ?: price
        val stock = stockStr.toIntOrNull() ?: run {
            Toast.makeText(this, "Enter valid stock number", Toast.LENGTH_SHORT).show(); return
        }

        if (price <= 0) { Toast.makeText(this, "Price must be > 0", Toast.LENGTH_SHORT).show(); return }
        if (stock < 0) { Toast.makeText(this, "Stock cannot be negative", Toast.LENGTH_SHORT).show(); return }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSave.isEnabled = false

        val updates = mapOf(
            "name" to name,
            "description" to description,
            "price" to price,
            "originalPrice" to mrp,
            "stock" to stock
        )

        db.collection("products").document(productId)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Product updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                binding.btnSave.isEnabled = true
                Toast.makeText(this, "Failed to update: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}