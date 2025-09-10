package com.example.testuiflow

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.testuiflow.model.ProxyProfile
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.radiobutton.MaterialRadioButton

class ProxyProfileAdapter(
    private val listener: Listener,
) : ListAdapter<ProxyProfile, ProxyProfileAdapter.VH>(Diff) {

    interface Listener {
        fun onRadioSelected(item: ProxyProfile)
        fun onToggleEnabled(item: ProxyProfile, enabled: Boolean)
        fun onOverflow(anchor: View, item: ProxyProfile)
    }

    object Diff : DiffUtil.ItemCallback<ProxyProfile>() {
        override fun areItemsTheSame(oldItem: ProxyProfile, newItem: ProxyProfile) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: ProxyProfile, newItem: ProxyProfile) = oldItem == newItem
    }

    var activeCandidateId: String? = null
        set(value) { field = value; notifyDataSetChanged() }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_proxy_profile, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val radio: MaterialRadioButton = itemView.findViewById(R.id.radio_active)
        private val name: TextView = itemView.findViewById(R.id.tv_name)
        private val summary: TextView = itemView.findViewById(R.id.tv_summary)
        private val enabled: MaterialSwitch = itemView.findViewById(R.id.switch_enabled)
        private val overflow: ImageButton = itemView.findViewById(R.id.btn_overflow)

        fun bind(item: ProxyProfile) {
            name.text = item.name
            val user = item.username ?: "—"
            val auth = item.authType.name.lowercase().replaceFirstChar { it.titlecase() }
            summary.text = "${item.domain}:${item.port} • Auth: ${auth} • ${user}"

            radio.isEnabled = item.enabled
            radio.isChecked = item.id == activeCandidateId

            enabled.setOnCheckedChangeListener(null)
            enabled.isChecked = item.enabled

            radio.setOnClickListener { listener.onRadioSelected(item) }
            enabled.setOnCheckedChangeListener { _, isChecked -> listener.onToggleEnabled(item, isChecked) }
            overflow.setOnClickListener { listener.onOverflow(it, item) }

            // 點擊整卡片也可選 Radio
            itemView.setOnClickListener { if (item.enabled) listener.onRadioSelected(item) }
        }
    }
}