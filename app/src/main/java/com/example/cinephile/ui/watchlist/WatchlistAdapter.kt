package com.example.cinephile.ui.watchlist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.cinephile.data.model.Watchlist

class WatchlistAdapter(
    private val onClick: (Watchlist) -> Unit,
    private val onLongClick: (Watchlist) -> Unit
) : RecyclerView.Adapter<WatchlistAdapter.ViewHolder>() {

    private var watchlists = listOf<Watchlist>()

    fun submitList(list: List<Watchlist>) {
        watchlists = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val watchlist = watchlists[position]
        holder.bind(watchlist)
        holder.itemView.setOnClickListener { onClick(watchlist) }
        holder.itemView.setOnLongClickListener { onLongClick(watchlist); true }
    }

    override fun getItemCount() = watchlists.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val textView = view.findViewById<TextView>(android.R.id.text1)
        fun bind(watchlist: Watchlist) {
            textView.text = if (watchlist.isCurrent) "★ ${watchlist.name}" else watchlist.name
        }
    }
}
