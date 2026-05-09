package com.example.cinephile.data.model

import androidx.room.Entity

@Entity(tableName = "watchlist_movies", primaryKeys = ["watchlistId", "movieId"])
data class WatchlistMovie(
    val watchlistId: Int,
    val movieId: Int
)
