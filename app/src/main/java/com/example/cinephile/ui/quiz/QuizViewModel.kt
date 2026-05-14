package com.example.cinephile.ui.quiz

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinephile.data.AppDatabase
import com.example.cinephile.data.model.Movie
import com.example.cinephile.data.model.Quiz
import com.example.cinephile.data.repository.QuizRepository
import com.example.cinephile.data.repository.WatchlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

sealed class QuizState {
    object Idle : QuizState()
    data class Playing(
        val question: QuizQuestion,
        val index: Int,
        val total: Int
    ) : QuizState()
    data class Finished(val score: Int, val total: Int) : QuizState()
    object NotEnoughMovies : QuizState()
}

class QuizViewModel(app: Application) : AndroidViewModel(app) {

    private val quizRepo = QuizRepository(AppDatabase.getInstance(app).quizDao())
    private val watchlistRepo = WatchlistRepository(AppDatabase.getInstance(app).watchlistDao())

    val quizzes: StateFlow<List<Quiz>> = quizRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _state = MutableStateFlow<QuizState>(QuizState.Idle)
    val state: StateFlow<QuizState> = _state

    private var questions = listOf<QuizQuestion>()
    private var currentIndex = 0
    private var score = 0

    fun createQuiz() = viewModelScope.launch {
        val watchlist = watchlistRepo.getCurrent().first() ?: return@launch
        val count = quizzes.value.size + 1
        quizRepo.create("Quiz $count", watchlist.id)
    }

    fun delete(quiz: Quiz) = viewModelScope.launch {
        quizRepo.delete(quiz)
    }

    fun startQuiz(quiz: Quiz) = viewModelScope.launch {
        val movies = watchlistRepo.getMoviesInWatchlist(quiz.watchlistId).first()
        if (movies.size < 2) {
            _state.value = QuizState.NotEnoughMovies
            return@launch
        }
        questions = generateQuestions(movies)
        if (questions.isEmpty()) {
            _state.value = QuizState.NotEnoughMovies
            return@launch
        }
        currentIndex = 0
        score = 0
        showCurrentQuestion()
    }

    fun answer(selectedIndex: Int) {
        val current = _state.value as? QuizState.Playing ?: return
        if (selectedIndex == current.question.correctIndex) score++
        currentIndex++
        if (currentIndex < questions.size) {
            showCurrentQuestion()
        } else {
            _state.value = QuizState.Finished(score, questions.size)
        }
    }

    fun exitQuiz() {
        _state.value = QuizState.Idle
    }

    private fun showCurrentQuestion() {
        _state.value = QuizState.Playing(questions[currentIndex], currentIndex, questions.size)
    }

    // Génère des questions depuis la liste de films
    // Deux types : année de sortie et réalisateur
    private fun generateQuestions(movies: List<Movie>): List<QuizQuestion> {
        val result = mutableListOf<QuizQuestion>()
        val shuffled = movies.shuffled()

        for (movie in shuffled.take(5)) {
            // Question sur l'année de sortie
            val correctYear = movie.releaseDate.take(4)
            if (correctYear.length == 4) {
                val wrongYears = buildWrongYears(correctYear, movies.filter { it.id != movie.id })
                val options = (wrongYears + correctYear).shuffled()
                result.add(QuizQuestion(
                    question = "En quelle année est sorti \"${movie.title}\" ?",
                    options = options,
                    correctIndex = options.indexOf(correctYear)
                ))
            }

            // Question sur le réalisateur si le champ est rempli
            val correctDirector = movie.director
            if (!correctDirector.isNullOrBlank()) {
                val wrongDirectors = movies
                    .filter { it.id != movie.id && !it.director.isNullOrBlank() && it.director != correctDirector }
                    .mapNotNull { it.director }
                    .distinct()
                    .shuffled()
                    .take(3)
                if (wrongDirectors.size >= 1) {
                    val options = (wrongDirectors + correctDirector).shuffled()
                    result.add(QuizQuestion(
                        question = "Qui a réalisé \"${movie.title}\" ?",
                        options = options,
                        correctIndex = options.indexOf(correctDirector)
                    ))
                }
            }
        }

        return result.shuffled().take(10)
    }

    private fun buildWrongYears(correctYear: String, others: List<Movie>): List<String> {
        val yearInt = correctYear.toIntOrNull() ?: return listOf("2000", "2005", "2010")
        val fromMovies = others.map { it.releaseDate.take(4) }
            .filter { it.length == 4 && it != correctYear }
            .distinct()
            .shuffled()

        val result = mutableListOf<String>()
        result.addAll(fromMovies.take(3))

        // Complète avec des années proches si pas assez de films
        val offsets = listOf(-2, -1, 1, 2, -3, 3)
        for (off in offsets) {
            if (result.size >= 3) break
            val candidate = (yearInt + off).toString()
            if (candidate != correctYear && !result.contains(candidate)) {
                result.add(candidate)
            }
        }

        return result.take(3)
    }
}
