package com.example.cinephile.data.dao

import androidx.room.*
import com.example.cinephile.data.model.UserRating
import kotlinx.coroutines.flow.Flow

@Dao
interface UserRatingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rating: UserRating)

    @Query("SELECT * FROM user_ratings WHERE movieId = :movieId")
    fun getByMovie(movieId: Int): Flow<UserRating?>

    @Query("SELECT * FROM user_ratings WHERE isFavorite = 1")
    fun getFavorites(): Flow<List<UserRating>>
}
