package com.fodmapbulk.app.data.remote

import com.squareup.moshi.Json

data class OFFProductResponse(
    @Json(name = "status") val status: Int? = null,
    @Json(name = "status_verbose") val statusVerbose: String? = null,
    @Json(name = "product") val product: OFFProduct? = null
)

data class OFFSearchResponse(
    @Json(name = "count") val count: Int? = null,
    @Json(name = "products") val products: List<OFFProduct>? = null
)

data class OFFProduct(
    @Json(name = "code") val code: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "product_name_fr") val productNameFr: String? = null,
    @Json(name = "brands") val brands: String? = null,
    @Json(name = "ingredients_text") val ingredientsText: String? = null,
    @Json(name = "ingredients_text_fr") val ingredientsTextFr: String? = null,
    @Json(name = "ingredients") val ingredients: List<OFFIngredient>? = null,
    @Json(name = "nutriments") val nutriments: OFFNutriments? = null
)

data class OFFIngredient(
    @Json(name = "id") val id: String? = null,
    @Json(name = "text") val text: String? = null
)

data class OFFNutriments(
    @Json(name = "energy-kcal_100g") val energyKcal100g: Float? = null,
    @Json(name = "proteins_100g") val proteins100g: Float? = null,
    @Json(name = "carbohydrates_100g") val carbohydrates100g: Float? = null,
    @Json(name = "fat_100g") val fat100g: Float? = null,
    @Json(name = "sugars_100g") val sugars100g: Float? = null,
    @Json(name = "fiber_100g") val fiber100g: Float? = null,
    @Json(name = "sodium_100g") val sodium100g: Float? = null
)
