package com.example.cinephile.ui.recommendation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.model.MovieUi
import com.example.cinephile.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Algorithme de recommandation **custom** (pas le système /recommendations/ de TMDb).
 *
 * Étape 1 — Récupération : appel à /discover/movie filtré par les genres favoris de
 *           l'utilisateur (issus de Room). Si aucune préférence connue, on récupère
 *           les films populaires globaux comme base de découverte.
 *
 * Étape 2 — Scoring pondéré pour chaque film :
 *
 *           score = voteAverage × 2.0
 *                 + (nbGenresCorrespondants × 1.5)
 *                 + bonus 1.0  si voteAverage ≥ 7.5
 *                 − malus 0.1  par année avant 2010 (préférence films récents)
 *
 * Étape 3 — Filtrage : on exclut les films déjà notés / déjà en watchlist pour
 *           ne pas les re-suggérer (TODO Room — branchement avec le binôme).
 *
 * Étape 4 — Tri descendant sur le score, on garde le top 20.
 */
class RecommendationViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _recommendations = MutableStateFlow<List<MovieUi>>(emptyList())
    val recommendations: StateFlow<List<MovieUi>> = _recommendations.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadRecommendations() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            // TODO: Room (binôme) — récupérer les vraies préférences utilisateur
            // val favoriteGenres = userPreferencesRepository.getFavoriteGenres()
            // val seenMovieIds = userRatingDao.getAllRatedIds() + watchlistDao.getAllMovieIds()
            val favoriteGenres: List<Int> = emptyList()
            val seenMovieIds: Set<Int> = emptySet()

            repository.discoverMovies(genreIds = favoriteGenres)
                .onSuccess { movies ->
                    val ranked = movies
                        .filter { it.id !in seenMovieIds }
                        .filter { it.voteAverage >= 6.0 }
                        .map { it to computeScore(it, favoriteGenres) }
                        .sortedByDescending { (_, score) -> score }
                        .take(20)
                        .map { (movie, _) -> MovieUi(movie, director = null) }
                    _recommendations.value = ranked
                }
                .onFailure { _error.value = "Erreur : ${it.message}" }

            _isLoading.value = false
        }
    }

    /** Score custom pondéré — voir doc en-tête de classe. */
    private fun computeScore(movie: Movie, favoriteGenres: List<Int>): Double {
        val baseScore = movie.voteAverage * 2.0
        val genreBonus = movie.genreIds.count { it in favoriteGenres } * 1.5
        val excellenceBonus = if (movie.voteAverage >= 7.5) 1.0 else 0.0
        val year = movie.releaseDate.take(4).toIntOrNull() ?: 2000
        val recencyMalus = if (year < 2010) (2010 - year) * 0.1 else 0.0
        return baseScore + genreBonus + excellenceBonus - recencyMalus
    }
}
