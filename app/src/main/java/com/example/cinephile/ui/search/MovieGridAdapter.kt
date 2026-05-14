package com.example.cinephile.ui.search

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cinephile.data.model.MovieUi
import com.example.cinephile.data.network.RetrofitClient
import com.example.cinephile.databinding.ItemMovieBinding

class MovieGridAdapter(
    private val onMovieClick: (MovieUi) -> Unit,
    private val onMovieLongClick: (MovieUi) -> Boolean
) : ListAdapter<MovieUi, MovieGridAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMovieBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemMovieBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MovieUi) {
            val movie = item.movie
            binding.textTitle.text = movie.title
            binding.textYear.text = movie.releaseDate.take(4).ifBlank { "—" }
            binding.textDirector.text = item.director?.let { "🎬 $it" } ?: ""
            binding.textRating.text = "★ ${"%.1f".format(movie.voteAverage)}"

            Glide.with(binding.imagePoster)
                .load(movie.posterPath?.let { RetrofitClient.IMAGE_BASE_URL + it })
                .placeholder(ColorDrawable(Color.parseColor("#2A2A2A")))
                .centerCrop()
                .into(binding.imagePoster)

            binding.root.setOnClickListener { onMovieClick(item) }
            binding.root.setOnLongClickListener { onMovieLongClick(item) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<MovieUi>() {
        override fun areItemsTheSame(oldItem: MovieUi, newItem: MovieUi) =
            oldItem.movie.id == newItem.movie.id
        override fun areContentsTheSame(oldItem: MovieUi, newItem: MovieUi) = oldItem == newItem
    }
}
