package com.fodmapbulk.app.data.remote

import com.squareup.moshi.Json

data class OFFProductResponse(
    @Json(name = "status") val status: Int? = null,
    @Json(name = "status_verbose") val statusVerbose: String? = null,
    @Json(name = "product") val product: OFFProduct? = null
)

data class OFFProduct(
    @Json(name = "code") val code: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "product_name_fr") val productNameFr: String? = null,
    @Json(name = "ingredients_text") val ingredientsText: String? = null,
    @Json(name = "ingredients_text_fr") val ingredientsTextFr: String? = null,
    @Json(name = "ingredients") val ingredients: List<OFFIngredient>? = null
)

data class OFFIngredient(
    @Json(name = "id") val id: String? = null,
    @Json(name = "text") val text: String? = null
)
