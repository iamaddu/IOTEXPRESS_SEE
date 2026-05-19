package com.example.iotexpress.ui.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.iotexpress.R
import com.example.iotexpress.databinding.ActivityAdminProductApprovalBinding
import com.google.android.material.button.MaterialButton
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AdminProductApprovalActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminProductApprovalBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminProductApprovalBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        binding.rvPendingProducts.layoutManager = LinearLayoutManager(this)
        loadPendingProducts()
    }

    override fun onResume() {
        super.onResume()
        loadPendingProducts()
    }

    fun loadPendingProducts() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvEmpty.visibility = View.GONE
        binding.rvPendingProducts.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = db.collection("pending_products")
                    .whereEqualTo("status", "pending")
                    .get().await()
                val docs = snapshot.documents

                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    if (docs.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                    } else {
                        binding.rvPendingProducts.visibility = View.VISIBLE
                        binding.rvPendingProducts.adapter = PendingProductAdapter(docs) {
                            loadPendingProducts()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(
                        this@AdminProductApprovalActivity,
                        "Error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}

class PendingProductAdapter(
    private val docs: List<DocumentSnapshot>,
    private val onRefresh: () -> Unit
) : RecyclerView.Adapter<PendingProductAdapter.VH>() {

    private val db = FirebaseFirestore.getInstance()

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivPendingProduct)
        val tvName: TextView = view.findViewById(R.id.tvPendingName)
        val tvCategory: TextView = view.findViewById(R.id.tvPendingCategory)
        val tvPrice: TextView = view.findViewById(R.id.tvPendingPrice)
        val tvStock: TextView = view.findViewById(R.id.tvPendingStock)
        val tvDesc: TextView = view.findViewById(R.id.tvPendingDesc)
        val tvAddedBy: TextView = view.findViewById(R.id.tvAddedBy)
        val btnApprove: MaterialButton = view.findViewById(R.id.btnApprove)
        val btnDecline: MaterialButton = view.findViewById(R.id.btnDecline)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pending_product, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val doc = docs[position]

        holder.tvName.text = doc.getString("name") ?: "Unknown"
        holder.tvCategory.text = doc.getString("category") ?: "Uncategorized"
        holder.tvPrice.text = "₹${(doc.getDouble("price") ?: 0.0).toInt()}"
        holder.tvStock.text = "Stock: ${doc.getLong("stock") ?: 0}"
        holder.tvDesc.text = doc.getString("description") ?: "No description"
        holder.tvAddedBy.text = "Submitted by: ${doc.getString("sellerEmail") ?: "Unknown"}"

        Glide.with(holder.itemView.context)
            .load(doc.getString("imageUrl"))
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .centerCrop()
            .into(holder.ivImage)

        holder.btnApprove.setOnClickListener {
            showFeedbackDialog(
                context = holder.itemView.context,
                title = "Approve Product",
                hint = "Reason for approval (optional)",
                positiveLabel = "Approve",
                positiveColor = 0xFF1D9E75.toInt()
            ) { feedback ->
                holder.btnApprove.isEnabled = false
                holder.btnDecline.isEnabled = false
                approveProduct(doc, feedback, holder)
            }
        }

        holder.btnDecline.setOnClickListener {
            showFeedbackDialog(
                context = holder.itemView.context,
                title = "Decline Product",
                hint = "Please give a reason for rejection...",
                positiveLabel = "Decline",
                positiveColor = 0xFFD32F2F.toInt()
            ) { feedback ->
                holder.btnApprove.isEnabled = false
                holder.btnDecline.isEnabled = false
                declineProduct(doc, feedback, holder)
            }
        }
    }

    private fun showFeedbackDialog(
        context: android.content.Context,
        title: String,
        hint: String,
        positiveLabel: String,
        positiveColor: Int,
        onConfirm: (String) -> Unit
    ) {
        val editText = EditText(context).apply {
            this.hint = hint
            setPadding(48, 24, 48, 8)
            minLines = 2
        }

        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(editText)
            .setPositiveButton(positiveLabel) { _, _ ->
                onConfirm(editText.text.toString().trim())
            }
            .setNegativeButton("Cancel", null)
            .show()
            .getButton(AlertDialog.BUTTON_POSITIVE)
            ?.setTextColor(positiveColor)
    }

    private fun approveProduct(doc: DocumentSnapshot, feedback: String, holder: VH) {
        val productData = (doc.data ?: return).toMutableMap()
        productData["status"] = "approved"
        productData["adminFeedback"] = feedback.ifEmpty { "Approved by admin" }
        productData["reviewedAt"] = System.currentTimeMillis()

        db.collection("products").add(productData)
            .addOnSuccessListener {
                // Update the pending entry to "approved" so seller can see
                db.collection("pending_products").document(doc.id)
                    .update(
                        mapOf(
                            "status" to "approved",
                            "adminFeedback" to (feedback.ifEmpty { "Approved by admin" }),
                            "reviewedAt" to System.currentTimeMillis()
                        )
                    )
                    .addOnSuccessListener { onRefresh() }
            }
            .addOnFailureListener {
                holder.btnApprove.isEnabled = true
                holder.btnDecline.isEnabled = true
                Toast.makeText(holder.itemView.context, "Failed to approve", Toast.LENGTH_SHORT).show()
            }
    }

    private fun declineProduct(doc: DocumentSnapshot, feedback: String, holder: VH) {
        val reason = feedback.ifEmpty { "Does not meet requirements" }
        db.collection("pending_products").document(doc.id)
            .update(
                mapOf(
                    "status" to "declined",
                    "adminFeedback" to reason,
                    "reviewedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener { onRefresh() }
            .addOnFailureListener {
                holder.btnApprove.isEnabled = true
                holder.btnDecline.isEnabled = true
                Toast.makeText(holder.itemView.context, "Failed to decline", Toast.LENGTH_SHORT).show()
            }
    }

    override fun getItemCount() = docs.size
}