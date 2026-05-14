package com.example.cinephile.data.dao

import androidx.room.*
import com.example.cinephile.data.model.Watchlist
import com.example.cinephile.data.model.WatchlistMovie
import com.example.cinephile.data.model.Movie
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchlist(watchlist: Watchlist)

    @Delete
    suspend fun deleteWatchlist(watchlist: Watchlist)

    @Update
    suspend fun updateWatchlist(watchlist: Watchlist)

    @Query("SELECT * FROM watchlists")
    fun getAll(): Flow<List<Watchlist>>

    @Query("SELECT * FROM watchlists")
    suspend fun getAllOnce(): List<Watchlist>

    @Query("SELECT * FROM watchlists WHERE isCurrent = 1 LIMIT 1")
    fun getCurrent(): Flow<Watchlist?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMovieToWatchlist(watchlistMovie: WatchlistMovie)

    @Delete
    suspend fun removeMovieFromWatchlist(watchlistMovie: WatchlistMovie)

    @Query("SELECT * FROM movies INNER JOIN watchlist_movies ON movies.id = watchlist_movies.movieId WHERE watchlist_movies.watchlistId = :watchlistId")
    fun getMoviesInWatchlist(watchlistId: Int): Flow<List<Movie>>
}
