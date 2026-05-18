package com.example.iotexpress.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R
import com.example.iotexpress.models.TopProduct

class TopProductAdapter(
    private val products: List<TopProduct>
) : RecyclerView.Adapter<TopProductAdapter.TopProductViewHolder>() {

    inner class TopProductViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val txtRank: TextView = view.findViewById(R.id.txtRank)
        val txtProductName: TextView =
            view.findViewById(R.id.txtProductName)
        val txtUnitsSold: TextView =
            view.findViewById(R.id.txtUnitsSold)
        val txtRevenue: TextView =
            view.findViewById(R.id.txtRevenue)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): TopProductViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_top_product, parent, false)

        return TopProductViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: TopProductViewHolder,
        position: Int
    ) {

        val product = products[position]

        holder.txtRank.text = (position + 1).toString()

        holder.txtProductName.text = product.productName

        holder.txtUnitsSold.text =
            "Units Sold: ${product.unitsSold}"

        holder.txtRevenue.text =
            "₹${product.revenue.toInt()}"

        when(position) {

            0 -> holder.txtRank.setBackgroundColor(
                Color.parseColor("#FFD700")
            )

            1 -> holder.txtRank.setBackgroundColor(
                Color.parseColor("#C0C0C0")
            )

            2 -> holder.txtRank.setBackgroundColor(
                Color.parseColor("#CD7F32")
            )
        }
    }

    override fun getItemCount(): Int {
        return products.size
    }
}