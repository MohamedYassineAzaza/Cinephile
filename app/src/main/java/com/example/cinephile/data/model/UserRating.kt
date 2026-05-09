package com.example.cinephile.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_ratings")
data class UserRating(
    @PrimaryKey val movieId: Int,
    val rating: Float,
    val isFavorite: Boolean = false
)
