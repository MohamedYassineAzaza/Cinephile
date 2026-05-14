package com.example.cinephile.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.model.MovieUi
import com.example.cinephile.data.repository.MovieRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _searchResults = MutableStateFlow<List<MovieUi>>(emptyList())
    val searchResults: StateFlow<List<MovieUi>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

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
                    // Affichage immédiat sans directeur (UX rapide)
                    _searchResults.value = movies.map { MovieUi(it, director = null) }

                    // Récupération des directeurs en parallèle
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
}
