package com.example.kitabanime.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimeDao {
    @Query("SELECT * FROM anime LIMIT :limit OFFSET :offset")
    fun getAnimeWithPagination(limit: Int, offset: Int): Flow<List<AnimeEntity>>

    @Query("SELECT * FROM anime WHERE title LIKE '%' || :query || '%' LIMIT :limit OFFSET :offset")
    fun searchAnime(query: String, limit: Int, offset: Int): Flow<List<AnimeEntity>>

    @Query("SELECT COUNT(*) FROM anime")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM anime WHERE title LIKE '%' || :query || '%'")
    suspend fun getSearchCount(query: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AnimeEntity>)

    @Query("DELETE FROM anime")
    suspend fun clearAll()
}