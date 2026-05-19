package com.example.iotexpress.ui.activities

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R

import android.content.Intent
import androidx.appcompat.app.AlertDialog
import com.google.firebase.firestore.FirebaseFirestore
class AdminProductAdapter(
    private val products: List<HashMap<String, Any>>
) : RecyclerView.Adapter<AdminProductAdapter.ProductViewHolder>() {

    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvName: TextView = itemView.findViewById(R.id.tvName)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvStock: TextView = itemView.findViewById(R.id.tvStock)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_product, parent, false)

        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {

        val product = products[position]


        holder.itemView.setOnLongClickListener {

            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Delete Product")
                .setMessage("Delete ${product["name"]}?")

                .setPositiveButton("Delete") { _, _ ->

                    FirebaseFirestore.getInstance()
                        .collection("products")
                        .document(product["id"].toString())
                        .delete()
                }

                .setNegativeButton("Cancel", null)
                .show()

            true
        }

        holder.tvName.text = product["name"].toString()

        holder.tvPrice.text = "₹${product["price"]}"

        holder.tvStock.text = "Stock: ${product["stock"]}"

        holder.itemView.setOnClickListener {

            val intent = android.content.Intent(
                holder.itemView.context,
                AdminEditProductActivity::class.java
            )

            intent.putExtra("productId", product["id"].toString())
            intent.putExtra("name", product["name"].toString())
            intent.putExtra("price", product["price"].toString().toDouble())
            intent.putExtra("stock", product["stock"].toString().toLong())

            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int {
        return products.size
    }
}