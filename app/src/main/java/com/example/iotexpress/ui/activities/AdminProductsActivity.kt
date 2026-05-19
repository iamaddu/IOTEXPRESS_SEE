package com.example.iotexpress.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R
import com.google.firebase.firestore.FirebaseFirestore

import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.ArrayAdapter
class AdminProductsActivity : AppCompatActivity() {

    private lateinit var recyclerProducts: RecyclerView
    private lateinit var etDiscount: EditText
    private lateinit var btnApplyDiscount: Button
    private lateinit var spinnerCategory: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_products)

        spinnerCategory = findViewById(R.id.spinnerCategory)
        val categories = arrayOf(
            "All",
            "Sensors",
            "Microcontrollers",
            "Modules",
            "Accessories"
        )

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        spinnerCategory.adapter = spinnerAdapter

        etDiscount = findViewById(R.id.etDiscount)
        btnApplyDiscount = findViewById(R.id.btnApplyDiscount)

        recyclerProducts = findViewById(R.id.recyclerProducts)

        recyclerProducts.layoutManager = LinearLayoutManager(this)

        loadProducts()
    }

    private fun loadProducts() {

        val db = FirebaseFirestore.getInstance()

        db.collection("products")
            .get()
            .addOnSuccessListener { result ->

                val productList = ArrayList<HashMap<String, Any>>()

                for (document in result) {

                    val product = HashMap<String, Any>()

                    product["id"] = document.id
                    product["name"] = document.getString("name") ?: ""
                    product["price"] = document.getDouble("price") ?: 0
                    product["stock"] = document.getLong("stock") ?: 0

                    productList.add(product)
                }

                val adapter = AdminProductAdapter(productList)

                recyclerProducts.adapter = adapter

                btnApplyDiscount.setOnClickListener {

                    val discount = etDiscount.text.toString().toDoubleOrNull() ?: 0.0

                    val selectedCategory = spinnerCategory.selectedItem.toString()

                    applyDiscount(discount, selectedCategory)
                }
            }
    }
    private fun applyDiscount(discount: Double, category: String) {

        val db = FirebaseFirestore.getInstance()

        val query = if (category == "All") {
            db.collection("products")
        } else {
            db.collection("products")
                .whereEqualTo("category", category)
        }

        query.get()
            .addOnSuccessListener { result ->

                val batch = db.batch()

                for (document in result) {

                    val oldPrice = document.getDouble("price") ?: 0.0

                    val newPrice = oldPrice * (1 - discount / 100)

                    batch.update(
                        document.reference,
                        "price",
                        newPrice
                    )
                }

                batch.commit()
            }
    }
}