package com.example.cinephile.ui.details

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.cinephile.data.network.RetrofitClient
import com.example.cinephile.databinding.FragmentDetailsBinding
import kotlinx.coroutines.launch

class DetailsFragment : Fragment() {

    private var _binding: FragmentDetailsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DetailsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val movieId = arguments?.getInt("movieId") ?: return
        viewModel.loadMovie(movieId)
        observeViewModel()
        setupButtons()
    }

    private fun setupButtons() {
        binding.ratingBar.setOnRatingBarChangeListener { _, rating, fromUser ->
            if (fromUser) {
                viewModel.saveRating(rating)
                Toast.makeText(requireContext(), "Note enregistrée : $rating / 5", Toast.LENGTH_SHORT).show()
            }
        }
        binding.buttonFavorite.setOnClickListener {
            viewModel.toggleFavorite()
        }
        binding.buttonWatchlist.setOnClickListener {
            viewModel.toggleWatchlist()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.movieDetails.collect { details ->
                        details ?: return@collect
                        binding.textTitle.text = details.title
                        val year = details.releaseDate.take(4)
                        val runtime = details.runtime?.let { " · ${it}min" } ?: ""
                        binding.textMeta.text = "$year$runtime · ★ ${"%.1f".format(details.voteAverage)}"
                        binding.textGenres.text = details.genres.joinToString(" · ") { it.name }
                        binding.textOverview.text = details.overview

                        if (!details.tagline.isNullOrBlank()) {
                            binding.textTagline.text = "\"${details.tagline}\""
                            binding.textTagline.visibility = View.VISIBLE
                        }

                        Glide.with(this@DetailsFragment)
                            .load(details.posterPath?.let { RetrofitClient.IMAGE_BASE_URL + it })
                            .centerCrop()
                            .into(binding.imagePoster)

                        Glide.with(this@DetailsFragment)
                            .load(details.backdropPath?.let { RetrofitClient.BACKDROP_BASE_URL + it })
                            .centerCrop()
                            .into(binding.imageBackdrop)
                    }
                }
                launch {
                    viewModel.credits.collect { credits ->
                        credits ?: return@collect
                        binding.textDirector.text = credits.crew
                            .firstOrNull { it.job == "Director" }?.name ?: "Inconnu"
                        binding.textCast.text = credits.cast
                            .take(5).joinToString(", ") { it.name }
                            .ifBlank { "Non disponible" }
                    }
                }
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    viewModel.error.collect { error ->
                        error?.let {
                            Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                        }
                    }
                }
                // Met à jour la RatingBar et le bouton favori avec l'état Room
                launch {
                    viewModel.userRating.collect { rating ->
                        binding.ratingBar.rating = rating?.rating ?: 0f
                        binding.buttonFavorite.text =
                            if (rating?.isFavorite == true) "♥ Favori" else "♡ Favori"
                    }
                }
                // Met à jour le bouton watchlist
                launch {
                    viewModel.inCurrentWatchlist.collect { inList ->
                        binding.buttonWatchlist.text =
                            if (inList) "✓ Watchlist" else "+ Watchlist"
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
