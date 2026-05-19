package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.databinding.ActivitySellerEditProductBinding
import com.google.firebase.firestore.FirebaseFirestore

class SellerEditProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySellerEditProductBinding
    private val db = FirebaseFirestore.getInstance()
    private var productId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySellerEditProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Receive product data passed as Intent extras
        productId = intent.getStringExtra("productId") ?: ""
        val name = intent.getStringExtra("name") ?: ""
        val description = intent.getStringExtra("description") ?: ""
        val price = intent.getDoubleExtra("price", 0.0)
        val mrp = intent.getDoubleExtra("mrp", 0.0)
        val stock = intent.getIntExtra("stock", 0)
        val category = intent.getStringExtra("category") ?: ""

        // Pre-fill all fields
        binding.etName.setText(name)
        binding.etDescription.setText(description)
        binding.etPrice.setText(price.toInt().toString())
        binding.etMrp.setText(mrp.toInt().toString())
        binding.etStock.setText(stock.toString())
        binding.etCategory.setText(category)

        binding.btnSave.setOnClickListener {
            saveProduct()
        }
    }

    private fun saveProduct() {
        val newName = binding.etName.text.toString().trim()
        val newDescription = binding.etDescription.text.toString().trim()
        val newPrice = binding.etPrice.text.toString().toDoubleOrNull()
        val newMrp = binding.etMrp.text.toString().toDoubleOrNull()
        val newStock = binding.etStock.text.toString().toIntOrNull()
        val newCategory = binding.etCategory.text.toString().trim()

        if (newName.isEmpty() || newPrice == null || newStock == null) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (productId.isEmpty()) {
            Toast.makeText(this, "Invalid product ID", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSave.isEnabled = false
        binding.btnSave.text = "Saving..."

        db.collection("products").document(productId)
            .update(
                "name", newName,
                "description", newDescription,
                "price", newPrice,
                "originalPrice", newMrp ?: newPrice,
                "stock", newStock,
                "category", newCategory
            )
            .addOnSuccessListener {
                Toast.makeText(this, "Product updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnSave.isEnabled = true
                binding.btnSave.text = "Save Changes"
                Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}