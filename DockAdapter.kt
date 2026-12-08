package com.atomic.workbench.ui

import android.content.pm.ApplicationInfo
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.atomic.workbench.databinding.ItemDockAppBinding

data class DockAppItem(
    val packageName: String,
    val label: String,
    val appInfo: ApplicationInfo,
    var isRunning: Boolean = false
)

class DockAdapter(
    private val items: List<DockAppItem>,
    private val onClick: (DockAppItem) -> Unit
) : RecyclerView.Adapter<DockAdapter.DockViewHolder>() {

    inner class DockViewHolder(val binding: ItemDockAppBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DockViewHolder {
        val binding = ItemDockAppBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DockViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DockViewHolder, position: Int) {
        val item = items[position]
        val pm = holder.itemView.context.packageManager
        holder.binding.ivIcon.setImageDrawable(item.appInfo.loadIcon(pm))
        holder.binding.tvRunningDot.visibility = if (item.isRunning) View.VISIBLE else View.GONE
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
