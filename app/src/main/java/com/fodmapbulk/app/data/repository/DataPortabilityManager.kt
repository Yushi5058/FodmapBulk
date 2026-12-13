package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.AppDatabase
import com.fodmapbulk.app.data.local.DailyMetricsEntity
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.local.WeightEntryEntity
import com.fodmapbulk.app.data.local.WorkoutSessionEntity
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object DataPortabilityManager {

    suspend fun exportToJson(db: AppDatabase): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 7)
        root.put("exportedAt", System.currentTimeMillis())

        val mealsArr = JSONArray()
        for (m in db.dayPlanDao().getAllMealsDirect()) {
            mealsArr.put(JSONObject().apply {
                put("date", m.date)
                put("mealType", m.mealType)
                put("foodName", m.foodName)
                put("grams", m.grams)
                put("calories", m.calories.toDouble())
                put("protein", m.protein.toDouble())
                put("carbs", m.carbs.toDouble())
                put("fat", m.fat.toDouble())
                put("stackingLoad", m.stackingLoad.toDouble())
                put("risk", m.risk.name)
                put("fodmapStatusTag", m.fodmapStatusTag)
            })
        }
        root.put("mealLogs", mealsArr)

        val productsArr = JSONArray()
        for (p in db.localProductDao().getAllProductsDirect()) {
            productsArr.put(JSONObject().apply {
                put("barcode", p.barcode)
                put("productName", p.productName)
                put("brand", p.brand ?: JSONObject.NULL)
                put("ingredientsText", p.ingredientsText ?: JSONObject.NULL)
                put("risk", p.risk.name)
                put("fodmapStatusTag", p.fodmapStatusTag)
                put("caloriesPer100g", p.caloriesPer100g?.toDouble() ?: JSONObject.NULL)
                put("proteinPer100g", p.proteinPer100g?.toDouble() ?: JSONObject.NULL)
                put("carbsPer100g", p.carbsPer100g?.toDouble() ?: JSONObject.NULL)
                put("fatPer100g", p.fatPer100g?.toDouble() ?: JSONObject.NULL)
                put("notes", p.notes ?: JSONObject.NULL)
                put("isCustom", p.isCustom)
                put("servingGrams", p.servingGrams?.toDouble() ?: JSONObject.NULL)
                put("servingLabel", p.servingLabel ?: JSONObject.NULL)
                put("source", p.source)
                put("isEstimated", p.isEstimated)
            })
        }
        root.put("customFoods", productsArr)

        val metricsArr = JSONArray()
        for (dm in db.dailyMetricsDao().getAll()) {
            metricsArr.put(JSONObject().apply {
                put("date", dm.date)
                put("weightKg", dm.weightKg?.toDouble() ?: JSONObject.NULL)
                put("ibsScore", dm.ibsScore)
                put("leftWristPain", dm.leftWristPain)
                put("shinSoreness", dm.shinSoreness)
                put("sleepHours", dm.sleepHours?.toDouble() ?: JSONObject.NULL)
                put("bedtime", dm.bedtime ?: JSONObject.NULL)
                put("wakeTime", dm.wakeTime ?: JSONObject.NULL)
                put("medicationNote", dm.medicationNote ?: JSONObject.NULL)
                put("notes", dm.notes ?: JSONObject.NULL)
            })
        }
        root.put("dailyMetrics", metricsArr)

        val sessionsArr = JSONArray()
        val allSets = db.workoutDao().getAllSets()
        for (s in db.workoutDao().getAllSessions()) {
            val setsArr = JSONArray()
            for (st in allSets.filter { it.sessionId == s.id }) {
                setsArr.put(JSONObject().apply {
                    put("exerciseName", st.exerciseName)
                    put("tier", st.tier)
                    put("sets", st.sets)
                    put("reps", st.reps)
                    put("amrapReps", st.amrapReps ?: JSONObject.NULL)
                    put("weightValue", st.weightValue.toDouble())
                    put("weightUnit", st.weightUnit)
                    put("completedCleanly", st.completedCleanly)
                    put("progressionHint", st.progressionHint ?: JSONObject.NULL)
                })
            }
            sessionsArr.put(JSONObject().apply {
                put("date", s.date)
                put("templateName", s.templateName)
                put("notes", s.notes ?: JSONObject.NULL)
                put("totalTonnageKg", s.totalTonnageKg.toDouble())
                put("durationMinutes", s.durationMinutes)
                put("sets", setsArr)
            })
        }
        root.put("workoutSessions", sessionsArr)

        root.toString(2)
    }

    suspend fun exportToCsv(db: AppDatabase): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()

        sb.appendLine("### MEAL_LOGS ###")
        sb.appendLine("date,mealType,foodName,grams,calories,protein,carbs,fat,risk,fodmapStatusTag")
        for (m in db.dayPlanDao().getAllMealsDirect()) {
            sb.appendLine("${csv(m.date)},${csv(m.mealType)},${csv(m.foodName)},${m.grams},${m.calories},${m.protein},${m.carbs},${m.fat},${m.risk.name},${csv(m.fodmapStatusTag)}")
        }

        sb.appendLine()
        sb.appendLine("### CUSTOM_FOODS ###")
        sb.appendLine("barcode,productName,brand,caloriesPer100g,proteinPer100g,carbsPer100g,fatPer100g,risk,fodmapStatusTag")
        for (p in db.localProductDao().getAllProductsDirect()) {
            sb.appendLine("${csv(p.barcode)},${csv(p.productName)},${csv(p.brand.orEmpty())},${p.caloriesPer100g ?: 0f},${p.proteinPer100g ?: 0f},${p.carbsPer100g ?: 0f},${p.fatPer100g ?: 0f},${p.risk.name},${csv(p.fodmapStatusTag)}")
        }

        sb.appendLine()
        sb.appendLine("### DAILY_METRICS ###")
        sb.appendLine("date,weightKg,ibsScore,leftWristPain,shinSoreness,sleepHours,bedtime,wakeTime,medicationNote,notes")
        for (dm in db.dailyMetricsDao().getAll()) {
            sb.appendLine("${csv(dm.date)},${dm.weightKg ?: ""},${dm.ibsScore},${dm.leftWristPain},${dm.shinSoreness},${dm.sleepHours ?: ""},${csv(dm.bedtime.orEmpty())},${csv(dm.wakeTime.orEmpty())},${csv(dm.medicationNote.orEmpty())},${csv(dm.notes.orEmpty())}")
        }

        sb.appendLine()
        sb.appendLine("### WORKOUT_HISTORY ###")
        sb.appendLine("date,templateName,exerciseName,tier,sets,reps,amrapReps,weightValue,weightUnit,volumeKg,completedCleanly")
        val sessionsById = db.workoutDao().getAllSessions().associateBy { it.id }
        for (st in db.workoutDao().getAllSets()) {
            val s = sessionsById[st.sessionId]
            sb.appendLine("${csv(s?.date.orEmpty())},${csv(s?.templateName.orEmpty())},${csv(st.exerciseName)},${csv(st.tier)},${st.sets},${st.reps},${st.amrapReps ?: ""},${st.weightValue},${csv(st.weightUnit)},${st.volumeKg()},${st.completedCleanly}")
        }

        sb.toString()
    }

    suspend fun importFromJson(db: AppDatabase, jsonStr: String): Int = withContext(Dispatchers.IO) {
        var count = 0
        val root = JSONObject(jsonStr)

        root.optJSONArray("customFoods")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.localProductDao().insertOrUpdate(
                    LocalProductEntity(
                        barcode = o.getString("barcode"),
                        productName = o.getString("productName"),
                        brand = if (o.isNull("brand")) null else o.optString("brand"),
                        ingredientsText = if (o.isNull("ingredientsText")) null else o.optString("ingredientsText"),
                        risk = runCatching { FodmapRisk.valueOf(o.optString("risk", "GREEN")) }.getOrDefault(FodmapRisk.GREEN),
                        fodmapStatusTag = o.optString("fodmapStatusTag", "PHASE_1_GREEN"),
                        caloriesPer100g = if (o.isNull("caloriesPer100g")) null else o.optDouble("caloriesPer100g").toFloat(),
                        proteinPer100g = if (o.isNull("proteinPer100g")) null else o.optDouble("proteinPer100g").toFloat(),
                        carbsPer100g = if (o.isNull("carbsPer100g")) null else o.optDouble("carbsPer100g").toFloat(),
                        fatPer100g = if (o.isNull("fatPer100g")) null else o.optDouble("fatPer100g").toFloat(),
                        notes = if (o.isNull("notes")) null else o.optString("notes"),
                        isCustom = o.optBoolean("isCustom", true),
                        servingGrams = if (o.isNull("servingGrams")) null else o.optDouble("servingGrams").toFloat(),
                        servingLabel = if (o.isNull("servingLabel")) null else o.optString("servingLabel"),
                        source = o.optString("source", "IMPORT"),
                        isEstimated = o.optBoolean("isEstimated", false),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                count++
            }
        }

        root.optJSONArray("mealLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.dayPlanDao().insertMeal(
                    DayPlanMealEntity(
                        date = o.getString("date"),
                        mealType = o.getString("mealType"),
                        foodName = o.getString("foodName"),
                        grams = o.getInt("grams"),
                        calories = o.optDouble("calories", 0.0).toFloat(),
                        protein = o.optDouble("protein", 0.0).toFloat(),
                        carbs = o.optDouble("carbs", 0.0).toFloat(),
                        fat = o.optDouble("fat", 0.0).toFloat(),
                        stackingLoad = o.optDouble("stackingLoad", 0.5).toFloat(),
                        risk = runCatching { FodmapRisk.valueOf(o.optString("risk", "GREEN")) }.getOrDefault(FodmapRisk.GREEN),
                        fodmapStatusTag = o.optString("fodmapStatusTag", "PHASE_1_GREEN")
                    )
                )
                count++
            }
        }

        root.optJSONArray("dailyMetrics")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val date = o.getString("date")
                val w = if (o.isNull("weightKg")) null else o.optDouble("weightKg").toFloat()
                db.dailyMetricsDao().upsert(
                    DailyMetricsEntity(
                        date = date,
                        weightKg = w,
                        ibsScore = o.optInt("ibsScore", 0),
                        leftWristPain = o.optInt("leftWristPain", 0),
                        shinSoreness = o.optInt("shinSoreness", 0),
                        sleepHours = if (o.isNull("sleepHours")) null else o.optDouble("sleepHours").toFloat(),
                        bedtime = if (o.isNull("bedtime")) null else o.optString("bedtime"),
                        wakeTime = if (o.isNull("wakeTime")) null else o.optString("wakeTime"),
                        medicationNote = if (o.isNull("medicationNote")) null else o.optString("medicationNote"),
                        notes = if (o.isNull("notes")) null else o.optString("notes")
                    )
                )
                if (w != null) {
                    db.weightDao().upsert(WeightEntryEntity(date = date, weightKg = w))
                }
                count++
            }
        }

        root.optJSONArray("workoutSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val sid = db.workoutDao().insertSession(
                    WorkoutSessionEntity(
                        date = o.getString("date"),
                        templateName = o.getString("templateName"),
                        notes = if (o.isNull("notes")) null else o.optString("notes"),
                        totalTonnageKg = o.optDouble("totalTonnageKg", 0.0).toFloat(),
                        durationMinutes = o.optInt("durationMinutes", 60)
                    )
                )
                o.optJSONArray("sets")?.let { sArr ->
                    val sets = mutableListOf<WorkoutSetEntity>()
                    for (j in 0 until sArr.length()) {
                        val so = sArr.getJSONObject(j)
                        sets.add(
                            WorkoutSetEntity(
                                sessionId = sid,
                                exerciseName = so.getString("exerciseName"),
                                tier = so.getString("tier"),
                                sets = so.getInt("sets"),
                                reps = so.getInt("reps"),
                                amrapReps = if (so.isNull("amrapReps")) null else so.optInt("amrapReps"),
                                weightValue = so.optDouble("weightValue", 0.0).toFloat(),
                                weightUnit = so.optString("weightUnit", "kg"),
                                completedCleanly = so.optBoolean("completedCleanly", true),
                                progressionHint = if (so.isNull("progressionHint")) null else so.optString("progressionHint"),
                                orderIndex = j
                            )
                        )
                    }
                    db.workoutDao().insertSets(sets)
                }
                count++
            }
        }

        count
    }

    private fun csv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
