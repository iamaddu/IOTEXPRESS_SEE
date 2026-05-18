package com.example.iotexpress.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.databinding.ActivityMyRentalsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

class MyRentalsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyRentalsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyRentalsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // "Browse Rentals" in empty state
        binding.btnGoRent?.setOnClickListener {
            startActivity(Intent(this, RentalListActivity::class.java))
            finish()
        }

        loadMyRentals()
    }

    private fun loadMyRentals() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.progressBar.visibility = View.VISIBLE

        FirebaseFirestore.getInstance()
            .collection("rentals")
            .document(uid)
            .collection("myRentals")
            .get()
            .addOnSuccessListener { snapshot ->
                binding.progressBar.visibility = View.GONE

                if (snapshot.isEmpty) {
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.rvMyRentals.visibility = View.GONE
                } else {
                    binding.tvEmpty.visibility = View.GONE
                    binding.rvMyRentals.visibility = View.VISIBLE

                    val rentals = snapshot.documents
                        .mapNotNull { it.data }
                        .sortedByDescending {
                            (it["bookedAt"] as? Timestamp)?.seconds ?: 0L
                        }

                    binding.rvMyRentals.layoutManager = LinearLayoutManager(this)
                    binding.rvMyRentals.adapter = MyRentalsAdapter(rentals)
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to load: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}

class MyRentalsAdapter(
    private val rentals: List<Map<String, Any>>
) : RecyclerView.Adapter<MyRentalsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(com.example.iotexpress.R.id.tvRentalName)
        val tvDays: TextView = view.findViewById(com.example.iotexpress.R.id.tvRentalDays)
        val tvCost: TextView = view.findViewById(com.example.iotexpress.R.id.tvRentalCost)
        val tvDueDate: TextView = view.findViewById(com.example.iotexpress.R.id.tvRentalDueDate)
        val tvStatus: TextView = view.findViewById(com.example.iotexpress.R.id.tvRentalStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(com.example.iotexpress.R.layout.item_my_rental, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val rental = rentals[position]

        holder.tvName.text = rental["productName"] as? String ?: "Product"
        holder.tvDays.text = "${rental["days"]} day(s)"
        holder.tvCost.text = "₹${rental["totalCost"]}"

        // Format due date nicely
        val dueDate = rental["dueDate"] as? String ?: ""
        holder.tvDueDate.text = dueDate

        val status = rental["status"] as? String ?: "Active"
        holder.tvStatus.text = status

        // Color code status
        if (status == "Active") {
            holder.tvStatus.setBackgroundResource(com.example.iotexpress.R.drawable.bg_tag_green)
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#00A152"))
        } else {
            holder.tvStatus.setBackgroundResource(com.example.iotexpress.R.drawable.bg_tag_blue)
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#1565C0"))
        }
    }

    override fun getItemCount() = rentals.size
}
