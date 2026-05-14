package com.example.cinephile.data.repository

import com.example.cinephile.data.dao.WatchlistDao
import com.example.cinephile.data.model.Watchlist
import com.example.cinephile.data.model.WatchlistMovie
import kotlinx.coroutines.flow.Flow

class WatchlistRepository(private val watchlistDao: WatchlistDao) {

    fun getAll(): Flow<List<Watchlist>> = watchlistDao.getAll()

    fun getCurrent(): Flow<Watchlist?> = watchlistDao.getCurrent()

    fun getMoviesInWatchlist(watchlistId: Int) = watchlistDao.getMoviesInWatchlist(watchlistId)

    suspend fun create(name: String) {
        watchlistDao.insertWatchlist(Watchlist(name = name))
    }

    suspend fun initDefaultWatchlist() {
        val all = watchlistDao.getAllOnce()
        if (all.isEmpty()) {
            watchlistDao.insertWatchlist(Watchlist(name = "Watchlist 1", isCurrent = true))
        }
    }

    suspend fun rename(watchlist: Watchlist, newName: String) {
        watchlistDao.updateWatchlist(watchlist.copy(name = newName))
    }

    suspend fun delete(watchlist: Watchlist) {
        watchlistDao.deleteWatchlist(watchlist)
    }

    suspend fun setCurrent(watchlist: Watchlist) {
        watchlistDao.updateWatchlist(watchlist.copy(isCurrent = true))
    }

    suspend fun addMovie(watchlistId: Int, movieId: Int) {
        watchlistDao.addMovieToWatchlist(WatchlistMovie(watchlistId, movieId))
    }

    suspend fun removeMovie(watchlistId: Int, movieId: Int) {
        watchlistDao.removeMovieFromWatchlist(WatchlistMovie(watchlistId, movieId))
    }
}
