package com.mytvhome.launcher.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mytvhome.launcher.R

data class SettingsRow(val title: String, val value: String, val onSelect: () -> Unit)

class SettingsAdapter(private val rows: List<SettingsRow>) :
    RecyclerView.Adapter<SettingsAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvTitle)
        val value: TextView = view.findViewById(R.id.tvValue)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_settings_section, parent, false)
        FocusScaleHelper.attach(v)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = rows[position]
        holder.title.text = row.title
        holder.value.text = row.value
        holder.itemView.setOnClickListener { row.onSelect() }
    }

    override fun getItemCount() = rows.size
}
