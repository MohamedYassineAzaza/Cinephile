package com.example.cinephile.data.repository

import com.example.cinephile.data.dao.UserRatingDao
import com.example.cinephile.data.model.UserRating
import kotlinx.coroutines.flow.Flow

class UserPreferencesRepository(private val userRatingDao: UserRatingDao) {

    fun getRating(movieId: Int): Flow<UserRating?> = userRatingDao.getByMovie(movieId)

    fun getFavorites(): Flow<List<UserRating>> = userRatingDao.getFavorites()

    suspend fun saveRating(movieId: Int, rating: Float) {
        userRatingDao.insert(UserRating(movieId = movieId, rating = rating))
    }

    suspend fun toggleFavorite(movieId: Int, isFavorite: Boolean) {
        userRatingDao.insert(UserRating(movieId = movieId, rating = 0f, isFavorite = isFavorite))
    }
}
