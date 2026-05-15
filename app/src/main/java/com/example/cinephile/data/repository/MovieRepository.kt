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

    /**
     * "Starter pack" pour la recommandation au premier lancement :
     * films acclamés par la critique (note élevée + nombre minimum de votes
     * pour éviter les films obscurs avec 1 vote à 10/10).
     */
    suspend fun discoverTopRated(): Result<List<Movie>> = runCatching {
        api.discoverMovies(
            sortBy = "vote_average.desc",
            voteCountGte = 2000
        ).results
    }
}
