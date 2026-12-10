package com.example

import com.example.data.local.LocationEntity
import com.example.data.local.WeatherCacheEntity
import com.example.data.local.WeatherDao
import com.example.data.model.CurrentWeather
import com.example.data.model.DailyWeather
import com.example.data.model.WeatherInfo
import com.example.data.remote.CurrentUnitsDto
import com.example.data.remote.DailyDto
import com.example.data.remote.HourlyDto
import com.example.data.remote.OpenMeteoResponse
import com.example.data.remote.WeatherApiService
import com.example.data.repository.WeatherRepository
import com.example.notifications.MorningWeatherNotificationManager
import com.example.ui.WeatherUiState
import com.example.ui.screens.resolveHourlyDayLabel
import com.example.ui.theme.CandlelightGold
import com.example.ui.theme.ChristmasPineNightCanvas
import com.example.ui.theme.ChristmasWarmCreamCanvas
import com.example.ui.theme.DeepPineGreen
import com.example.ui.theme.DeepPineMint
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.PohutukawaCrimson
import com.example.ui.theme.PohutukawaCrimsonGlow
import com.example.ui.theme.WarmHolidayGold
import com.example.ui.theme.resolveSheepWeatherPalette
import com.example.util.AppUpdateManager
import com.example.util.TemperatureUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun morningNotifications_enabledByDefault() {
    val defaultState = WeatherUiState()
    assertTrue(defaultState.isMorningNotificationsEnabled)
    assertEquals(7, defaultState.morningNotificationHour)
    assertEquals(30, defaultState.morningNotificationMinute)
  }

  @Test
  fun morningSummaryContent_includesTempConditionHighAndLow() {
    val sampleWeather = WeatherInfo(
      locationName = "Wellington",
      country = "New Zealand",
      latitude = -41.2865,
      longitude = 174.7762,
      current = CurrentWeather(
        time = "2026-09-21T07:30",
        temperature = 14.0,
        realFeel = 12.5,
        weatherCode = 2,
        conditionDescription = "Partly Cloudy",
        isDay = true,
        humidity = 72,
        windSpeed = 24.0,
        uvIndex = 3.0,
        cloudCover = 40
      ),
      hourly = emptyList(),
      daily = listOf(
        DailyWeather(
          dateIso = "2026-09-21",
          dayOfWeek = "Today",
          formattedDate = "Sep 21",
          weatherCode = 2,
          conditionDescription = "Partly Cloudy",
          tempMax = 18.0,
          tempMin = 9.0,
          realFeelMax = 17.0,
          realFeelMin = 7.5,
          precipitationProbability = 15,
          sunrise = "6:12 AM",
          sunset = "6:20 PM"
        )
      ),
      isNight = false,
      lastUpdatedMillis = 1_000_000L
    )

    val celsiusSummary = MorningWeatherNotificationManager.buildSummaryContent(sampleWeather, TemperatureUnit.CELSIUS)
    assertTrue(celsiusSummary.title.contains("14°C"))
    assertTrue(celsiusSummary.title.contains("Partly Cloudy"))
    assertTrue(celsiusSummary.shortText.contains("18°C"))
    assertTrue(celsiusSummary.shortText.contains("9°C"))
    assertTrue(celsiusSummary.bigText.contains("14°C"))
    assertTrue(celsiusSummary.bigText.contains("Partly Cloudy"))
    assertTrue(celsiusSummary.bigText.contains("18°C"))
    assertTrue(celsiusSummary.bigText.contains("9°C"))

    val fahrenheitSummary = MorningWeatherNotificationManager.buildSummaryContent(sampleWeather, TemperatureUnit.FAHRENHEIT)
    assertTrue(fahrenheitSummary.title.contains("57°F"))
    assertTrue(fahrenheitSummary.shortText.contains("64°F"))
    assertTrue(fahrenheitSummary.shortText.contains("48°F"))
  }

  @Test
  fun morningTriggerTime_schedulesNextOccurrenceCleanly() {
    val morningBefore = Calendar.getInstance().apply {
      set(2026, Calendar.SEPTEMBER, 21, 6, 45, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val sameDayTrigger = MorningWeatherNotificationManager.calculateNextTriggerMillis(
      hourOfDay = 7,
      minute = 30,
      nowMillis = morningBefore.timeInMillis
    )
    val sameDayCal = Calendar.getInstance().apply { timeInMillis = sameDayTrigger }
    assertEquals(21, sameDayCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(7, sameDayCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(30, sameDayCal.get(Calendar.MINUTE))

    val morningAfter = Calendar.getInstance().apply {
      set(2026, Calendar.SEPTEMBER, 21, 8, 15, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val nextDayTrigger = MorningWeatherNotificationManager.calculateNextTriggerMillis(
      hourOfDay = 7,
      minute = 30,
      nowMillis = morningAfter.timeInMillis
    )
    val nextDayCal = Calendar.getInstance().apply { timeInMillis = nextDayTrigger }
    assertEquals(22, nextDayCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(7, nextDayCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(30, nextDayCal.get(Calendar.MINUTE))
  }

  @Test
  fun christmasSeasonalTheme_disabledByDefault() {
    val defaultState = WeatherUiState()
    assertFalse(defaultState.isChristmasThemeEnabled)
    assertFalse(defaultState.isChristmasIconEnabled)
  }

  @Test
  fun christmasPalette_resolvesPohutukawaPineGoldDistinctly() {
    val standardDay = resolveSheepWeatherPalette(isNight = false, isChristmasEnabled = false)
    assertFalse(standardDay.isChristmas)
    assertEquals(LightCanvas, standardDay.canvasBg)

    val christmasDay = resolveSheepWeatherPalette(isNight = false, isChristmasEnabled = true)
    assertTrue(christmasDay.isChristmas)
    assertFalse(christmasDay.isNight)
    assertEquals(ChristmasWarmCreamCanvas, christmasDay.canvasBg)
    assertEquals(PohutukawaCrimson, christmasDay.primaryAccent)
    assertEquals(DeepPineGreen, christmasDay.secondaryAccent)
    assertEquals(WarmHolidayGold, christmasDay.goldAccent)

    val christmasNight = resolveSheepWeatherPalette(isNight = true, isChristmasEnabled = true)
    assertTrue(christmasNight.isChristmas)
    assertTrue(christmasNight.isNight)
    assertEquals(ChristmasPineNightCanvas, christmasNight.canvasBg)
    assertEquals(PohutukawaCrimsonGlow, christmasNight.primaryAccent)
    assertEquals(DeepPineMint, christmasNight.secondaryAccent)
    assertEquals(CandlelightGold, christmasNight.goldAccent)
  }

  @Test
  fun hourlyDayLabel_resolvesTodayTomorrowAndDayAfter() {
    assertEquals("Today", resolveHourlyDayLabel("2026-11-22T14:00", "2026-11-22"))
    assertEquals("Tomorrow", resolveHourlyDayLabel("2026-11-23T09:00", "2026-11-22"))
    assertEquals("Tue", resolveHourlyDayLabel("2026-11-24T11:00", "2026-11-22"))
    assertNull(resolveHourlyDayLabel("T14:00", "2026-11-22"))
  }

  @Test
  fun repository_parses48HoursFromOpenMeteo7DayPayload() = runBlocking {
    val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:00", Locale.US)
    val baseCal = Calendar.getInstance()
    baseCal.set(Calendar.MINUTE, 0)
    baseCal.set(Calendar.SECOND, 0)
    baseCal.set(Calendar.MILLISECOND, 0)
    baseCal.add(Calendar.HOUR_OF_DAY, -baseCal.get(Calendar.HOUR_OF_DAY))

    val times = (0 until 168).map { offset ->
      val cal = (baseCal.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, offset) }
      isoFormatter.format(cal.time)
    }
    var capturedForecastDays = -1
    val fakeApi = object : WeatherApiService {
      override suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        current: String,
        hourly: String,
        daily: String,
        forecastDays: Int,
        timezone: String
      ): OpenMeteoResponse {
        capturedForecastDays = forecastDays
        return OpenMeteoResponse(
          latitude = latitude,
          longitude = longitude,
          timezone = "Pacific/Auckland",
          current = CurrentUnitsDto(
            time = times.first(),
            temperature2m = 17.5,
            relativeHumidity2m = 64,
            apparentTemperature = 16.5,
            isDay = 1,
            precipitation = 0.0,
            weatherCode = 1,
            windSpeed10m = 14.0
          ),
          hourly = HourlyDto(
            time = times,
            temperature2m = List(168) { 15.0 + (it % 8) },
            relativeHumidity2m = List(168) { 60 },
            apparentTemperature = List(168) { 14.0 + (it % 8) },
            precipitationProbability = List(168) { 10 },
            precipitation = List(168) { 0.0 },
            weatherCode = List(168) { 1 },
            windSpeed10m = List(168) { 12.0 },
            uvIndex = List(168) { 3.0 },
            cloudCover = List(168) { 25 }
          ),
          daily = DailyDto(
            time = List(7) { "2026-11-${22 + it}" },
            weatherCode = List(7) { 1 },
            temperature2mMax = List(7) { 21.0 },
            temperature2mMin = List(7) { 12.0 },
            apparentTemperatureMax = List(7) { 20.0 },
            apparentTemperatureMin = List(7) { 11.0 },
            precipitationProbabilityMax = List(7) { 15 },
            precipitationSum = List(7) { 0.0 },
            sunrise = List(7) { "2026-11-22T06:00" },
            sunset = List(7) { "2026-11-22T20:15" }
          )
        )
      }
    }
    val fakeDao = InMemoryWeatherDao()
    val repo = WeatherRepository(weatherDao = fakeDao, apiService = fakeApi)
    val loc = LocationEntity(id = 1, name = "Wellington", country = "New Zealand", latitude = -41.29, longitude = 174.78)

    val info = repo.getWeatherForLocation(loc, forceRefresh = true)
    assertEquals(7, capturedForecastDays)
    assertEquals(48, info.hourly.size)
    assertEquals("Now", info.hourly.first().displayHour)
    assertEquals(48, info.hourly.map { it.timeIso }.distinct().size)
  }

  @Test
  fun repository_offlineFallbackProvides48UniqueHours() = runBlocking {
    val failingApi = object : WeatherApiService {
      override suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        current: String,
        hourly: String,
        daily: String,
        forecastDays: Int,
        timezone: String
      ): OpenMeteoResponse {
        throw RuntimeException("Offline")
      }
    }
    val repo = WeatherRepository(weatherDao = InMemoryWeatherDao(), apiService = failingApi)
    val loc = LocationEntity(id = 2, name = "Auckland", country = "New Zealand", latitude = -36.85, longitude = 174.76)

    val info = repo.getWeatherForLocation(loc, forceRefresh = true)
    assertEquals(48, info.hourly.size)
    assertEquals(48, info.hourly.map { it.timeIso }.distinct().size)
    assertEquals("Now", info.hourly.first().displayHour)
  }

  @Test
  fun proUpgradeTarget_pointsToProReleaseAndKeepsBuildVersionUnchanged() {
    assertEquals("TwinOfChase/Sheep-Weather-Pro", AppUpdateManager.PRO_GITHUB_REPO)
    assertEquals("V.1.0.0", AppUpdateManager.PRO_RELEASE_TAG)
    assertEquals(
      "https://github.com/TwinOfChase/Sheep-Weather-Pro/releases/tag/V.1.0.0",
      AppUpdateManager.PRO_RELEASE_PAGE_URL
    )
    assertEquals("1.0.0", AppUpdateManager.sanitizeVersion(AppUpdateManager.PRO_RELEASE_TAG))
    assertEquals("2.7.3", AppUpdateManager.getCurrentVersion())

    val defaultState = WeatherUiState()
    assertFalse(defaultState.isDownloadingPro)
    assertFalse(defaultState.isProUpgradeDismissed)
  }
}

private class InMemoryWeatherDao : WeatherDao {
  private val caches = mutableMapOf<String, WeatherCacheEntity>()
  override fun getAllLocations(): Flow<List<LocationEntity>> = flowOf(emptyList())
  override suspend fun getAllLocationsList(): List<LocationEntity> = emptyList()
  override suspend fun getSelectedLocation(): LocationEntity? = null
  override suspend fun getLocationById(id: Long): LocationEntity? = null
  override suspend fun insertLocation(location: LocationEntity): Long = 1L
  override suspend fun insertLocations(locations: List<LocationEntity>) {}
  override suspend fun updateLocation(location: LocationEntity) {}
  override suspend fun clearSelectedLocation() {}
  override suspend fun setSelectedLocation(id: Long) {}
  override suspend fun deleteLocation(location: LocationEntity) {}
  override suspend fun getLocationCount(): Int = 0
  override suspend fun getCachedWeather(key: String): WeatherCacheEntity? = caches[key]
  override suspend fun insertCache(cache: WeatherCacheEntity) { caches[cache.locationKey] = cache }
  override suspend fun clearCache(key: String) { caches.remove(key) }
}
