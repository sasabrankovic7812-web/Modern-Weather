package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WeatherInfo
import com.example.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherDashboard(
    viewModel: WeatherViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentCity by viewModel.currentCity.collectAsStateWithLifecycle()
    val favoriteLocations by viewModel.favoriteLocations.collectAsStateWithLifecycle()
    val aiResponse by viewModel.aiResponse.collectAsStateWithLifecycle()
    val aiResponseLoading by viewModel.aiResponseLoading.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    // Global default starter cities shown if Room database is empty
    val defaultCities = listOf("New York", "London", "Paris", "Tokyo", "Sydney", "Aspen")

    // Compile active cities to show in horizontal tab strip
    val activeFavorites = if (favoriteLocations.isEmpty()) {
        defaultCities
    } else {
        favoriteLocations.map { it.cityName }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_scaffold")
            .background(MaterialTheme.colorScheme.background),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 1. Sleek Search Bar Text Field
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("city_search_bar"),
                placeholder = {
                    Text(
                        "Search city (e.g. Seattle, Austin...)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Icon Indicator",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        Button(
                            onClick = {
                                viewModel.selectCity(searchQuery.trim())
                                searchQuery = ""
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .height(38.dp)
                                .testTag("search_submit_button")
                        ) {
                            Text("Go", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Favorites / Starter Cities Horizontal Quick-Strip Tab
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = "Favorites Bookmark Symbol",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Locations",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f)) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(activeFavorites.size) { index ->
                            val city = activeFavorites[index]
                            val isSelected = city.equals(currentCity, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected)
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    )
                                    .clickable { viewModel.selectCity(city) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("location_tag_$city")
                            ) {
                                Text(
                                    text = city,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. UI State Loader or Content Scroll column
            Box(modifier = Modifier.weight(1f)) {
                when (val state = uiState) {
                    is WeatherUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Retrieving live forecasts & radar sweeps...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    is WeatherUiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = "⚠️ Network Timeout",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { viewModel.fetchWeather(currentCity) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Retry Connection")
                                }
                            }
                        }
                    }
                    is WeatherUiState.Success -> {
                        SuccessWeatherLayout(
                            weather = state.weatherInfo,
                            isFavorited = viewModel.isFavorite(state.weatherInfo.cityName),
                            onToggleFavorite = { viewModel.toggleFavorite(state.weatherInfo.cityName) },
                            aiResponse = aiResponse,
                            aiResponseLoading = aiResponseLoading,
                            onAskQuestion = { q ->
                                viewModel.askAssistant(
                                    question = q,
                                    temp = state.weatherInfo.currentTemp,
                                    condition = state.weatherInfo.condition.name,
                                    cityName = state.weatherInfo.cityName
                                )
                            },
                            scrollState = scrollState
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SuccessWeatherLayout(
    weather: WeatherInfo,
    isFavorited: Boolean,
    onToggleFavorite: () -> Unit,
    aiResponse: String?,
    aiResponseLoading: Boolean,
    onAskQuestion: (String) -> Unit,
    scrollState: androidx.compose.foundation.ScrollState
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .testTag("dashboard_success_scroll"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Living Dynamic Header card
        WeatherHeader(
            cityName = weather.cityName,
            currentTemp = weather.currentTemp,
            highTemp = weather.highTemp,
            lowTemp = weather.lowTemp,
            condition = weather.condition,
            isFavorited = isFavorited,
            onToggleFavorite = onToggleFavorite
        )

        // Collapsible Severe Alerts Banners
        if (weather.alerts.isNotEmpty()) {
            SevereAlertsWidget(alerts = weather.alerts)
        }

        // Horizontal Hourly Forecast Strip
        HourlyForecastWidget(forecasts = weather.hourlyForecasts)

        // Interactive Radar Canvas Card
        RadarMapView(cityCondition = weather.condition)

        // Custom AI Commentary & Interactive Prompt card
        AiAssistantCard(
            aiBrief = weather.aiBrief,
            aiCommentary = weather.aiCommentary,
            currentTemp = weather.currentTemp,
            condition = weather.condition,
            cityName = weather.cityName,
            aiResponse = aiResponse,
            isLoadingResponse = aiResponseLoading,
            onAskQuestion = onAskQuestion
        )

        // 5-Day Outlook vertical layout
        DailyForecastWidget(forecasts = weather.dailyForecasts)

        // Meteorology Parameters Grid (Humidity, Wind, Pressure, UV)
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("weather_parameters_grid_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Sector Meteorology Data",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    ParameterItem(
                        label = "HUMIDITY",
                        value = "${weather.humidity}%",
                        supporting = "Dew Point: Moderate",
                        modifier = Modifier.weight(1f)
                    )
                    Divider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                        modifier = Modifier
                            .height(50.dp)
                            .width(1.dp)
                            .align(Alignment.CenterVertically)
                    )
                    ParameterItem(
                        label = "WIND VELOCITY",
                        value = "${weather.windSpeed} km/h",
                        supporting = "Air: ${weather.airQuality}",
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    ParameterItem(
                        label = "BAROMETRIC PRESSURE",
                        value = "${weather.pressure} hPa",
                        supporting = "Trend: Stable",
                        modifier = Modifier.weight(1f)
                    )
                    Divider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                        modifier = Modifier
                            .height(50.dp)
                            .width(1.dp)
                            .align(Alignment.CenterVertically)
                    )
                    ParameterItem(
                        label = "UV RADIATION",
                        value = "${weather.uvIndex} index",
                        supporting = if (weather.uvIndex > 5) "High Warning" else "Low Protection",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun ParameterItem(
    label: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            fontSize = 11.sp
        )
    }
}
