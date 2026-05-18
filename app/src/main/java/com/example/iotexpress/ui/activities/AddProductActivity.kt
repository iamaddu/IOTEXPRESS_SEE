package com.example.iotexpress.ui.activities

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.iotexpress.databinding.ActivityAddProductBinding
import com.example.iotexpress.models.Product
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream

class AddProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddProductBinding
    private var selectedImageBase64: String? = null
    private var selectedImageUri: Uri? = null

    private val categories = listOf(
        "Microcontrollers", "Sensors", "Modules",
        "Robotics", "Power", "Displays", "Wires", "Smart Home", "Tools"
    )

    // ✅ Gallery picker
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedImageUri = uri
                processAndShowImage(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Category spinner
        val adapter = ArrayAdapter(this,
            android.R.layout.simple_spinner_dropdown_item, categories)
        binding.spCategory.adapter = adapter

        // ✅ Image picker button
        binding.btnPickImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
            pickImageLauncher.launch(intent)
        }

        // ✅ Also tap preview image to pick
        binding.ivProductPreview.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
            pickImageLauncher.launch(intent)
        }

        binding.btnSubmit.setOnClickListener { submitProduct() }
    }

    private fun processAndShowImage(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            // Show preview immediately
            binding.ivProductPreview.setImageBitmap(bitmap)
            binding.tvImageStatus.text = "Image selected"
            binding.tvImageStatus.setTextColor(getColor(com.example.iotexpress.R.color.success))

            // Compress to base64 for Firestore storage
            val scaled = Bitmap.createScaledBitmap(bitmap, 400, 400, true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
            selectedImageBase64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)

        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun submitProduct() {
        val name = binding.etName.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val priceStr = binding.etPrice.text.toString().trim()
        val originalPriceStr = binding.etOriginalPrice.text.toString().trim()
        val stockStr = binding.etStock.text.toString().trim()
        val category = binding.spCategory.selectedItem?.toString() ?: "Sensors"

        // Validation
        when {
            name.isBlank() -> { binding.etName.error = "Product name required"; binding.etName.requestFocus(); return }
            description.isBlank() -> { binding.etDescription.error = "Description required"; binding.etDescription.requestFocus(); return }
            priceStr.isBlank() -> { binding.etPrice.error = "Price required"; binding.etPrice.requestFocus(); return }
            stockStr.isBlank() -> { binding.etStock.error = "Stock quantity required"; binding.etStock.requestFocus(); return }
        }

        val price = priceStr.toDoubleOrNull() ?: run {
            binding.etPrice.error = "Enter valid price"; return
        }
        val originalPrice = originalPriceStr.toDoubleOrNull() ?: price
        val stock = stockStr.toIntOrNull() ?: run {
            binding.etStock.error = "Enter valid stock number"; return
        }

        if (price <= 0) { binding.etPrice.error = "Price must be greater than 0"; return }
        if (stock < 0) { binding.etStock.error = "Stock cannot be negative"; return }

        // ✅ Build imageUrl — use base64 if image picked, else generate placeholder
        val imageUrl = if (!selectedImageBase64.isNullOrEmpty()) {
            "data:image/jpeg;base64,$selectedImageBase64"
        } else {
            // Auto-generate colored placeholder based on category
            val color = when (category) {
                "Microcontrollers" -> "1565C0"
                "Sensors" -> "00695C"
                "Modules" -> "6A1B9A"
                "Robotics" -> "B71C1C"
                "Power" -> "4A148C"
                "Displays" -> "212121"
                "Wires" -> "2E7D32"
                "Smart Home" -> "E65100"
                else -> "546E7A"
            }
            "https://placehold.co/400x400/$color/white?text=${name.take(6).replace(" ", "+")}"
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSubmit.isEnabled = false

        val product = Product(
            name = name,
            description = description,
            category = category,
            price = price,
            originalPrice = originalPrice,
            imageUrl = imageUrl,
            stock = stock,
            rating = 0f,
            ratingCount = 0,
            deliveryTime = "30 mins",
            isAvailable = true
        )

        lifecycleScope.launch {
            try {
                FirebaseFirestore.getInstance().collection("products").add(product).await()
                Toast.makeText(this@AddProductActivity,
                    "Product '$name' added successfully!", Toast.LENGTH_LONG).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@AddProductActivity,
                    "Failed to add product: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.progressBar.visibility = View.GONE
                binding.btnSubmit.isEnabled = true
            }
        }
    }
}
