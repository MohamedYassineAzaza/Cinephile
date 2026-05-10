package com.example.cinephile.data.model

import com.google.gson.annotations.SerializedName

data class Crew(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("job") val job: String,
    @SerializedName("profile_path") val profilePath: String?
)
