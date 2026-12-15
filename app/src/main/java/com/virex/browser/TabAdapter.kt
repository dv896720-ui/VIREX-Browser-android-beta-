package com.virex.browser

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.virex.browser.databinding.ItemTabBinding

class TabAdapter(
    private val tabs: List<BrowserTab>,
    private val isCurrent: (BrowserTab) -> Boolean,
    private val accent: () -> Int,
    private val onSelect: (BrowserTab) -> Unit,
    private val onClose: (BrowserTab) -> Unit
) : RecyclerView.Adapter<TabAdapter.VH>() {

    class VH(val b: ItemTabBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTabBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = tabs.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val tab = tabs[position]
        val ctx = holder.itemView.context
        val d = ctx.resources.displayMetrics.density
        val host = UrlUtils.display(tab.url)

        holder.b.title.text = if (tab.isStart) "VIREX" else tab.title.ifBlank { host.ifBlank { "Tab mới" } }
        holder.b.host.text = if (tab.isStart) "Trang bắt đầu" else host

        if (tab.isStart) {
            val p = (36 * d).toInt()
            holder.b.thumb.setPadding(p, p, p, p)
            holder.b.thumb.scaleType = ImageView.ScaleType.CENTER_INSIDE
            holder.b.thumb.setImageResource(R.drawable.ic_virex_logo)
        } else {
            holder.b.thumb.setPadding(0, 0, 0, 0)
            holder.b.thumb.scaleType = ImageView.ScaleType.CENTER_CROP
            holder.b.thumb.setImageBitmap(tab.thumb)
        }

        val current = isCurrent(tab)
        holder.b.root.background = GradientDrawable().apply {
            cornerRadius = 16 * d
            setColor(ctx.getColor(R.color.virex_card))
            setStroke(
                ((if (current) 2 else 1) * d).toInt(),
                if (current) accent() else ctx.getColor(R.color.virex_line)
            )
        }
        holder.b.root.setOnClickListener { onSelect(tab) }
        holder.b.close.setOnClickListener { onClose(tab) }
    }
}
