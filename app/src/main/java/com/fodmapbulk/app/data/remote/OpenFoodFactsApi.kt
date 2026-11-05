package com.fodmapbulk.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface OpenFoodFactsApi {
    @GET("product/{barcode}.json")
    suspend fun getProduct(@Path("barcode") barcode: String): OFFProductResponse
}
