package com.virex.browser

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.virex.browser.databinding.ItemTabBinding

class TabAdapter(
    private val tabs: List<BrowserTab>,
    private val isCurrent: (BrowserTab) -> Boolean,
    private val onSelect: (BrowserTab) -> Unit,
    private val onClose: (BrowserTab) -> Unit
) : RecyclerView.Adapter<TabAdapter.VH>() {

    class VH(val b: ItemTabBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTabBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = tabs.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val tab = tabs[position]
        val host = UrlUtils.display(tab.url)
        holder.b.title.text = tab.title.ifBlank { host.ifBlank { "Tab mới" } }
        holder.b.host.text = host.ifBlank { "Tab trống" }
        holder.b.thumb.setImageBitmap(tab.thumb)
        holder.b.root.setBackgroundResource(
            if (isCurrent(tab)) R.drawable.bg_card_active else R.drawable.bg_card
        )
        holder.b.root.setOnClickListener { onSelect(tab) }
        holder.b.close.setOnClickListener { onClose(tab) }
    }
}
