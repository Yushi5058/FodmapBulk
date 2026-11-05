package com.fodmapbulk.app.domain.sync

import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.FoodEntity
import org.json.JSONArray
import org.json.JSONObject

data class SyncResult(
    val importedCount: Int,
    val message: String
)

object FodmapAtoZSyncManager {

    suspend fun importJson(jsonContent: String, foodDao: FoodDao): SyncResult {
        return try {
            val trimmed = jsonContent.trim()
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("foods") ?: obj.optJSONArray("items") ?: JSONArray()
            } else {
                JSONArray()
            }

            val newEntities = mutableListOf<FoodEntity>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val name = item.optString("name").ifBlank {
                    item.optString("nameEn").ifBlank { item.optString("food_name") }
                }
                if (name.isBlank()) continue

                val category = item.optString("category", "General")
                val rating = item.optString("rating").ifBlank {
                    item.optString("overall", "Low")
                }.lowercase()

                val greenMax = when {
                    rating.contains("low") || rating.contains("green") -> item.optInt("greenMaxGrams", 200)
                    rating.contains("med") || rating.contains("amber") || rating.contains("yellow") -> item.optInt("greenMaxGrams", 50)
                    else -> item.optInt("greenMaxGrams", 15)
                }

                val amberMax = when {
                    rating.contains("low") || rating.contains("green") -> item.optInt("amberMaxGrams", 350)
                    rating.contains("med") || rating.contains("amber") || rating.contains("yellow") -> item.optInt("amberMaxGrams", 100)
                    else -> item.optInt("amberMaxGrams", 30)
                }

                val subgroup = item.optString("subgroup").ifBlank {
                    item.optString("primaryFodmapSubgroup", "FODMAP A to Z import")
                }

                newEntities.add(
                    FoodEntity(
                        nameEn = name,
                        nameFr = if (item.has("nameFr") && !item.isNull("nameFr")) item.getString("nameFr") else null,
                        category = category,
                        caloriesPer100g = item.optDouble("caloriesPer100g", 120.0).toFloat(),
                        proteinPer100g = item.optDouble("proteinPer100g", 4.0).toFloat(),
                        carbsPer100g = item.optDouble("carbsPer100g", 20.0).toFloat(),
                        fatPer100g = item.optDouble("fatPer100g", 1.0).toFloat(),
                        greenMaxGrams = greenMax,
                        amberMaxGrams = amberMax,
                        primaryFodmapSubgroup = subgroup,
                        notes = item.optString("notes", "Imported from FODMAP A to Z format")
                    )
                )
            }

            if (newEntities.isNotEmpty()) {
                foodDao.insertAll(newEntities)
            }

            SyncResult(
                importedCount = newEntities.size,
                message = "Successfully synchronized ${newEntities.size} foods from FODMAP A to Z format."
            )
        } catch (e: Exception) {
            SyncResult(importedCount = 0, message = "Import failed: ${e.message}")
        }
    }

    suspend fun importCsv(csvContent: String, foodDao: FoodDao): SyncResult {
        return try {
            val lines = csvContent.lines().filter { it.isNotBlank() }
            if (lines.isEmpty()) return SyncResult(0, "CSV is empty")

            val newEntities = mutableListOf<FoodEntity>()
            // Expected headers: Name,Category,Rating,Subgroup,GreenGrams
            val dataLines = if (lines.first().contains("Name", ignoreCase = true)) lines.drop(1) else lines

            for (line in dataLines) {
                val cols = line.split(",").map { it.trim().removeSurrounding("\"") }
                if (cols.isEmpty() || cols[0].isBlank()) continue

                val name = cols[0]
                val category = cols.getOrElse(1) { "General" }
                val rating = cols.getOrElse(2) { "Low" }.lowercase()
                val subgroup = cols.getOrElse(3) { "FODMAP A to Z" }
                val greenMax = cols.getOrNull(4)?.toIntOrNull() ?: if (rating.contains("low")) 200 else 50
                val amberMax = (greenMax * 1.5).toInt()

                newEntities.add(
                    FoodEntity(
                        nameEn = name,
                        category = category,
                        caloriesPer100g = 100f,
                        proteinPer100g = 2f,
                        carbsPer100g = 20f,
                        fatPer100g = 0.5f,
                        greenMaxGrams = greenMax,
                        amberMaxGrams = amberMax,
                        primaryFodmapSubgroup = subgroup,
                        notes = "Imported from FODMAP A to Z CSV"
                    )
                )
            }

            if (newEntities.isNotEmpty()) {
                foodDao.insertAll(newEntities)
            }

            SyncResult(
                importedCount = newEntities.size,
                message = "Successfully imported ${newEntities.size} items from CSV."
            )
        } catch (e: Exception) {
            SyncResult(0, "CSV parsing failed: ${e.message}")
        }
    }

    fun getSampleAtoZBackup(): String {
        return """
            [
              {"nameEn": "Buckwheat Groats (Sarrasin)", "category": "Grain", "overall": "Low", "greenMaxGrams": 100, "amberMaxGrams": 160, "subgroup": "None (Low FODMAP)", "caloriesPer100g": 343, "proteinPer100g": 13.3, "carbsPer100g": 71.5, "fatPer100g": 3.4, "notes": "FODMAP A to Z verified staple carb."},
              {"nameEn": "Millet (cooked)", "category": "Grain", "overall": "Low", "greenMaxGrams": 180, "amberMaxGrams": 250, "subgroup": "None (Low FODMAP)", "caloriesPer100g": 119, "proteinPer100g": 3.5, "carbsPer100g": 23.7, "fatPer100g": 1.0, "notes": "Safe low-FODMAP seed grain."},
              {"nameEn": "Polenta / Cornmeal", "category": "Grain", "overall": "Low", "greenMaxGrams": 255, "amberMaxGrams": 350, "subgroup": "None", "caloriesPer100g": 70, "proteinPer100g": 1.5, "carbsPer100g": 15.0, "fatPer100g": 0.4, "notes": "Excellent Moroccan couscous replacement."},
              {"nameEn": "Tahini (Sesame paste)", "category": "Fat", "overall": "Medium", "greenMaxGrams": 20, "amberMaxGrams": 30, "subgroup": "GOS / fructans", "caloriesPer100g": 595, "proteinPer100g": 17.0, "carbsPer100g": 21.0, "fatPer100g": 54.0, "notes": "Limit to 1 tablespoon to avoid GOS stacking."},
              {"nameEn": "Dark Chocolate (>70%)", "category": "Treat", "overall": "Low", "greenMaxGrams": 30, "amberMaxGrams": 50, "subgroup": "Lactose (low)", "caloriesPer100g": 598, "proteinPer100g": 7.8, "carbsPer100g": 46.0, "fatPer100g": 43.0, "notes": "Safe bulking calorie booster in moderation."}
            ]
        """.trimIndent()
    }
}
