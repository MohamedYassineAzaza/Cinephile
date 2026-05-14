package com.example.cinephile.ui.watchlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.AppDatabase
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.repository.WatchlistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchlistDetailsViewModel(app: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(app) {

    private val watchlistId: Int = savedStateHandle["watchlistId"] ?: 0
    private val repository = WatchlistRepository(AppDatabase.getInstance(app).watchlistDao())

    val movies: StateFlow<List<Movie>> = repository.getMoviesInWatchlist(watchlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeMovie(movie: Movie) = viewModelScope.launch {
        repository.removeMovie(watchlistId, movie.id)
    }
}
