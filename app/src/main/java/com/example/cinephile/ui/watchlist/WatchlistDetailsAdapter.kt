package com.example.cinephile.ui.watchlist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.cinephile.data.model.Movie

class WatchlistDetailsAdapter(
    private val onClick: (Movie) -> Unit,
    private val onDelete: (Movie) -> Unit
) : RecyclerView.Adapter<WatchlistDetailsAdapter.ViewHolder>() {

    private var movies = listOf<Movie>()

    fun submitList(list: List<Movie>) {
        movies = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val movie = movies[position]
        holder.bind(movie)
        holder.itemView.setOnClickListener { onClick(movie) }
        holder.itemView.setOnLongClickListener {
            onDelete(movie)
            true
        }
    }

    override fun getItemCount() = movies.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val title = view.findViewById<TextView>(android.R.id.text1)
        private val date = view.findViewById<TextView>(android.R.id.text2)

        fun bind(movie: Movie) {
            title.text = movie.title
            date.text = movie.releaseDate
        }
    }
}
