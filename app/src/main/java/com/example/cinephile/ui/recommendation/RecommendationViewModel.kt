package com.example.cinephile.ui.recommendation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.AppDatabase
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.model.MovieUi
import com.example.cinephile.data.repository.MovieRepository
import com.example.cinephile.data.repository.WatchlistRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Algorithme de recommandation **custom** (pas le système /recommendations/ de TMDb).
 *
 * Stratégie de récupération :
 *   - Si l'utilisateur a des **favoris** : on déduit ses genres préférés depuis les
 *     détails TMDb de ses favoris (max 3) et on appelle /discover/movie filtré.
 *   - Sinon (premier lancement) : on récupère un *starter pack* de films acclamés
 *     par la critique (note ≥ moyenne, vote_count ≥ 2000) via /discover sortBy=vote_average.desc.
 *
 * Scoring pondéré pour chaque film :
 *
 *   score = voteAverage × 2.0
 *         + (nbGenresCorrespondants × 1.5)
 *         + bonus 1.0  si voteAverage ≥ 7.5
 *         − malus 0.1  par année avant 2010 (préférence films récents)
 *
 * Filtrage : on exclut les films déjà notés/favoris/en watchlist.
 * Tri : descendant sur le score, on garde le top 20.
 */
class RecommendationViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MovieRepository()
    private val db = AppDatabase.getInstance(app)
    private val userRatingDao = db.userRatingDao()
    private val watchlistDao = db.watchlistDao()
    private val movieDao = db.movieDao()
    private val watchlistRepo = WatchlistRepository(watchlistDao)

    private val _recommendations = MutableStateFlow<List<MovieUi>>(emptyList())
    val recommendations: StateFlow<List<MovieUi>> = _recommendations.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _hasFavorites = MutableStateFlow(false)
    val hasFavorites: StateFlow<Boolean> = _hasFavorites.asStateFlow()

    fun loadRecommendations() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            // 1) Récupération des favoris
            val favorites = userRatingDao.getFavorites().first()
            val favoriteIds = favorites.map { it.movieId }
            _hasFavorites.value = favoriteIds.isNotEmpty()

            // 2) Déduction des genres préférés via TMDb (max 3 favoris)
            val favoriteGenres = mutableSetOf<Int>()
            favoriteIds.take(3).forEach { id ->
                repository.getMovieDetails(id).getOrNull()?.genres?.forEach {
                    favoriteGenres.add(it.id)
                }
            }

            // 3) Films "déjà vus" (exclusions)
            val seenIds = mutableSetOf<Int>().apply {
                addAll(favoriteIds)
                watchlistDao.getAll().first().forEach { wl ->
                    addAll(watchlistDao.getMoviesInWatchlist(wl.id).first().map { it.id })
                }
            }

            // 4) Stratégie de fetch
            val result = if (favoriteGenres.isNotEmpty()) {
                repository.discoverMovies(genreIds = favoriteGenres.toList())
            } else {
                // Premier lancement : starter pack acclamé par la critique
                repository.discoverTopRated()
            }

            result
                .onSuccess { movies ->
                    val ranked = movies
                        .filter { it.id !in seenIds }
                        .filter { it.voteAverage >= 6.0 }
                        .map { it to computeScore(it, favoriteGenres.toList()) }
                        .sortedByDescending { (_, score) -> score }
                        .take(20)
                        .map { (movie, _) -> movie }

                    // Affichage rapide sans réalisateur, puis enrichissement parallèle
                    _recommendations.value = ranked.map { MovieUi(it, director = null) }

                    val enriched = coroutineScope {
                        ranked.map { movie ->
                            async {
                                val director = repository.getMovieCredits(movie.id)
                                    .getOrNull()
                                    ?.crew
                                    ?.firstOrNull { it.job == "Director" }
                                    ?.name
                                MovieUi(movie, director)
                            }
                        }.awaitAll()
                    }
                    _recommendations.value = enriched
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

    /** Ajoute le film à la watchlist courante (long click). */
    fun addToCurrentWatchlist(item: MovieUi) = viewModelScope.launch {
        val current = watchlistDao.getCurrent().first()
        if (current == null) {
            _toast.value = "Aucune watchlist courante"
            return@launch
        }
        movieDao.insert(
            Movie(
                id = item.movie.id,
                title = item.movie.title,
                overview = item.movie.overview,
                posterPath = item.movie.posterPath,
                backdropPath = item.movie.backdropPath,
                releaseDate = item.movie.releaseDate,
                voteAverage = item.movie.voteAverage,
                director = item.director
            )
        )
        watchlistRepo.addMovie(current.id, item.movie.id)
        _toast.value = "\"${item.movie.title}\" ajouté à ${current.name}"
    }

    fun clearToast() { _toast.value = null }
}
