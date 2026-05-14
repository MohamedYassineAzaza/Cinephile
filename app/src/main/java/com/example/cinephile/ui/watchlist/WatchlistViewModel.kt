package com.example.cinephile.ui.watchlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.AppDatabase
import com.example.cinephile.data.model.Watchlist
import com.example.cinephile.data.repository.WatchlistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchlistViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = WatchlistRepository(
        AppDatabase.getInstance(app).watchlistDao()
    )

    val watchlists: StateFlow<List<Watchlist>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentWatchlist: StateFlow<Watchlist?> = repository.getCurrent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            repository.initDefaultWatchlist()
        }
    }

    fun create() = viewModelScope.launch {
        val count = watchlists.value.size + 1
        repository.create("Watchlist $count")
    }

    fun rename(watchlist: Watchlist, newName: String) = viewModelScope.launch {
        repository.rename(watchlist, newName)
    }

    fun delete(watchlist: Watchlist) = viewModelScope.launch {
        repository.delete(watchlist)
    }

    fun setCurrent(watchlist: Watchlist) = viewModelScope.launch {
        repository.setCurrent(watchlist)
    }
}
