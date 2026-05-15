package com.example.cinephile.ui.watchlist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cinephile.R
import kotlinx.coroutines.launch

class WatchlistDetailsFragment : Fragment() {

    private val viewModel: WatchlistDetailsViewModel by viewModels()
    private lateinit var adapter: WatchlistDetailsAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_watchlist_details, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = WatchlistDetailsAdapter(
            onClick = { movie ->
                val bundle = bundleOf("movieId" to movie.id)
                findNavController().navigate(R.id.detailsFragment, bundle)
            },
            onDelete = { movie ->
                viewModel.removeMovie(movie)
            }
        )

        view.findViewById<RecyclerView>(R.id.recyclerViewMovies).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@WatchlistDetailsFragment.adapter
        }

        val nameView = view.findViewById<TextView>(R.id.textWatchlistName)
        val emptyView = view.findViewById<TextView>(R.id.textEmpty)

        lifecycleScope.launch {
            viewModel.watchlist.collect { wl ->
                nameView.text = wl?.name ?: ""
            }
        }

        lifecycleScope.launch {
            viewModel.movies.collect { list ->
                adapter.submitList(list)
                emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }
}
