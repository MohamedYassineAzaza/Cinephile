package com.example.cinephile.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.cinephile.R
import com.example.cinephile.databinding.FragmentSearchBinding
import kotlinx.coroutines.launch

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SearchViewModel by viewModels()
    private lateinit var adapter: MovieGridAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupSearchBar()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = MovieGridAdapter(
            onMovieClick = { movie ->
                val bundle = Bundle().apply { putInt("movieId", movie.id) }
                findNavController().navigate(R.id.detailsFragment, bundle)
            },
            onMovieLongClick = { movie ->
                // TODO: Room (binôme) — ajouter à la watchlist courante
                Toast.makeText(
                    requireContext(),
                    "${movie.title} ajouté à la watchlist",
                    Toast.LENGTH_SHORT
                ).show()
                true
            }
        )
        binding.recyclerMovies.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerMovies.adapter = adapter
    }

    private fun setupSearchBar() {
        // Bouton "Rechercher" — déclenche la recherche
        binding.buttonSearch.setOnClickListener {
            performSearch()
        }
        // Touche "Rechercher" du clavier (loupe) — déclenche aussi la recherche
        binding.searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }
    }

    private fun performSearch() {
        val query = binding.searchEditText.text?.toString().orEmpty().trim()
        if (query.isBlank()) {
            Toast.makeText(requireContext(), "Entrez un titre à rechercher", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.search(query)
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.searchResults.collect { movies ->
                        adapter.submitList(movies)
                        val hasResults = movies.isNotEmpty()
                        binding.recyclerMovies.visibility = if (hasResults) View.VISIBLE else View.GONE
                        binding.textEmpty.visibility = if (hasResults) View.GONE else View.VISIBLE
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
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
