// ApiService.kt
package com.example.kitabanime.data.remote

import com.example.kitabanime.data.model.AnimeDetailResponse
import com.example.kitabanime.data.model.AnimeListResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    // Search anime
    @GET("anime")
    suspend fun searchAnime(
        @Query("q") query: String
    ): AnimeListResponse

    // Detail anime by ID
    @GET("anime/{id}")
    suspend fun getAnimeDetail(
        @Path("id") id: Int
    ): AnimeDetailResponse
}
