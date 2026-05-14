package com.example.cinephile.ui.watchlist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cinephile.R
import com.example.cinephile.data.model.Watchlist
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import androidx.core.os.bundleOf

class WatchlistFragment : Fragment() {

    private val viewModel: WatchlistViewModel by viewModels()
    private lateinit var adapter: WatchlistAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_watchlist, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = WatchlistAdapter(
            onClick = { watchlist ->
                viewModel.setCurrent(watchlist)
                val bundle = bundleOf("watchlistId" to watchlist.id)
                findNavController().navigate(R.id.watchlistDetailsFragment, bundle)
            },
            onLongClick = { watchlist ->
                showContextMenu(watchlist)
            }
        )

        view.findViewById<RecyclerView>(R.id.recyclerViewWatchlists).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@WatchlistFragment.adapter
        }

        view.findViewById<FloatingActionButton>(R.id.fabAddWatchlist).setOnClickListener {
            viewModel.create()
        }

        lifecycleScope.launch {
            viewModel.watchlists.collect { list ->
                adapter.submitList(list)
                view.findViewById<TextView>(R.id.textEmpty).visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showContextMenu(watchlist: Watchlist) {
        val options = arrayOf("Renommer", "Supprimer")
        AlertDialog.Builder(requireContext())
            .setTitle(watchlist.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showRenameDialog(watchlist)
                    1 -> viewModel.delete(watchlist)
                }
            }
            .show()
    }

    private fun showRenameDialog(watchlist: Watchlist) {
        val input = EditText(requireContext()).apply { setText(watchlist.name) }
        AlertDialog.Builder(requireContext())
            .setTitle("Renommer")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) viewModel.rename(watchlist, newName)
            }
            .setNegativeButton("Annuler", null)
            .show()
    }
}

