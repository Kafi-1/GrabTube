package com.grabtube.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.grabtube.app.core.MediaFormat
import com.grabtube.app.databinding.ItemFormatBinding
import java.util.Locale

class FormatAdapter(
    private val onPlay: (MediaFormat) -> Unit,
    private val onDownload: (MediaFormat) -> Unit
) : RecyclerView.Adapter<FormatAdapter.VH>() {

    private val items = ArrayList<MediaFormat>()

    fun submit(list: List<MediaFormat>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class VH(val b: ItemFormatBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemFormatBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val f = items[position]
        with(holder.b) {
            tvLabel.text = f.label
            val meta = ArrayList<String>()
            if (f.filesize > 0) meta.add(humanSize(f.filesize))
            if (f.height == 0) meta.add("audio only")
            else if (f.progressive) meta.add("fast • no merge")
            else if (f.hasVideo && !f.hasAudio) meta.add("video only")
            else meta.add("needs merge")
            tvMeta.text = meta.joinToString("  •  ")
            btnPlay.setOnClickListener { onPlay(f) }
            btnDownload.setOnClickListener { onDownload(f) }
        }
    }

    private fun humanSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
}
