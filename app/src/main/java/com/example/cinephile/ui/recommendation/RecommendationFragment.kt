package com.example.cinephile.ui.recommendation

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
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.cinephile.R
import com.example.cinephile.databinding.FragmentRecommendationBinding
import com.example.cinephile.ui.search.MovieGridAdapter
import kotlinx.coroutines.launch

class RecommendationFragment : Fragment() {

    private var _binding: FragmentRecommendationBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RecommendationViewModel by viewModels()
    private lateinit var adapter: MovieGridAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecommendationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
        viewModel.loadRecommendations()
    }

    private fun setupRecyclerView() {
        adapter = MovieGridAdapter(
            onMovieClick = { item ->
                val bundle = Bundle().apply { putInt("movieId", item.movie.id) }
                findNavController().navigate(R.id.detailsFragment, bundle)
            },
            onMovieLongClick = { item ->
                viewModel.addToCurrentWatchlist(item)
                true
            }
        )
        binding.recyclerRecommendations.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerRecommendations.adapter = adapter
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.recommendations.collect { movies ->
                        adapter.submitList(movies)
                        val hasResults = movies.isNotEmpty()
                        binding.recyclerRecommendations.visibility =
                            if (hasResults) View.VISIBLE else View.GONE
                        binding.textEmpty.visibility =
                            if (hasResults) View.GONE else View.VISIBLE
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
                launch {
                    viewModel.toast.collect { msg ->
                        msg?.let {
                            Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                            viewModel.clearToast()
                        }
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
