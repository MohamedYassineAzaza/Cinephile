package com.example.cinephile.data.model

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

/**
 * Modèle Movie utilisé à la fois :
 *  - côté Room (table "movies") pour la persistance locale (watchlist, etc.)
 *  - côté API TMDb pour la désérialisation Gson (@SerializedName).
 *
 * Les champs non persistés en DB (`genreIds`) sont annotés @Ignore.
 * Les champs nullables correspondent aux données potentiellement absentes côté API.
 */
@Entity(tableName = "movies")
data class Movie(
    @PrimaryKey
    @SerializedName("id")
    val id: Int,

    @SerializedName("title")
    val title: String,

    @SerializedName("overview")
    val overview: String = "",

    @SerializedName("poster_path")
    val posterPath: String? = null,

    @SerializedName("backdrop_path")
    val backdropPath: String? = null,

    @SerializedName("release_date")
    val releaseDate: String = "",

    @SerializedName("vote_average")
    val voteAverage: Double = 0.0,

    val director: String? = null
) {
    /** Identifiants TMDb des genres (non persisté en Room, juste pour filtrage runtime). */
    @Ignore
    @SerializedName("genre_ids")
    var genreIds: List<Int> = emptyList()
}
