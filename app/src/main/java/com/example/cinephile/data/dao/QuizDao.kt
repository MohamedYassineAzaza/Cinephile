package com.example.cinephile.data.dao

import androidx.room.*
import com.example.cinephile.data.model.Quiz
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quiz: Quiz)

    @Delete
    suspend fun delete(quiz: Quiz)

    @Query("SELECT * FROM quizzes")
    fun getAll(): Flow<List<Quiz>>

    @Query("SELECT * FROM quizzes WHERE watchlistId = :watchlistId")
    fun getByWatchlist(watchlistId: Int): Flow<List<Quiz>>
}
