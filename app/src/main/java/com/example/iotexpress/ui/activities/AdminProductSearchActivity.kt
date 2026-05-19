package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.databinding.ActivityAdminProductSearchBinding
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AdminProductSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminProductSearchBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminProductSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnSearch.setOnClickListener { performSearch() }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else false
        }
    }

    private fun performSearch() {
        val query = binding.etSearch.text.toString().trim()
        if (query.isEmpty()) return

        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(binding.etSearch.windowToken, 0)

        binding.progressBar.visibility = View.VISIBLE
        binding.cardResult.visibility = View.GONE
        binding.cardNewProduct.visibility = View.GONE
        binding.layoutHint.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Search in products (try exact match first, then substring scan)
                val allProducts = db.collection("products").get().await()
                val matchedProduct = allProducts.documents.firstOrNull { doc ->
                    (doc.getString("name") ?: "").contains(query, ignoreCase = true)
                }

                // Count orders containing this product name
                val allOrders = db.collection("orders").get().await()
                var timesOrdered = 0
                val uniqueBuyers = mutableSetOf<String>()

                for (orderDoc in allOrders.documents) {
                    @Suppress("UNCHECKED_CAST")
                    val items = orderDoc.get("items") as? List<Map<String, Any>> ?: continue
                    val found = items.any { item ->
                        (item["name"] as? String)?.contains(query, ignoreCase = true) == true
                    }
                    if (found) {
                        timesOrdered++
                        val buyerId = orderDoc.getString("userId")
                            ?: orderDoc.getString("userEmail") ?: ""
                        if (buyerId.isNotEmpty()) uniqueBuyers.add(buyerId)
                    }
                }

                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE

                    if (matchedProduct == null) {
                        // Not in database
                        binding.cardNewProduct.visibility = View.VISIBLE
                        binding.tvNewProductMsg.text =
                            "\"$query\" is a new product not in the database"
                    } else {
                        val name = matchedProduct.getString("name") ?: query
                        val category = matchedProduct.getString("category") ?: ""
                        val price = matchedProduct.getDouble("price") ?: 0.0
                        val stock = matchedProduct.getLong("stock")?.toInt() ?: 0

                        val demandLabel = when {
                            timesOrdered >= 20 -> "🔥 Very High"
                            timesOrdered >= 10 -> "📈 High"
                            timesOrdered >= 3  -> "➡️ Medium"
                            timesOrdered >= 1  -> "📉 Low"
                            else               -> "⬇️ No Orders Yet"
                        }
                        val demandColor = when {
                            timesOrdered >= 20 -> 0xFFD32F2F.toInt()
                            timesOrdered >= 10 -> 0xFFF57F17.toInt()
                            timesOrdered >= 3  -> 0xFF1565C0.toInt()
                            else               -> 0xFF888888.toInt()
                        }

                        binding.cardResult.visibility = View.VISIBLE
                        binding.tvResultName.text = name
                        binding.tvResultCategory.text = category
                        binding.tvResultPrice.text = "₹${price.toInt()}"
                        binding.tvResultStock.text = stock.toString()
                        binding.tvResultOrders.text = timesOrdered.toString()
                        binding.tvResultBuyers.text = uniqueBuyers.size.toString()
                        binding.tvDemandLevel.text = demandLabel
                        binding.tvDemandLevel.setBackgroundColor(demandColor)
                        binding.tvDemandLevel.setTextColor(0xFFFFFFFF.toInt())
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.layoutHint.visibility = View.VISIBLE
                }
            }
        }
    }
}