package com.fodmapbulk.app.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OFPFoodItemDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "brand") val brand: String? = null,
    @Json(name = "calories") val calories: Float? = null,
    @Json(name = "fat") val fat: Float? = null,
    @Json(name = "carbs") val carbs: Float? = null,
    @Json(name = "protein") val protein: Float? = null,
    @Json(name = "fiber") val fiber: Float? = null,
    @Json(name = "sugar") val sugar: Float? = null,
    @Json(name = "sodium") val sodium: Float? = null,
    @Json(name = "servings") val servings: List<OFPServingSizeDto>? = null
)

@JsonClass(generateAdapter = true)
data class OFPServingSizeDto(
    @Json(name = "mult") val mult: Float? = null,
    @Json(name = "value") val value: Float? = null,
    @Json(name = "unit") val unit: String? = null
)

interface OpenFitnessPalApi {
    @GET("{query}")
    suspend fun searchFoods(
        @Path("query") query: String,
        @Query("results") results: Int = 10,
        @Query("generics") generics: Boolean? = null
    ): List<OFPFoodItemDto>
}

