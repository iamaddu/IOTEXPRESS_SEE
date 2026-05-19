package com.example.iotexpress.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.iotexpress.R

class DemandAdapter(
    private var data: List<Pair<String, Int>>
) : RecyclerView.Adapter<DemandAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvRank: TextView = view.findViewById(R.id.tvRank)
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvQty: TextView = view.findViewById(R.id.tvQty)
        val tvBadge: TextView = view.findViewById(R.id.tvBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_demand, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val (name, qty) = data[position]
        holder.tvRank.text = "#${position + 1}"
        holder.tvName.text = name
        holder.tvQty.text = "$qty sold"
        holder.tvBadge.text = when {
            position == 0 -> "🥇 Top Selling"
            position == 1 -> "🥈 #2"
            position == 2 -> "🥉 #3"
            else -> "📈 Trending"
        }
    }

    override fun getItemCount(): Int = data.size

    fun updateData(newData: List<Pair<String, Int>>) {
        data = newData
        notifyDataSetChanged()
    }
}