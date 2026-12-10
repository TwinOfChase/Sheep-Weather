package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocationEntity
import com.example.data.local.WeatherDatabase
import com.example.data.model.AppStyle
import com.example.data.model.LayersForecast
import com.example.data.model.LayersForecastCalculator
import com.example.data.model.MoonInfo
import com.example.data.model.WeatherInfo
import com.example.data.remote.AiWeatherOverview
import com.example.data.remote.GeminiWeatherService
import com.example.data.remote.GeocodingResult
import com.example.data.repository.WeatherRepository
import com.example.notifications.MorningWeatherNotificationManager
import com.example.util.AppIconManager
import com.example.util.AppUpdateManager
import com.example.util.LocationHelper
import com.example.util.TemperatureFormatter
import com.example.util.TemperatureUnit
import com.example.util.UpdateCheckResult
import com.example.widget.SheepWeatherWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WeatherScreen {
    object Main : WeatherScreen
    object HourlyDetail : WeatherScreen
}

enum class ThemeMode { AUTO, LIGHT, DARK }

data class WeatherUiState(
    val isLoading: Boolean = false,
    val weatherInfo: WeatherInfo? = null,
    val appStyle: AppStyle = AppStyle.CARTOON_SHEEP,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isAiEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val locations: List<LocationEntity> = emptyList(),
    val selectedLocation: LocationEntity? = null,
    val moonInfo: MoonInfo = WeatherRepository.calculateMoonPhase(),
    val isDataTrackingEnabled: Boolean = true,
    val isUseCurrentLocationEnabled: Boolean = false,
    val isMorningNotificationsEnabled: Boolean = true,
    val morningNotificationHour: Int = MorningWeatherNotificationManager.DEFAULT_MORNING_HOUR,
    val morningNotificationMinute: Int = MorningWeatherNotificationManager.DEFAULT_MORNING_MINUTE,
    val isChristmasThemeEnabled: Boolean = false,
    val isChristmasIconEnabled: Boolean = false,
    val isSearchingCity: Boolean = false,
    val citySearchResults: List<GeocodingResult> = emptyList(),
    val currentScreen: WeatherScreen = WeatherScreen.Main,
    val isSplashVisible: Boolean = true,
    val isInitialLoadCompleted: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val layersForecast: LayersForecast? = null,
    val aiOverview: AiWeatherOverview? = null,
    val isAiLoading: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val updateCheckResult: UpdateCheckResult? = null,
    val isProUpgradePromptVisible: Boolean = false,
    val isProUpgradeDismissed: Boolean = false,
    val isDownloadingPro: Boolean = false,
    val errorMessage: String? = null
) {
    val isNightEffective: Boolean
        get() = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.AUTO -> weatherInfo?.isNight ?: false
        }

    val isAutoThemeEnabled: Boolean
        get() = themeMode == ThemeMode.AUTO

    val isManualNight: Boolean
        get() = themeMode == ThemeMode.DARK
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val database = WeatherDatabase.getInstance(application)
    private val repository = WeatherRepository(database.weatherDao(), context = application)
    private val prefs = application.getSharedPreferences("sheep_weather_user_settings", Context.MODE_PRIVATE)
    private var searchJob: Job? = null

    private val _uiState = MutableStateFlow(
        WeatherUiState(
            isLoading = true,
            temperatureUnit = try {
                TemperatureUnit.valueOf(prefs.getString("temperature_unit", TemperatureUnit.CELSIUS.name) ?: TemperatureUnit.CELSIUS.name)
            } catch (_: Exception) { TemperatureUnit.CELSIUS },
            isAiEnabled = prefs.getBoolean("is_ai_enabled", true),
            themeMode = try {
                val savedMode = prefs.getString("theme_mode", null)
                if (savedMode != null) {
                    ThemeMode.valueOf(savedMode)
                } else if (!prefs.getBoolean("auto_theme_enabled", true)) {
                    if (prefs.getBoolean("manual_night_mode", false)) ThemeMode.DARK else ThemeMode.LIGHT
                } else {
                    ThemeMode.AUTO
                }
            } catch (_: Exception) { ThemeMode.AUTO },
            appStyle = try {
                AppStyle.valueOf(prefs.getString("app_style", AppStyle.CARTOON_SHEEP.name) ?: AppStyle.CARTOON_SHEEP.name)
            } catch (_: Exception) { AppStyle.CARTOON_SHEEP },
            isDataTrackingEnabled = prefs.getBoolean("data_tracking_enabled", true),
            isUseCurrentLocationEnabled = prefs.getBoolean("use_current_location_enabled", false),
            isMorningNotificationsEnabled = prefs.getBoolean(
                MorningWeatherNotificationManager.KEY_MORNING_NOTIFICATIONS_ENABLED,
                true
            ),
            morningNotificationHour = prefs.getInt(
                MorningWeatherNotificationManager.KEY_MORNING_HOUR,
                MorningWeatherNotificationManager.DEFAULT_MORNING_HOUR
            ),
            morningNotificationMinute = prefs.getInt(
                MorningWeatherNotificationManager.KEY_MORNING_MINUTE,
                MorningWeatherNotificationManager.DEFAULT_MORNING_MINUTE
            ),
            isChristmasThemeEnabled = prefs.getBoolean("christmas_theme_enabled", false),
            isChristmasIconEnabled = prefs.getBoolean("christmas_icon_enabled", false),
            isProUpgradeDismissed = prefs.getBoolean("pro_upgrade_prompt_dismissed", false),
            isProUpgradePromptVisible = !prefs.getBoolean("pro_upgrade_prompt_dismissed", false)
        )
    )
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        MorningWeatherNotificationManager.createNotificationChannel(application)
        if (_uiState.value.isMorningNotificationsEnabled) {
            MorningWeatherNotificationManager.scheduleMorningSummary(application)
        }
        viewModelScope.launch {
            repository.initializeDefaultLocationsIfNeeded()
            observeLocations()
        }
    }

    private fun observeLocations() {
        viewModelScope.launch {
            repository.allLocations.collect { locList ->
                val selected = locList.find { it.isSelected } ?: locList.firstOrNull()
                _uiState.update { it.copy(locations = locList, selectedLocation = selected) }
                if (selected != null) {
                    // Parallel fast path: if cached weather exists from previous session, hydrate immediately (<5ms)
                    val fastCache = repository.getCachedWeatherOnly(selected)
                    if (fastCache != null && _uiState.value.weatherInfo == null) {
                        val moon = WeatherRepository.calculateMoonPhase()
                        val layers = LayersForecastCalculator.calculate(fastCache.hourly, fastCache.current.temperature)
                        val isAi = _uiState.value.isAiEnabled
                        val initialAi = if (isAi) GeminiWeatherService.synthesizeLocalOverview(fastCache) else null
                        _uiState.update {
                            it.copy(
                                weatherInfo = fastCache,
                                isInitialLoadCompleted = true,
                                moonInfo = moon,
                                layersForecast = layers,
                                aiOverview = initialAi
                            )
                        }
                    }
                    loadWeatherForLocation(selected, forceRefresh = false)
                }
            }
        }
    }

    fun loadWeatherForLocation(location: LocationEntity, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val weather = repository.getWeatherForLocation(location, forceRefresh)
                val moon = WeatherRepository.calculateMoonPhase()
                val layers = LayersForecastCalculator.calculate(weather.hourly, weather.current.temperature)
                val isAi = _uiState.value.isAiEnabled
                val initialAi = if (isAi) GeminiWeatherService.synthesizeLocalOverview(weather) else null

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isInitialLoadCompleted = true,
                        weatherInfo = weather,
                        moonInfo = moon,
                        layersForecast = layers,
                        aiOverview = initialAi,
                        errorMessage = null
                    )
                }

                if (isAi) {
                    fetchGeminiOverview(weather)
                }

                SheepWeatherWidgetProvider.refreshAllWidgets(getApplication())
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isInitialLoadCompleted = true,
                        errorMessage = e.localizedMessage ?: "Failed to load weather"
                    )
                }
            }
        }
    }

    private fun fetchGeminiOverview(weather: WeatherInfo) {
        if (!_uiState.value.isAiEnabled) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAiLoading = true) }
            try {
                val overview = GeminiWeatherService.generateOverview(weather)
                _uiState.update { it.copy(aiOverview = overview, isAiLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isAiLoading = false) }
            }
        }
    }

    fun refreshAiOverview() {
        if (!_uiState.value.isAiEnabled) return
        val weather = _uiState.value.weatherInfo ?: return
        fetchGeminiOverview(weather)
    }

    fun selectLocation(locationId: Long) {
        viewModelScope.launch {
            repository.selectLocation(locationId)
            SheepWeatherWidgetProvider.refreshAllWidgets(getApplication())
        }
    }

    fun addLocation(name: String, country: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            repository.addLocation(name, country, lat, lon)
        }
    }

    fun addLocationByName(cityName: String, country: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isSearchingCity = false, citySearchResults = emptyList()) }
            try {
                repository.addLocationByName(cityName, country)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to add location: ${e.localizedMessage}") }
            }
        }
    }

    fun searchCity(query: String) {
        searchJob?.cancel()
        val q = query.trim()
        if (q.length < 2) {
            _uiState.update { it.copy(isSearchingCity = false, citySearchResults = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingCity = true) }
            val results = repository.searchCity(q)
            _uiState.update { it.copy(isSearchingCity = false, citySearchResults = results) }
        }
    }

    fun clearCitySearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(isSearchingCity = false, citySearchResults = emptyList()) }
    }

    fun toggleUseCurrentLocation(enabled: Boolean, context: Context = getApplication()) {
        prefs.edit().putBoolean("use_current_location_enabled", enabled).apply()
        _uiState.update { it.copy(isUseCurrentLocationEnabled = enabled) }
        if (enabled) {
            fetchDeviceLocation(context)
        }
    }

    fun fetchDeviceLocation(context: Context = getApplication()) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val loc = LocationHelper.getDeviceLocation(context)
                if (loc != null) {
                    repository.addCurrentDeviceLocation(
                        lat = loc.latitude,
                        lon = loc.longitude,
                        customName = "Current Location"
                    )
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun deleteLocation(location: LocationEntity) {
        viewModelScope.launch {
            repository.deleteLocation(location)
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        prefs.edit().putString("temperature_unit", unit.name).apply()
        _uiState.update { it.copy(temperatureUnit = unit) }
        SheepWeatherWidgetProvider.refreshAllWidgets(getApplication())
    }

    fun setAiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("is_ai_enabled", enabled).apply()
        _uiState.update { state ->
            val newOverview = if (enabled && state.weatherInfo != null) {
                GeminiWeatherService.synthesizeLocalOverview(state.weatherInfo)
            } else null
            state.copy(isAiEnabled = enabled, aiOverview = newOverview)
        }
        if (enabled && _uiState.value.weatherInfo != null) {
            fetchGeminiOverview(_uiState.value.weatherInfo!!)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setAppStyle(style: AppStyle) {
        prefs.edit().putString("app_style", style.name).apply()
        _uiState.update { it.copy(appStyle = style) }
    }

    fun toggleDataTracking(enabled: Boolean) {
        prefs.edit().putBoolean("data_tracking_enabled", enabled).apply()
        _uiState.update { it.copy(isDataTrackingEnabled = enabled) }
    }

    fun setMorningNotificationsEnabled(enabled: Boolean) {
        MorningWeatherNotificationManager.setEnabled(getApplication(), enabled)
        _uiState.update { it.copy(isMorningNotificationsEnabled = enabled) }
    }

    fun setMorningNotificationTime(hour: Int, minute: Int) {
        MorningWeatherNotificationManager.setMorningTime(getApplication(), hour, minute)
        _uiState.update {
            it.copy(
                morningNotificationHour = hour.coerceIn(0, 23),
                morningNotificationMinute = minute.coerceIn(0, 59)
            )
        }
    }

    fun setChristmasThemeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("christmas_theme_enabled", enabled).apply()
        _uiState.update { it.copy(isChristmasThemeEnabled = enabled) }
    }

    fun setChristmasIconEnabled(enabled: Boolean): Boolean {
        prefs.edit().putBoolean("christmas_icon_enabled", enabled).apply()
        val applied = AppIconManager.setChristmasIconEnabled(getApplication(), enabled)
        _uiState.update { it.copy(isChristmasIconEnabled = enabled) }
        return applied
    }

    fun previewMorningSummaryNotification(onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val posted = MorningWeatherNotificationManager.showMorningSummaryNotification(
                context = getApplication(),
                weatherOverride = _uiState.value.weatherInfo
            )
            onResult(posted)
        }
    }

    fun checkForUpdates(customRepo: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdates = true, updateCheckResult = null) }
            val result = AppUpdateManager.checkForUpdates(customRepo)
            _uiState.update { it.copy(isCheckingUpdates = false, updateCheckResult = result) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(updateCheckResult = null, isCheckingUpdates = false) }
    }

    fun openProUpgradeDialog() {
        _uiState.update { it.copy(isProUpgradePromptVisible = true, isSettingsOpen = false) }
    }

    fun dismissProUpgradeDialog(rememberChoice: Boolean = true) {
        if (rememberChoice) {
            prefs.edit().putBoolean("pro_upgrade_prompt_dismissed", true).apply()
        }
        _uiState.update {
            it.copy(
                isProUpgradePromptVisible = false,
                isProUpgradeDismissed = if (rememberChoice) true else it.isProUpgradeDismissed
            )
        }
    }

    fun downloadProUpgrade(context: Context = getApplication()) {
        if (_uiState.value.isDownloadingPro) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingPro = true) }
            try {
                AppUpdateManager.startProUpgradeDownload(context)
                prefs.edit().putBoolean("pro_upgrade_prompt_dismissed", true).apply()
                _uiState.update {
                    it.copy(
                        isDownloadingPro = false,
                        isProUpgradePromptVisible = false,
                        isProUpgradeDismissed = true
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isDownloadingPro = false) }
            }
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(isSplashVisible = false) }
    }

    fun navigateToHourlyDetail() {
        _uiState.update { it.copy(currentScreen = WeatherScreen.HourlyDetail) }
    }

    fun navigateBackToMain() {
        _uiState.update { it.copy(currentScreen = WeatherScreen.Main) }
    }

    fun refreshWeather() {
        uiState.value.selectedLocation?.let {
            loadWeatherForLocation(it, forceRefresh = true)
        }
    }
}
