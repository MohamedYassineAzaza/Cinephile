package com.example.cinephile.ui.watchlist

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.network.RetrofitClient
import com.example.cinephile.databinding.ItemWatchlistMovieBinding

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
        val binding = ItemWatchlistMovieBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(movies[position])
    }

    override fun getItemCount() = movies.size

    inner class ViewHolder(private val binding: ItemWatchlistMovieBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(movie: Movie) {
            binding.textTitle.text = movie.title
            binding.textYear.text = movie.releaseDate.take(4).ifBlank { "—" }
            binding.textDirector.text = movie.director?.let { "🎬 $it" } ?: ""

            Glide.with(binding.imagePoster)
                .load(movie.posterPath?.let { RetrofitClient.IMAGE_BASE_URL + it })
                .placeholder(ColorDrawable(Color.parseColor("#2A2A2A")))
                .centerCrop()
                .into(binding.imagePoster)

            binding.root.setOnClickListener { onClick(movie) }
            binding.buttonDelete.setOnClickListener { onDelete(movie) }
        }
    }
}
