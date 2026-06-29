package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class WeatherRepository(private val locationDao: LocationDao) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    // Retrieve favorite locations from DB
    fun getFavorites() = locationDao.getAllFavorites()

    suspend fun addFavorite(cityName: String) {
        locationDao.insertFavorite(FavoriteLocation(cityName))
    }

    suspend fun removeFavorite(cityName: String) {
        locationDao.deleteFavoriteByName(cityName)
    }

    /**
     * Get weather information.
     * Tries the Gemini API if a valid key is set.
     * If empty, invalid, or in case of network error, falls back to local simulation.
     */
    suspend fun getWeather(cityName: String): WeatherInfo = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY") {
            try {
                return@withContext fetchFromGemini(cityName, apiKey)
            } catch (e: Exception) {
                Log.e("WeatherRepository", "Gemini API failed: ${e.message}. Falling back to simulation.", e)
            }
        }
        return@withContext generateSimulatedWeather(cityName)
    }

    private fun fetchFromGemini(cityName: String, apiKey: String): WeatherInfo {
        val systemPrompt = """
            You are an advanced meteorological AI engine that returns structured weather reports in strictly valid JSON format.
            You must output a single JSON object matching this schema:
            {
              "cityName": "String (the requested city formatted neatly)",
              "currentTemp": Integer (degrees in Celsius, e.g. 24),
              "highTemp": Integer,
              "lowTemp": Integer,
              "condition": "SUNNY" | "CLOUDY" | "RAINY" | "STORMY" | "SNOWY",
              "humidity": Integer (percentage between 0 and 100),
              "windSpeed": Integer (km/h),
              "pressure": Integer (hPa, e.g. 1013),
              "uvIndex": Integer (0 to 11+),
              "airQuality": "String (e.g. Good, Moderate, Poor)",
              "aiBrief": "String (a short, catchy 1-sentence weather summary)",
              "aiCommentary": "String (a detailed 2-3 sentence commentary outlining safety, radar expectations, or umbrella advice)",
              "hourlyForecasts": [
                { "hour": "08:00", "temp": 18, "condition": "SUNNY", "rainProbability": 0 },
                ... (provide exactly 6 continuous sequential hourly entries)
              ],
              "dailyForecasts": [
                { "dayName": "Mon", "highTemp": 22, "lowTemp": 14, "condition": "CLOUDY" },
                ... (provide exactly 5 sequential daily forecast entries)
              ],
              "alerts": [
                {
                  "title": "String (e.g. High Heat Advisory or Severe Thunderstorm Watch or Heavy Rainfall Warning)",
                  "severity": "MINOR" | "MODERATE" | "SEVERE" | "EXTREME",
                  "issuedBy": "String (e.g. National Weather Service)",
                  "description": "String (details of the warning/watch)",
                  "instructions": "String (safety recommendations)",
                  "effectiveTime": "String (validity times)"
                }
              ] (can be empty if no alerts apply, but return 1-2 alerts if the weather is Stormy/Snowy or extreme)
            }
            Ensure NO markdown wrapping is around the JSON. Return only the raw JSON.
        """.trimIndent()

        val prompt = "Generate a highly realistic meteorological forecast for: $cityName. Reflect the real local climate, current season, or typical weather conditions."

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", systemPrompt) })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.5)
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = jsonRequest.toString().toRequestBody(mediaType)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("HTTP Error: ${response.code} ${response.message}")
            }
            val responseBody = response.body?.string() ?: throw Exception("Empty response body")
            val jsonResponse = JSONObject(responseBody)
            val candidates = jsonResponse.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            var text = parts.getJSONObject(0).getString("text").trim()

            // Strip potential markdown wrapping if present
            if (text.startsWith("```json")) {
                text = text.removePrefix("```json")
            }
            if (text.endsWith("```")) {
                text = text.removeSuffix("```")
            }
            text = text.trim()

            val weatherJson = JSONObject(text)
            return parseWeatherJson(weatherJson)
        }
    }

    private fun parseWeatherJson(json: JSONObject): WeatherInfo {
        val cityName = json.getString("cityName")
        val currentTemp = json.getInt("currentTemp")
        val highTemp = json.getInt("highTemp")
        val lowTemp = json.getInt("lowTemp")
        val condition = WeatherCondition.valueOf(json.getString("condition").uppercase())
        val humidity = json.getInt("humidity")
        val windSpeed = json.getInt("windSpeed")
        val pressure = json.getInt("pressure")
        val uvIndex = json.getInt("uvIndex")
        val airQuality = json.getString("airQuality")
        val aiBrief = json.getString("aiBrief")
        val aiCommentary = json.getString("aiCommentary")

        val hourlyArray = json.getJSONArray("hourlyForecasts")
        val hourlyList = mutableListOf<HourlyForecast>()
        for (i in 0 until hourlyArray.length()) {
            val hObj = hourlyArray.getJSONObject(i)
            hourlyList.add(
                HourlyForecast(
                    hour = hObj.getString("hour"),
                    temp = hObj.getInt("temp"),
                    condition = WeatherCondition.valueOf(hObj.getString("condition").uppercase()),
                    rainProbability = hObj.getInt("rainProbability")
                )
            )
        }

        val dailyArray = json.getJSONArray("dailyForecasts")
        val dailyList = mutableListOf<DailyForecast>()
        for (i in 0 until dailyArray.length()) {
            val dObj = dailyArray.getJSONObject(i)
            dailyList.add(
                DailyForecast(
                    dayName = dObj.getString("dayName"),
                    highTemp = dObj.getInt("highTemp"),
                    lowTemp = dObj.getInt("lowTemp"),
                    condition = WeatherCondition.valueOf(dObj.getString("condition").uppercase())
                )
            )
        }

        val alertsArray = json.optJSONArray("alerts")
        val alertsList = mutableListOf<SevereAlert>()
        if (alertsArray != null) {
            for (i in 0 until alertsArray.length()) {
                val aObj = alertsArray.getJSONObject(i)
                alertsList.add(
                    SevereAlert(
                        title = aObj.getString("title"),
                        severity = AlertSeverity.valueOf(aObj.getString("severity").uppercase()),
                        issuedBy = aObj.getString("issuedBy"),
                        description = aObj.getString("description"),
                        instructions = aObj.getString("instructions"),
                        effectiveTime = aObj.getString("effectiveTime")
                    )
                )
            }
        }

        return WeatherInfo(
            cityName = cityName,
            currentTemp = currentTemp,
            highTemp = highTemp,
            lowTemp = lowTemp,
            condition = condition,
            humidity = humidity,
            windSpeed = windSpeed,
            pressure = pressure,
            uvIndex = uvIndex,
            airQuality = airQuality,
            aiBrief = aiBrief,
            aiCommentary = aiCommentary,
            hourlyForecasts = hourlyList,
            dailyForecasts = dailyList,
            alerts = alertsList
        )
    }

    /**
     * Fallback high-fidelity local simulator.
     * Tailors forecasts to specific search keywords.
     */
    fun generateSimulatedWeather(cityName: String): WeatherInfo {
        val normalized = cityName.lowercase()
        val condition = when {
            normalized.contains("london") || normalized.contains("rain") || normalized.contains("seattle") -> WeatherCondition.RAINY
            normalized.contains("storm") || normalized.contains("miami") || normalized.contains("florida") -> WeatherCondition.STORMY
            normalized.contains("snow") || normalized.contains("aspen") || normalized.contains("alaska") || normalized.contains("oslo") -> WeatherCondition.SNOWY
            normalized.contains("cloud") || normalized.contains("san francisco") || normalized.contains("paris") -> WeatherCondition.CLOUDY
            else -> WeatherCondition.SUNNY
        }

        val currentTemp = when (condition) {
            WeatherCondition.SUNNY -> Random.nextInt(26, 38)
            WeatherCondition.CLOUDY -> Random.nextInt(14, 21)
            WeatherCondition.RAINY -> Random.nextInt(10, 16)
            WeatherCondition.STORMY -> Random.nextInt(18, 25)
            WeatherCondition.SNOWY -> Random.nextInt(-8, 1)
        }

        val highTemp = currentTemp + Random.nextInt(2, 6)
        val lowTemp = currentTemp - Random.nextInt(4, 9)
        val humidity = when (condition) {
            WeatherCondition.SUNNY -> Random.nextInt(25, 45)
            WeatherCondition.CLOUDY -> Random.nextInt(50, 70)
            WeatherCondition.RAINY, WeatherCondition.STORMY -> Random.nextInt(80, 98)
            WeatherCondition.SNOWY -> Random.nextInt(60, 85)
        }

        val windSpeed = when (condition) {
            WeatherCondition.STORMY -> Random.nextInt(40, 75)
            WeatherCondition.SUNNY -> Random.nextInt(5, 15)
            else -> Random.nextInt(10, 30)
        }

        val pressure = 1013 + Random.nextInt(-20, 10)
        val uvIndex = if (condition == WeatherCondition.SUNNY) Random.nextInt(6, 11) else Random.nextInt(1, 4)
        val airQuality = if (windSpeed > 30) "Good (Wind-cleared)" else "Moderate"

        val aiBrief = when (condition) {
            WeatherCondition.SUNNY -> "Bright skies ahead in $cityName. Perfect day for outdoor exploration!"
            WeatherCondition.CLOUDY -> "Overcast canopy covering $cityName today with calm breezes."
            WeatherCondition.RAINY -> "Persistent rainfall sweep across $cityName. Grab a rain jacket!"
            WeatherCondition.STORMY -> "Heavy thunder cells developing over $cityName. High wind danger."
            WeatherCondition.SNOWY -> "Crisp winter wonderland in $cityName. Expect accumulation."
        }

        val aiCommentary = when (condition) {
            WeatherCondition.SUNNY -> "UV index is elevated. We recommend sunscreen if spending time outdoors. Warm air currents will persist until early evening."
            WeatherCondition.CLOUDY -> "High-altitude clouds offer relief from strong solar glare. Radar reveals no major precipitation threats, but humidity is climbing."
            WeatherCondition.RAINY -> "Active radar maps show light to moderate bands sweeps. Expect pooling on low-lying roads. An umbrella is strongly advised for the next several hours."
            WeatherCondition.STORMY -> "WARNING: Multiple severe cloud-to-ground lightning triggers observed in neighboring sectors. Secure loose patio items and avoid direct travel during active cells."
            WeatherCondition.SNOWY -> "Sub-freezing layers are solidifying. Road conditions may degrade quickly. Radar displays incoming powder cells aggregating from the northwest."
        }

        val hours = listOf("08:00", "11:00", "14:00", "17:00", "20:00", "23:00")
        val hourlyList = hours.mapIndexed { idx, hour ->
            val tempOffset = when (idx) {
                0 -> -3; 1 -> 0; 2 -> 2; 3 -> 1; 4 -> -2; else -> -5
            }
            HourlyForecast(
                hour = hour,
                temp = currentTemp + tempOffset,
                condition = if (idx > 3 && condition == WeatherCondition.STORMY) WeatherCondition.RAINY else condition,
                rainProbability = when (condition) {
                    WeatherCondition.SUNNY -> 0
                    WeatherCondition.CLOUDY -> 15
                    WeatherCondition.RAINY -> 85
                    WeatherCondition.STORMY -> 95
                    WeatherCondition.SNOWY -> 70
                }
            )
        }

        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
        val dailyList = days.mapIndexed { idx, day ->
            val dayCondition = if (idx % 2 == 0) condition else {
                if (condition == WeatherCondition.SUNNY) WeatherCondition.CLOUDY else WeatherCondition.SUNNY
            }
            DailyForecast(
                dayName = day,
                highTemp = highTemp + Random.nextInt(-3, 3),
                lowTemp = lowTemp + Random.nextInt(-3, 3),
                condition = dayCondition
            )
        }

        val alerts = mutableListOf<SevereAlert>()
        if (condition == WeatherCondition.STORMY) {
            alerts.add(
                SevereAlert(
                    title = "Severe Thunderstorm Warning",
                    severity = AlertSeverity.SEVERE,
                    issuedBy = "National Meteorology Agency",
                    description = "A strong line of thunderstorms capable of producing wind gusts up to 80 km/h, intense localized rainfall, and frequent cloud-to-ground lightning.",
                    instructions = "Move indoors immediately. Stay away from windows and do not use wired electrical appliances during active cells.",
                    effectiveTime = "Active now until 21:00"
                )
            )
        } else if (condition == WeatherCondition.SNOWY) {
            alerts.add(
                SevereAlert(
                    title = "Winter Weather Advisory",
                    severity = AlertSeverity.MODERATE,
                    issuedBy = "Regional Climate Center",
                    description = "Heavy snowfall aggregation with local wind gusts. Expected accumulation of 5 to 10 cm of snow.",
                    instructions = "Exercise extreme caution when driving. Maintain safe following distances. Keep an emergency travel kit in your vehicle.",
                    effectiveTime = "From 12:00 until tomorrow 08:00"
                )
            )
        } else if (condition == WeatherCondition.SUNNY && currentTemp >= 35) {
            alerts.add(
                SevereAlert(
                    title = "Excessive Heat Warning",
                    severity = AlertSeverity.EXTREME,
                    issuedBy = "Unified Meteorological Service",
                    description = "Dangerous temperature spikes expected to exceed heat tolerances. Risk of heat cramps or heat exhaustion.",
                    instructions = "Drink plenty of fluids, stay in an air-conditioned room, keep out of the direct sun, and check on elderly neighbors.",
                    effectiveTime = "Until 19:00"
                )
            )
        }

        return WeatherInfo(
            cityName = cityName.split(",").first().trim().lowercase().capitalize(),
            currentTemp = currentTemp,
            highTemp = highTemp,
            lowTemp = lowTemp,
            condition = condition,
            humidity = humidity,
            windSpeed = windSpeed,
            pressure = pressure,
            uvIndex = uvIndex,
            airQuality = airQuality,
            aiBrief = aiBrief,
            aiCommentary = aiCommentary,
            hourlyForecasts = hourlyList,
            dailyForecasts = dailyList,
            alerts = alerts
        )
    }
}
