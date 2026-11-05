package com.fodmapbulk.app

import com.fodmapbulk.app.data.remote.OFFProductResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MoshiAndSeedValidationTest {

    @Test
    fun testMoshiReflectiveParsing() {
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(OFFProductResponse::class.java)

        val json = """
            {
                "status": 1,
                "status_verbose": "product found",
                "product": {
                    "code": "3017620422003",
                    "product_name": "Nutella",
                    "product_name_fr": "Nutella pâte à tartiner",
                    "ingredients_text": "Sugar, palm oil, hazelnuts (13%), skimmed milk powder (8.7%), fat-reduced cocoa (7.4%), emulsifier: lecithins (soya), vanillin.",
                    "ingredients": [
                        {"id": "en:sugar", "text": "Sugar"},
                        {"id": "en:hazelnuts", "text": "hazelnuts"}
                    ]
                }
            }
        """.trimIndent()

        val response = adapter.fromJson(json)
        assertNotNull(response)
        assertEquals(1, response?.status)
        assertEquals("Nutella", response?.product?.productName)
        assertEquals("3017620422003", response?.product?.code)
        assertEquals(2, response?.product?.ingredients?.size)
        assertEquals("Sugar", response?.product?.ingredients?.get(0)?.text)
    }

    @Test
    fun testInitialFoodsJsonStructureAndValues() {
        val jsonFile = File("src/main/assets/initial_foods.json")
        assertTrue("initial_foods.json must exist in assets", jsonFile.exists())

        val moshi = Moshi.Builder().build()
        val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, Map::class.java)
        val adapter = moshi.adapter<List<Map<String, Any?>>>(type)
        val items = adapter.fromJson(jsonFile.readText())

        assertNotNull("items must not be null", items)
        assertTrue("initial_foods.json must contain at least 25 items", items!!.size >= 25)

        for (item in items) {
            val nameEn = item["nameEn"] as? String
            val category = item["category"] as? String
            val calories = (item["caloriesPer100g"] as? Number)?.toDouble()
            val protein = (item["proteinPer100g"] as? Number)?.toDouble()
            val carbs = (item["carbsPer100g"] as? Number)?.toDouble()
            val fat = (item["fatPer100g"] as? Number)?.toDouble()
            val greenMax = (item["greenMaxGrams"] as? Number)?.toInt()
            val amberMax = (item["amberMaxGrams"] as? Number)?.toInt()
            val primaryFodmap = item["primaryFodmapSubgroup"] as? String

            assertTrue("nameEn is required and non-blank", !nameEn.isNullOrBlank())
            assertTrue("category is required and non-blank", !category.isNullOrBlank())
            assertNotNull("caloriesPer100g >= 0", calories)
            assertTrue("caloriesPer100g >= 0", calories!! >= 0)
            assertNotNull("proteinPer100g >= 0", protein)
            assertTrue("proteinPer100g >= 0", protein!! >= 0)
            assertNotNull("carbsPer100g >= 0", carbs)
            assertTrue("carbsPer100g >= 0", carbs!! >= 0)
            assertNotNull("fatPer100g >= 0", fat)
            assertTrue("fatPer100g >= 0", fat!! >= 0)
            assertNotNull("greenMaxGrams >= 0", greenMax)
            assertTrue("greenMaxGrams >= 0", greenMax!! >= 0)
            assertNotNull("amberMaxGrams >= greenMax", amberMax)
            assertTrue("amberMaxGrams >= greenMax", amberMax!! >= greenMax)
            assertTrue("primaryFodmapSubgroup is required", !primaryFodmap.isNullOrBlank())
        }
    }
}

