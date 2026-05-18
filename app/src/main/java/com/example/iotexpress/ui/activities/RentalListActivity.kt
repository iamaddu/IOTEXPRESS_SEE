package com.example.iotexpress.ui.activities

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.databinding.ActivityRentalListBinding
import com.example.iotexpress.models.Product
import com.example.iotexpress.repository.ProductRepository
import com.example.iotexpress.ui.adapters.RentalAdapter
import com.example.iotexpress.utils.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class RentalListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRentalListBinding
    private lateinit var adapter: RentalAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRentalListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = RentalAdapter(emptyList()) { product ->
            showRentalDialog(product)
        }

        binding.rvRentals.layoutManager = LinearLayoutManager(this)
        binding.rvRentals.adapter = adapter

        loadRentalProducts()
    }

    private fun showRentalDialog(product: Product) {
        val rentPerDay = (product.price * 0.10).toInt().coerceAtLeast(1)

        val message = StringBuilder()
        message.append("📦 Product: ${product.name}\n\n")
        message.append("💰 Buy price: ₹${product.price.toInt()}\n")
        message.append("📅 Rent price: ₹$rentPerDay/day\n\n")
        message.append("Choose number of days:\n")
        message.append("• 1 day  = ₹$rentPerDay\n")
        message.append("• 3 days = ₹${rentPerDay * 3}\n")
        message.append("• 7 days = ₹${rentPerDay * 7}\n\n")
        message.append("💡 You save ₹${product.price.toInt() - rentPerDay} vs buying!")

        AlertDialog.Builder(this)
            .setTitle("🗓️ Rent ${product.name}")
            .setMessage(message.toString())
            .setPositiveButton("Rent for 1 Day (₹$rentPerDay)") { _, _ ->
                confirmRental(product, 1, rentPerDay)
            }
            .setNeutralButton("Rent for 3 Days (₹${rentPerDay * 3})") { _, _ ->
                confirmRental(product, 3, rentPerDay * 3)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmRental(product: Product, days: Int, totalCost: Int) {
        val dueDate = getDueDate(days)

        AlertDialog.Builder(this)
            .setTitle("✅ Rental Confirmed!")
            .setMessage(
                "🎉 You've rented:\n\n" +
                        "📦 ${product.name}\n" +
                        "📅 Duration: $days day(s)\n" +
                        "💰 Total Cost: ₹$totalCost\n" +
                        "🚀 Delivery: Within 30 mins\n" +
                        "↩️ Return by: $dueDate\n\n" +
                        "Payment: Cash on Delivery"
            )
            .setPositiveButton("OK") { _, _ ->
                // ✅ Save rental to Firestore
                saveRentalToFirestore(product, days, totalCost, dueDate)
            }
            .show()
    }

    private fun saveRentalToFirestore(product: Product, days: Int, totalCost: Int, dueDate: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()

        val rental = hashMapOf(
            "productId"   to product.productId,
            "productName" to product.name,
            "imageUrl"    to product.imageUrl,
            "days"        to days,
            "totalCost"   to totalCost,
            "dueDate"     to dueDate,
            "status"      to "Active",
            "bookedAt"    to com.google.firebase.Timestamp.now()
        )

        db.collection("rentals")
            .document(uid)
            .collection("myRentals")
            .add(rental)
            .addOnSuccessListener {
                Toast.makeText(this,
                    "✅ Rental booked for ${product.name}!", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener {
                Toast.makeText(this,
                    "Booked! (sync error: ${it.message})", Toast.LENGTH_SHORT).show()
            }
    }

    private fun getDueDate(days: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_MONTH, days)
        val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
        return sdf.format(cal.time)
    }

    private fun loadRentalProducts() {
        lifecycleScope.launch {
            val result = ProductRepository().getAllProducts()
            when (result) {
                is Resource.Success -> {
                    val rentables = result.data?.filter { it.stock > 0 } ?: emptyList()
                    if (rentables.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.rvRentals.visibility = View.GONE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                        binding.rvRentals.visibility = View.VISIBLE
                        adapter.updateRentals(rentables)
                    }
                }
                is Resource.Error -> {
                    Toast.makeText(this@RentalListActivity,
                        result.message ?: "Error loading rentals", Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }
}