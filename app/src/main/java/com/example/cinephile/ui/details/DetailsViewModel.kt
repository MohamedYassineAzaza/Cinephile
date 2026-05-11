package com.example.cinephile.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.model.Credits
import com.example.cinephile.data.model.MovieDetails
import com.example.cinephile.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailsViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _movieDetails = MutableStateFlow<MovieDetails?>(null)
    val movieDetails: StateFlow<MovieDetails?> = _movieDetails.asStateFlow()

    private val _credits = MutableStateFlow<Credits?>(null)
    val credits: StateFlow<Credits?> = _credits.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadMovie(movieId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            repository.getMovieDetails(movieId)
                .onSuccess { _movieDetails.value = it }
                .onFailure { _error.value = "Erreur : ${it.message}" }
            repository.getMovieCredits(movieId)
                .onSuccess { _credits.value = it }
            _isLoading.value = false
        }
    }
}
