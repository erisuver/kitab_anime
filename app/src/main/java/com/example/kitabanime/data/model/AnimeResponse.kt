package com.example.kitabanime.data.model

data class AnimeListResponse(
    val data: List<AnimeDto>
)

data class AnimeDto(
    val mal_id: Int,
    val title: String,
    val synopsis: String?,
    val images: AnimeImages
)

data class AnimeImages(
    val jpg: AnimeImage
)

data class AnimeImage(
    val image_url: String
)

data class AnimeDetailResponse(
    val data: AnimeDto
)
