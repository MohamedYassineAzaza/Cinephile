package com.example.cinephile.data.repository

import com.example.cinephile.data.model.Credits
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.model.MovieDetails
import com.example.cinephile.data.network.RetrofitClient

class MovieRepository {

    private val api = RetrofitClient.tmdbApi

    suspend fun searchMovies(query: String, year: Int? = null): Result<List<Movie>> = runCatching {
        api.searchMovies(query, year).results
    }

    suspend fun getMovieDetails(id: Int): Result<MovieDetails> = runCatching {
        api.getMovieDetails(id)
    }

    suspend fun getMovieCredits(id: Int): Result<Credits> = runCatching {
        api.getMovieCredits(id)
    }

    suspend fun discoverMovies(
        genreIds: List<Int> = emptyList(),
        year: Int? = null
    ): Result<List<Movie>> = runCatching {
        val genres = genreIds.takeIf { it.isNotEmpty() }?.joinToString(",")
        api.discoverMovies(withGenres = genres, year = year).results
    }
}
