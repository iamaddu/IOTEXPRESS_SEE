package com.example.iotexpress.ui.activities

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.iotexpress.adapters.TopProductAdapter
import com.example.iotexpress.databinding.ActivityAdminAnalyticsBinding
import com.example.iotexpress.models.Order
import com.example.iotexpress.models.TopProduct
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

class AdminAnalyticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminAnalyticsBinding

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminAnalyticsBinding.inflate(layoutInflater)

        setContentView(binding.root)

        setupRecyclerView()

        loadAnalytics()

        setupExportButton()
    }

    private fun setupRecyclerView() {

        binding.recyclerTopProducts.layoutManager =
            LinearLayoutManager(this)
    }

    private fun loadAnalytics() {

        db.collection("orders")
            .get()
            .addOnSuccessListener { result ->

                val orders = result.toObjects(Order::class.java)

                setupRevenueChart(orders)

                setupTopProducts(orders)

                setupCategoryDistribution(orders)
            }
    }

    private fun setupRevenueChart(
        orders: List<Order>
    ) {

        val revenueMap = mutableMapOf<String, Float>()

        val sdf = SimpleDateFormat(
            "MMM",
            Locale.getDefault()
        )

        orders.forEach { order ->

            val month = sdf.format(
                order.orderDate.toDate()
            )

            revenueMap[month] =
                revenueMap.getOrDefault(month, 0f) +
                        order.totalAmount.toFloat()
        }

        val entries = ArrayList<BarEntry>()

        val labels = ArrayList<String>()

        revenueMap.entries.forEachIndexed { index, entry ->

            entries.add(
                BarEntry(index.toFloat(), entry.value)
            )

            labels.add(entry.key)
        }

        val dataSet = BarDataSet(
            entries,
            "Revenue"
        )

        dataSet.color = Color.parseColor("#2563EB")

        val data = BarData(dataSet)

        binding.barChart.data = data

        binding.barChart.xAxis.valueFormatter =
            IndexAxisValueFormatter(labels)

        binding.barChart.invalidate()
    }

    private fun setupTopProducts(
        orders: List<Order>
    ) {

        val productMap =
            mutableMapOf<String, Pair<Int, Double>>()

        orders.forEach { order ->

            order.items.forEach { item ->

                val current =
                    productMap[item.name]

                val quantity =
                    (current?.first ?: 0) + item.quantity

                val revenue =
                    (current?.second ?: 0.0) +
                            (item.price * item.quantity)

                productMap[item.name] =
                    Pair(quantity, revenue)
            }
        }

        val topProducts =
            productMap.map {

                TopProduct(
                    it.key,
                    it.value.first,
                    it.value.second
                )

            }.sortedByDescending {
                it.unitsSold
            }.take(5)

        binding.recyclerTopProducts.adapter =
            TopProductAdapter(topProducts)
    }

    private fun setupCategoryDistribution(
        orders: List<Order>
    ) {

        val totalOrders = orders.size

        val categoryMap =
            mutableMapOf<String, Int>()

        orders.forEach { order ->

            order.items.forEach { item ->

                val category =
                    getCategoryFromName(item.name)

                categoryMap[category] =
                    categoryMap.getOrDefault(category, 0) + 1
            }
        }

        categoryMap.forEach { entry ->

            val percentage =
                ((entry.value.toFloat() / totalOrders) * 100).toInt()

            addCategoryRow(
                entry.key,
                percentage
            )
        }
    }

    private fun addCategoryRow(
        category: String,
        percentage: Int
    ) {

        val container = binding.categoryContainer

        val layout = LinearLayout(this)

        layout.orientation = LinearLayout.VERTICAL

        layout.setPadding(0, 0, 0, 24)

        val textView = TextView(this)

        textView.text = "$category ($percentage%)"

        val progress =
            LinearProgressIndicator(this)

        progress.progress = percentage

        layout.addView(textView)

        layout.addView(progress)

        container.addView(layout)
    }

    private fun getCategoryFromName(
        name: String
    ): String {

        return when {

            name.contains(
                "sensor",
                true
            ) -> "Sensors"

            name.contains(
                "arduino",
                true
            ) -> "Microcontrollers"

            name.contains(
                "esp",
                true
            ) -> "IoT Modules"

            else -> "Others"
        }
    }

    private fun setupExportButton() {

        binding.btnExportReport.setOnClickListener {

            val summaryText = """
                IoTExpress Analytics Report
                
                Revenue analytics generated successfully.
                
                Top selling products included.
                
                Category distribution calculated.
            """.trimIndent()

            val intent =
                Intent(Intent.ACTION_SEND)

            intent.type = "text/plain"

            intent.putExtra(
                Intent.EXTRA_TEXT,
                summaryText
            )

            startActivity(
                Intent.createChooser(
                    intent,
                    "Share Report"
                )
            )
        }
    }
}