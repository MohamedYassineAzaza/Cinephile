package com.example.cinephile.ui.quiz

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cinephile.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class QuizFragment : Fragment() {

    private val viewModel: QuizViewModel by viewModels()
    private lateinit var adapter: QuizAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_quiz, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = QuizAdapter(
            onClick = { quiz -> viewModel.startQuiz(quiz) },
            onDelete = { quiz ->
                AlertDialog.Builder(requireContext())
                    .setTitle("Supprimer")
                    .setMessage("Supprimer \"${quiz.name}\" ?")
                    .setPositiveButton("Oui") { _, _ -> viewModel.delete(quiz) }
                    .setNegativeButton("Non", null)
                    .show()
            }
        )

        view.findViewById<RecyclerView>(R.id.recyclerViewQuizzes).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@QuizFragment.adapter
        }

        view.findViewById<FloatingActionButton>(R.id.fabAddQuiz).setOnClickListener {
            viewModel.createQuiz()
        }

        view.findViewById<Button>(R.id.btnQuitQuiz).setOnClickListener {
            viewModel.exitQuiz()
        }

        view.findViewById<Button>(R.id.btnBackToList).setOnClickListener {
            viewModel.exitQuiz()
        }

        val optionButtons = listOf(
            view.findViewById<Button>(R.id.btnOption0),
            view.findViewById<Button>(R.id.btnOption1),
            view.findViewById<Button>(R.id.btnOption2),
            view.findViewById<Button>(R.id.btnOption3)
        )

        optionButtons.forEachIndexed { index, button ->
            button.setOnClickListener { viewModel.answer(index) }
        }

        lifecycleScope.launch {
            viewModel.quizzes.collect { list ->
                adapter.submitList(list)
                view.findViewById<TextView>(R.id.textEmptyQuiz).visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                updateUI(view, state, optionButtons)
            }
        }
    }

    private fun updateUI(view: View, state: QuizState, optionButtons: List<Button>) {
        val layoutList = view.findViewById<View>(R.id.layoutQuizList)
        val fab = view.findViewById<View>(R.id.fabAddQuiz)
        val layoutPlay = view.findViewById<View>(R.id.layoutQuizPlay)
        val layoutFinished = view.findViewById<View>(R.id.layoutQuizFinished)

        when (state) {
            is QuizState.Idle -> {
                layoutList.visibility = View.VISIBLE
                fab.visibility = View.VISIBLE
                layoutPlay.visibility = View.GONE
                layoutFinished.visibility = View.GONE
            }
            is QuizState.Playing -> {
                layoutList.visibility = View.GONE
                fab.visibility = View.GONE
                layoutPlay.visibility = View.VISIBLE
                layoutFinished.visibility = View.GONE

                view.findViewById<TextView>(R.id.textProgress).text =
                    "Question ${state.index + 1} / ${state.total}"
                view.findViewById<TextView>(R.id.textQuestion).text = state.question.question

                val options = state.question.options
                optionButtons.forEachIndexed { i, btn ->
                    btn.text = if (i < options.size) options[i] else ""
                    btn.visibility = if (i < options.size) View.VISIBLE else View.GONE
                }
            }
            is QuizState.Finished -> {
                layoutList.visibility = View.GONE
                fab.visibility = View.GONE
                layoutPlay.visibility = View.GONE
                layoutFinished.visibility = View.VISIBLE

                view.findViewById<TextView>(R.id.textScore).text =
                    "Score : ${state.score} / ${state.total}"
            }
            is QuizState.NotEnoughMovies -> {
                Toast.makeText(
                    requireContext(),
                    "Pas assez de films dans la watchlist (minimum 2).",
                    Toast.LENGTH_SHORT
                ).show()
                viewModel.exitQuiz()
            }
        }
    }
}
