package com.example.kitabanime.data.repository

import com.example.kitabanime.data.local.AnimeDao
import com.example.kitabanime.data.local.AnimeEntity
import com.example.kitabanime.data.remote.ApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import android.util.Log
import java.io.IOException

class AnimeRepository(
    private val api: ApiService,
    private val dao: AnimeDao
) {
    companion object {
        private const val PAGE_SIZE = 20
    }

    fun getAnimeWithPagination(limit: Int = PAGE_SIZE, offset: Int = 0): Flow<List<AnimeEntity>> {
        return dao.getAnimeWithPagination(limit, offset)
    }

    fun searchAnimeFromDb(query: String, limit: Int = PAGE_SIZE, offset: Int = 0): Flow<List<AnimeEntity>> {
        return dao.searchAnime(query, limit, offset)
    }

    suspend fun getTotalCount(): Int = dao.getTotalCount()
    suspend fun getSearchCount(query: String): Int = dao.getSearchCount(query)

    suspend fun searchAnimeFromApi(query: String, page: Int = 1): Boolean {
        return try {
            val response = api.searchAnime(query)
            Log.d("AnimeRepository", "API response for query: $query, page: $page")

            val animeList = response.data.map { dto ->
                AnimeEntity(
                    id = dto.mal_id,
                    title = dto.title,
                    imageUrl = dto.images.jpg.image_url,
                    description = dto.synopsis ?: "No description available"
                )
            }

            // Simpan ke database
            dao.insertAll(animeList)
            Log.d("AnimeRepository", "Saved ${animeList.size} items to database")
            true
        } catch (e: IOException) {
            Log.e("AnimeRepository", "Network error, using local data", e)
            false
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching anime", e)
            false
        }
    }

    suspend fun getAnimeDetail(id: Int): AnimeEntity? {
        // Cek database lokal dulu
        val allAnime = dao.getAnimeWithPagination(100, 0).first()
        val localAnime = allAnime.firstOrNull { it.id == id }

        if (localAnime != null) {
            return localAnime
        }

        // Jika tidak ada di lokal, coba ambil dari API
        return try {
            val dto = api.getAnimeDetail(id).data
            val animeEntity = AnimeEntity(
                id = dto.mal_id,
                title = dto.title,
                imageUrl = dto.images.jpg.image_url,
                description = dto.synopsis ?: "No description available"
            )

            dao.insertAll(listOf(animeEntity))
            animeEntity
        } catch (e: IOException) {
            Log.e("AnimeRepository", "Network error, cannot fetch detail", e)
            null
        } catch (e: Exception) {
            Log.e("AnimeRepository", "Error fetching anime detail", e)
            null
        }
    }
}