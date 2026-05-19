package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.iotexpress.R
import com.google.firebase.firestore.FirebaseFirestore

class AdminEditProductActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_edit_product)

        val etName = findViewById<EditText>(R.id.etName)
        val etPrice = findViewById<EditText>(R.id.etPrice)
        val etStock = findViewById<EditText>(R.id.etStock)
        val btnSave = findViewById<Button>(R.id.btnSave)

        val productId = intent.getStringExtra("productId") ?: ""

        etName.setText(intent.getStringExtra("name"))
        etPrice.setText(intent.getDoubleExtra("price", 0.0).toString())
        etStock.setText(intent.getLongExtra("stock", 0).toString())

        btnSave.setOnClickListener {

            val newName = etName.text.toString()
            val newPrice = etPrice.text.toString().toDoubleOrNull() ?: 0.0
            val newStock = etStock.text.toString().toIntOrNull() ?: 0

            val db = FirebaseFirestore.getInstance()

            db.collection("products")
                .document(productId)
                .update(
                    mapOf(
                        "name" to newName,
                        "price" to newPrice,
                        "stock" to newStock
                    )
                )
                .addOnSuccessListener {

                    Toast.makeText(this, "Product Updated", Toast.LENGTH_SHORT).show()

                    finish()
                }
                .addOnFailureListener {

                    Toast.makeText(this, "Update Failed", Toast.LENGTH_SHORT).show()
                }
        }
    }
}