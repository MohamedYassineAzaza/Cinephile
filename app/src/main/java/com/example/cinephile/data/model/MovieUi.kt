package com.example.cinephile.data.model

/**
 * Wrapper UI : Movie enrichi avec le directeur (non fourni par /search/movie).
 * Le directeur est récupéré via un appel /movie/{id}/credits séparé.
 */
data class MovieUi(
    val movie: Movie,
    val director: String? = null
)
