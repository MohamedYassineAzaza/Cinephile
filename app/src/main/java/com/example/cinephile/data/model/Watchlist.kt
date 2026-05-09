package com.example.cinephile.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watchlists")
data class Watchlist(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val isCurrent: Boolean = false
)
