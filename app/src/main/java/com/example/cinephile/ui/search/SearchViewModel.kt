package com.example.cinephile.ui.search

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

class SearchViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MovieRepository()
    private val db = AppDatabase.getInstance(app)
    private val movieDao = db.movieDao()
    private val watchlistDao = db.watchlistDao()
    private val watchlistRepo = WatchlistRepository(watchlistDao)

    private val _searchResults = MutableStateFlow<List<MovieUi>>(emptyList())
    val searchResults: StateFlow<List<MovieUi>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    /**
     * Recherche un film avec filtres optionnels.
     * - Si `query` est renseigné : on utilise /search/movie (recherche par titre),
     *   puis on filtre côté client par genre.
     * - Si `query` est vide : on utilise /discover/movie (filtres serveur uniquement).
     */
    fun search(query: String, year: Int? = null, genreId: Int? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val result: Result<List<Movie>> = if (query.isNotBlank()) {
                repository.searchMovies(query, year).map { movies ->
                    if (genreId != null) movies.filter { genreId in it.genreIds } else movies
                }
            } else {
                repository.discoverMovies(
                    genreIds = listOfNotNull(genreId),
                    year = year
                )
            }

            result
                .onSuccess { movies ->
                    _searchResults.value = movies.map { MovieUi(it, director = null) }

                    val enriched = coroutineScope {
                        movies.map { movie ->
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
                    _searchResults.value = enriched
                }
                .onFailure { _error.value = "Erreur : ${it.message}" }

            _isLoading.value = false
        }
    }

    /** Ajoute le film à la watchlist courante (long click). */
    fun addToCurrentWatchlist(item: MovieUi) = viewModelScope.launch {
        val current = watchlistDao.getCurrent().first()
        if (current == null) {
            _toast.value = "Aucune watchlist courante"
            return@launch
        }
        // Insère le film dans la table movies (nécessaire pour la jointure)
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
