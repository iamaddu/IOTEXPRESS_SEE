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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream

class AddProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddProductBinding
    private var selectedImageBase64: String? = null

    private val categories = listOf(
        "Microcontrollers",
        "Sensors",
        "Modules",
        "Robotics",
        "Power",
        "Displays",
        "Wires",
        "Smart Home",
        "Tools"
    )

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                processAndShowImage(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        binding.spCategory.adapter = adapter

        binding.btnPickImage.setOnClickListener {
            openGallery()
        }

        binding.ivProductPreview.setOnClickListener {
            openGallery()
        }

        binding.btnSubmit.setOnClickListener {
            submitProduct()
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }

        pickImageLauncher.launch(intent)
    }

    private fun processAndShowImage(uri: Uri) {

        try {

            val stream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(stream)

            stream?.close()

            binding.ivProductPreview.setImageBitmap(bitmap)

            binding.tvImageStatus.text = "✅ Image selected"

            binding.tvImageStatus.setTextColor(
                getColor(com.example.iotexpress.R.color.success)
            )

            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                400,
                400,
                true
            )

            val out = ByteArrayOutputStream()

            scaled.compress(
                Bitmap.CompressFormat.JPEG,
                75,
                out
            )

            selectedImageBase64 = Base64.encodeToString(
                out.toByteArray(),
                Base64.DEFAULT
            )

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Failed to load image: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun submitProduct() {

        val name = binding.etName.text.toString().trim()

        val description = binding.etDescription.text
            .toString()
            .trim()

        val priceStr = binding.etPrice.text
            .toString()
            .trim()

        val origPriceStr = binding.etOriginalPrice.text
            .toString()
            .trim()

        val stockStr = binding.etStock.text
            .toString()
            .trim()

        val category = binding.spCategory.selectedItem
            ?.toString() ?: "Sensors"

        // ✅ Validation

        when {

            name.isBlank() -> {
                binding.etName.error = "Required"
                binding.etName.requestFocus()
                return
            }

            description.isBlank() -> {
                binding.etDescription.error = "Required"
                binding.etDescription.requestFocus()
                return
            }

            priceStr.isBlank() -> {
                binding.etPrice.error = "Required"
                binding.etPrice.requestFocus()
                return
            }

            stockStr.isBlank() -> {
                binding.etStock.error = "Required"
                binding.etStock.requestFocus()
                return
            }
        }

        val price = priceStr.toDoubleOrNull()
            ?: run {
                binding.etPrice.error = "Enter valid price"
                return
            }

        val originalPrice = origPriceStr.toDoubleOrNull()
            ?: price

        val stock = stockStr.toIntOrNull()
            ?: run {
                binding.etStock.error = "Enter valid number"
                return
            }

        if (price <= 0) {

            binding.etPrice.error = "Must be > 0"
            return
        }

        if (stock < 0) {

            binding.etStock.error = "Cannot be negative"
            return
        }

        // ✅ Image handling

        val imageUrl = if (!selectedImageBase64.isNullOrEmpty()) {

            "data:image/jpeg;base64,$selectedImageBase64"

        } else {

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

            "https://placehold.co/400x400/$color/white?text=${
                name.take(6).replace(" ", "+")
            }"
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

                // ✅ Save to pending_products instead of products

                val ref = FirebaseFirestore.getInstance()
                    .collection("pending_products")
                    .document()

                val withId = product.copy(
                    id = ref.id,
                    productId = ref.id
                )

                val productData = hashMapOf<String, Any>(

                    "id" to withId.id,
                    "productId" to withId.productId,
                    "name" to withId.name,
                    "description" to withId.description,
                    "category" to withId.category,
                    "price" to withId.price,
                    "originalPrice" to withId.originalPrice,
                    "imageUrl" to withId.imageUrl,
                    "stock" to withId.stock,
                    "rating" to withId.rating,
                    "ratingCount" to withId.ratingCount,
                    "deliveryTime" to withId.deliveryTime,
                    "isAvailable" to withId.isAvailable,

                    // ✅ Seller Info

                    "sellerEmail" to (
                            FirebaseAuth.getInstance()
                                .currentUser
                                ?.email ?: "unknown"
                            ),

                    "sellerId" to (
                            FirebaseAuth.getInstance()
                                .currentUser
                                ?.uid ?: ""
                            ),

                    // ✅ Admin Approval System

                    "status" to "pending",
                    "submittedAt" to System.currentTimeMillis(),
                    "adminFeedback" to ""
                )

                // ✅ Save product

                ref.set(productData).await()

                // ✅ Create admin notification

                val notification = hashMapOf(

                    "type" to "new_product",

                    "productName" to name,

                    "sellerEmail" to (
                            FirebaseAuth.getInstance()
                                .currentUser
                                ?.email ?: ""
                            ),

                    "message" to
                            "New product \"$name\" submitted for review",

                    "read" to false,

                    "timestamp" to System.currentTimeMillis()
                )

                FirebaseFirestore.getInstance()
                    .collection("admin_notifications")
                    .add(notification)
                    .await()

                binding.progressBar.visibility = View.GONE
                binding.btnSubmit.isEnabled = true

                Toast.makeText(
                    this@AddProductActivity,
                    "✅ Product submitted for admin review!",
                    Toast.LENGTH_LONG
                ).show()

                finish()

            } catch (e: Exception) {

                binding.progressBar.visibility = View.GONE
                binding.btnSubmit.isEnabled = true

                Toast.makeText(
                    this@AddProductActivity,
                    "Failed: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}