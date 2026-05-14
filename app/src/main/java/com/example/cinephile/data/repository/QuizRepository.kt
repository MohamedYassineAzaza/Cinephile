package com.example.cinephile.data.repository

import com.example.cinephile.data.dao.QuizDao
import com.example.cinephile.data.model.Quiz
import kotlinx.coroutines.flow.Flow

class QuizRepository(private val quizDao: QuizDao) {

    fun getAll(): Flow<List<Quiz>> = quizDao.getAll()

    fun getByWatchlist(watchlistId: Int): Flow<List<Quiz>> = quizDao.getByWatchlist(watchlistId)

    suspend fun create(name: String, watchlistId: Int) {
        quizDao.insert(Quiz(name = name, watchlistId = watchlistId))
    }

    suspend fun delete(quiz: Quiz) {
        quizDao.delete(quiz)
    }
}
