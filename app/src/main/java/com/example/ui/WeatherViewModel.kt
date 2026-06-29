package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.FavoriteLocation
import com.example.data.WeatherInfo
import com.example.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(val weatherInfo: WeatherInfo) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = WeatherRepository(db.locationDao())

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _currentCity = MutableStateFlow("New York")
    val currentCity: StateFlow<String> = _currentCity.asStateFlow()

    // Interactive AI Assistant states
    private val _aiResponse = MutableStateFlow<String?>(null)
    val aiResponse: StateFlow<String?> = _aiResponse.asStateFlow()

    private val _aiResponseLoading = MutableStateFlow(false)
    val aiResponseLoading: StateFlow<Boolean> = _aiResponseLoading.asStateFlow()

    // Favorite locations flow from Room DB
    val favoriteLocations: StateFlow<List<FavoriteLocation>> = repository.getFavorites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Load initial city weather on start
        fetchWeather(_currentCity.value)
    }

    fun selectCity(cityName: String) {
        _currentCity.value = cityName
        fetchWeather(cityName)
    }

    fun fetchWeather(cityName: String) {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                val weather = repository.getWeather(cityName)
                _uiState.value = WeatherUiState.Success(weather)
                // Normalize the current city name to match formatted response
                _currentCity.value = weather.cityName
            } catch (e: Exception) {
                _uiState.value = WeatherUiState.Error(e.message ?: "Failed to fetch weather data")
            }
        }
    }

    fun toggleFavorite(cityName: String) {
        viewModelScope.launch {
            val isFav = favoriteLocations.value.any { it.cityName.equals(cityName, ignoreCase = true) }
            if (isFav) {
                repository.removeFavorite(cityName)
            } else {
                repository.addFavorite(cityName)
            }
        }
    }

    fun isFavorite(cityName: String): Boolean {
        return favoriteLocations.value.any { it.cityName.equals(cityName, ignoreCase = true) }
    }

    /**
     * Ask the AI Assistant a custom question about the current weather conditions.
     */
    fun askAssistant(question: String, temp: Int, condition: String, cityName: String) {
        viewModelScope.launch {
            _aiResponseLoading.value = true
            _aiResponse.value = null
            try {
                val apiKey = com.example.BuildConfig.GEMINI_API_KEY
                if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY") {
                    val prompt = """
                        You are a warm, professional weather assistant.
                        Current City: $cityName
                        Weather: $condition, $temp°C
                        Resident Question: "$question"
                        
                        Please answer their question directly, helpfully, and with absolute meteorology focus. 
                        Limit your reply to exactly 2-3 clear sentences. No markdown formatting.
                    """.trimIndent()

                    val responseText = callGeminiForText(prompt, apiKey)
                    _aiResponse.value = responseText
                } else {
                    // Smart fallback answers based on condition & keyword match
                    _aiResponse.value = generateSimulatedAiResponse(question, temp, condition, cityName)
                }
            } catch (e: Exception) {
                _aiResponse.value = "Unable to process right now: ${e.localizedMessage ?: "Network timeout"}. Fallback guidance: Dress appropriately for ${condition.lowercase()} conditions."
            } finally {
                _aiResponseLoading.value = false
            }
        }
    }

    private suspend fun callGeminiForText(prompt: String, apiKey: String): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
        val jsonRequest = org.json.JSONObject().apply {
            put("contents", org.json.JSONArray().apply {
                put(org.json.JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(org.json.JSONObject().apply { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", org.json.JSONObject().apply {
                put("temperature", 0.7)
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = jsonRequest.toString().toRequestBody(mediaType)
        val request = okhttp3.Request.Builder()
            .url(url)
            .post(body)
            .build()

        val client = okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP Error ${response.code}")
            val bodyStr = response.body?.string() ?: throw Exception("Empty Response")
            val jsonResponse = org.json.JSONObject(bodyStr)
            val candidates = jsonResponse.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            parts.getJSONObject(0).getString("text").trim()
        }
    }

    private fun generateSimulatedAiResponse(question: String, temp: Int, condition: String, cityName: String): String {
        val q = question.lowercase()
        val cond = condition.lowercase()
        return when {
            q.contains("run") || q.contains("jog") || q.contains("hiking") || q.contains("outside") -> {
                when (cond) {
                    "sunny" -> "It's a perfect day for outdoor activities in $cityName! Just make sure to wear sunscreen, stay hydrated, and try to avoid the peak heat hours."
                    "stormy" -> "I strongly advise against going outside or running in $cityName right now. The severe thunderstorms and lighting pose critical safety hazards."
                    "rainy" -> "Outdoor exercise is possible but might be uncomfortable in $cityName with the rain. If you do go, wear high-visibility water-resistant activewear."
                    "snowy" -> "Be careful of slippery paths and freezing wind chills. Indoor cardio might be safer, but if you go out, dress in thermal windproof layers!"
                    else -> "Cloudy skies make for a comfortable, cool environment for a run in $cityName today. Keep an eye out for potential misting, but otherwise enjoy!"
                }
            }
            q.contains("umbrella") || q.contains("jacket") || q.contains("wear") || q.contains("attire") -> {
                when (cond) {
                    "rainy" -> "Yes, definitely take an umbrella and a waterproof jacket with you! Active rain sweeps are moving across the area."
                    "stormy" -> "An umbrella won't protect you from the high stormy winds in $cityName; staying inside is the best option. If you must go out, heavy protective gear is necessary."
                    "sunny" -> "No umbrella needed today! Light, breathable clothing, sunglasses, and a sunhat are ideal for these warm $temp°C conditions."
                    "snowy" -> "Ditch the umbrella and go for a heavy insulated winter coat, gloves, and a beanie to combat the freezing temperatures."
                    else -> "An umbrella isn't necessary, but carrying a light windbreaker or layer is smart, as the overcast sky and breeze in $cityName can feel cool."
                }
            }
            else -> {
                "With the current $condition conditions in $cityName ($temp°C), I recommend planning activities around the weather. It is always wise to keep an eye on active radar sectors before embarking on major trips!"
            }
        }
    }
}
