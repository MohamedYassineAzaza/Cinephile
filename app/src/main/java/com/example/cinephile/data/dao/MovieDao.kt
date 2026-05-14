package com.example.cinephile.data.dao

import androidx.room.*
import com.example.cinephile.data.model.Movie
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movie: Movie)

    @Delete
    suspend fun delete(movie: Movie)

    @Query("SELECT * FROM movies WHERE id = :movieId")
    fun getById(movieId: Int): Flow<Movie?>

    @Query("SELECT * FROM movies")
    fun getAll(): Flow<List<Movie>>
}
