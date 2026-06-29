package com.example.data

enum class WeatherCondition(val label: String) {
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    RAINY("Rainy"),
    STORMY("Stormy"),
    SNOWY("Snowy")
}

data class WeatherInfo(
    val cityName: String,
    val currentTemp: Int,
    val highTemp: Int,
    val lowTemp: Int,
    val condition: WeatherCondition,
    val humidity: Int, // %
    val windSpeed: Int, // km/h
    val pressure: Int, // hPa
    val uvIndex: Int,
    val airQuality: String,
    val aiBrief: String,
    val aiCommentary: String,
    val hourlyForecasts: List<HourlyForecast>,
    val dailyForecasts: List<DailyForecast>,
    val alerts: List<SevereAlert>
)

data class HourlyForecast(
    val hour: String,
    val temp: Int,
    val condition: WeatherCondition,
    val rainProbability: Int // %
)

data class DailyForecast(
    val dayName: String,
    val highTemp: Int,
    val lowTemp: Int,
    val condition: WeatherCondition
)

enum class AlertSeverity {
    MINOR, MODERATE, SEVERE, EXTREME
}

data class SevereAlert(
    val title: String,
    val severity: AlertSeverity,
    val issuedBy: String,
    val description: String,
    val instructions: String,
    val effectiveTime: String
)
