package com.example.cinephile.ui.quiz

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.cinephile.data.model.Quiz

class QuizAdapter(
    private val onClick: (Quiz) -> Unit,
    private val onDelete: (Quiz) -> Unit
) : RecyclerView.Adapter<QuizAdapter.ViewHolder>() {

    private var quizzes = listOf<Quiz>()

    fun submitList(list: List<Quiz>) {
        quizzes = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val quiz = quizzes[position]
        holder.bind(quiz)
        holder.itemView.setOnClickListener { onClick(quiz) }
        holder.itemView.setOnLongClickListener {
            onDelete(quiz)
            true
        }
    }

    override fun getItemCount() = quizzes.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val text = view.findViewById<TextView>(android.R.id.text1)
        fun bind(quiz: Quiz) {
            text.text = quiz.name
        }
    }
}
