package com.example.cinephile.ui.details

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.AppDatabase
import com.example.cinephile.data.model.Credits
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.model.MovieDetails
import com.example.cinephile.data.model.UserRating
import com.example.cinephile.data.repository.MovieRepository
import com.example.cinephile.data.repository.WatchlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DetailsViewModel(app: Application) : AndroidViewModel(app) {

    private val movieRepo = MovieRepository()
    private val db = AppDatabase.getInstance(app)
    private val userRatingDao = db.userRatingDao()
    private val watchlistDao = db.watchlistDao()
    private val movieDao = db.movieDao()
    private val watchlistRepo = WatchlistRepository(watchlistDao)

    private val _movieDetails = MutableStateFlow<MovieDetails?>(null)
    val movieDetails: StateFlow<MovieDetails?> = _movieDetails.asStateFlow()

    private val _credits = MutableStateFlow<Credits?>(null)
    val credits: StateFlow<Credits?> = _credits.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _userRating = MutableStateFlow<UserRating?>(null)
    val userRating: StateFlow<UserRating?> = _userRating.asStateFlow()

    private val _inCurrentWatchlist = MutableStateFlow(false)
    val inCurrentWatchlist: StateFlow<Boolean> = _inCurrentWatchlist.asStateFlow()

    private var currentMovieId: Int = 0
    private var directorName: String? = null

    fun loadMovie(movieId: Int) {
        currentMovieId = movieId

        // Charge détails + crédits TMDb
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            movieRepo.getMovieDetails(movieId)
                .onSuccess { _movieDetails.value = it }
                .onFailure { _error.value = "Erreur : ${it.message}" }
            movieRepo.getMovieCredits(movieId)
                .onSuccess { credits ->
                    _credits.value = credits
                    directorName = credits.crew.firstOrNull { it.job == "Director" }?.name
                }
            _isLoading.value = false
        }

        // Observe la note/favori depuis Room
        viewModelScope.launch {
            userRatingDao.getByMovie(movieId).collect { rating ->
                _userRating.value = rating
            }
        }

        // Observe si le film est dans la watchlist courante
        viewModelScope.launch {
            watchlistDao.getCurrent().collectLatest { current ->
                if (current == null) {
                    _inCurrentWatchlist.value = false
                } else {
                    watchlistDao.getMoviesInWatchlist(current.id).collect { movies ->
                        _inCurrentWatchlist.value = movies.any { it.id == movieId }
                    }
                }
            }
        }
    }

    /** Enregistre la note de l'utilisateur (préserve l'état favori existant). */
    fun saveRating(rating: Float) = viewModelScope.launch {
        ensureMovieSaved() ?: return@launch
        val existing = _userRating.value
        userRatingDao.insert(
            UserRating(
                movieId = currentMovieId,
                rating = rating,
                isFavorite = existing?.isFavorite ?: false
            )
        )
    }

    /** Bascule l'état favori (préserve la note existante). */
    fun toggleFavorite() = viewModelScope.launch {
        ensureMovieSaved() ?: return@launch
        val existing = _userRating.value
        userRatingDao.insert(
            UserRating(
                movieId = currentMovieId,
                rating = existing?.rating ?: 0f,
                isFavorite = !(existing?.isFavorite ?: false)
            )
        )
    }

    /** Ajoute/retire le film de la watchlist courante. */
    fun toggleWatchlist() = viewModelScope.launch {
        val current = watchlistDao.getCurrent().first() ?: return@launch
        ensureMovieSaved() ?: return@launch
        if (_inCurrentWatchlist.value) {
            watchlistRepo.removeMovie(current.id, currentMovieId)
        } else {
            watchlistRepo.addMovie(current.id, currentMovieId)
        }
    }

    /**
     * Insère le Movie dans la table Room "movies" — nécessaire pour la jointure
     * avec watchlist_movies (sinon le film n'apparaîtra pas dans la watchlist).
     * Renvoie Unit si OK, null si les détails ne sont pas encore chargés.
     */
    private suspend fun ensureMovieSaved(): Unit? {
        val details = _movieDetails.value ?: return null
        movieDao.insert(
            Movie(
                id = details.id,
                title = details.title,
                overview = details.overview,
                posterPath = details.posterPath,
                backdropPath = details.backdropPath,
                releaseDate = details.releaseDate,
                voteAverage = details.voteAverage,
                director = directorName
            )
        )
        return Unit
    }
}
