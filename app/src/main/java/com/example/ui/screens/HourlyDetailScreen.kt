package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HourlyConditionType
import com.example.data.model.HourlyWeather
import com.example.data.model.WeatherInfo
import com.example.ui.components.AppCopyrightFooter
import com.example.ui.components.ConditionIcon
import com.example.ui.theme.LocalSheepWeatherPalette
import com.example.util.TemperatureFormatter
import com.example.util.TemperatureUnit
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HourlyDetailScreen(
    weatherInfo: WeatherInfo,
    isNight: Boolean,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSheepWeatherPalette.current
    var selectedCondition by remember { mutableStateOf(HourlyConditionType.TEMPERATURE) }

    val bgGradient = when {
        palette.isChristmas && isNight -> Brush.verticalGradient(
            listOf(Color(0xFF061510), Color(0xFF0E2B20), Color(0xFF133A2C))
        )
        palette.isChristmas && !isNight -> Brush.verticalGradient(
            listOf(Color(0xFFFDF6EE), Color(0xFFFAF0E4), Color(0xFFF5E6D3))
        )
        isNight -> Brush.verticalGradient(
            listOf(Color(0xFF070E20), Color(0xFF0F1A36), Color(0xFF132044))
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xFFEBF4FA), Color(0xFFE1EDF7), Color(0xFFD6E6F2))
        )
    }

    val cardBg = palette.cardBg
    val textColor = palette.textPrimary
    val subTextColor = palette.textSecondary

    // Calculate min/max for the current selected metric across up to 48 hours
    val hourlyList = weatherInfo.hourly.take(48)
    val hourSpan = if (hourlyList.isNotEmpty()) hourlyList.size else 48
    val firstIsoDatePrefix = hourlyList.firstOrNull()?.timeIso?.take(10)
    val values = hourlyList.map { getMetricValue(it, selectedCondition) }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val avgVal = if (values.isNotEmpty()) values.average() else 0.0
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = bgGradient)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Hourly Breakdown",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = textColor
                        )
                        Text(
                            text = "${weatherInfo.locationName} • Next $hourSpan Hours",
                            fontSize = 12.sp,
                            color = subTextColor
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )

            // Horizontal scrolling condition selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HourlyConditionType.values().forEach { condition ->
                    val isSelected = condition == selectedCondition
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCondition = condition },
                        label = {
                            Text(
                                text = condition.displayName,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = getConditionChipIcon(condition),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (palette.isChristmas) {
                                palette.primaryAccent
                            } else if (isNight) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            selectedLabelColor = if (isNight && !palette.isChristmas) Color(0xFF0C192E) else Color.White,
                            selectedLeadingIconColor = if (isNight && !palette.isChristmas) Color(0xFF0C192E) else Color.White,
                            containerColor = if (palette.isChristmas) palette.cardBg else if (isNight) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                            labelColor = if (palette.isChristmas) palette.textPrimary else if (isNight) Color(0xFFE2E8F0) else Color(0xFF334155),
                            iconColor = if (palette.isChristmas) palette.secondaryAccent else if (isNight) Color(0xFF94A3B8) else Color(0xFF64748B)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = if (isSelected) Color.Transparent else if (isNight) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f),
                            enabled = true,
                            selected = isSelected
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("chip_${condition.name}")
                    )
                }
            }

            // Summary metric card
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .border(
                        1.dp,
                        palette.cardBorder,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedCondition == HourlyConditionType.PRECIPITATION) {
                        val totalRainMm = hourlyList.sumOf { it.precipitationMm }
                        val maxRainMm = hourlyList.maxOfOrNull { it.precipitationMm } ?: 0.0
                        MetricStatItem(
                            label = "Max Chance",
                            value = "${formatVal(maxVal, selectedCondition, temperatureUnit)}%",
                            textColor = textColor,
                            subTextColor = subTextColor
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(if (isNight) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f))
                        )
                        MetricStatItem(
                            label = "${hourSpan}h Total",
                            value = "${"%.1f".format(totalRainMm)} mm",
                            textColor = textColor,
                            subTextColor = subTextColor
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(if (isNight) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f))
                        )
                        MetricStatItem(
                            label = "Peak Hour",
                            value = "${"%.1f".format(maxRainMm)} mm",
                            textColor = textColor,
                            subTextColor = subTextColor
                        )
                    } else {
                        MetricStatItem(
                            label = "Minimum",
                            value = "${formatVal(minVal, selectedCondition, temperatureUnit)} ${getUnitLabel(selectedCondition, temperatureUnit)}",
                            textColor = textColor,
                            subTextColor = subTextColor
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(if (isNight) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f))
                        )
                        MetricStatItem(
                            label = "Average",
                            value = "${formatVal(avgVal, selectedCondition, temperatureUnit)} ${getUnitLabel(selectedCondition, temperatureUnit)}",
                            textColor = textColor,
                            subTextColor = subTextColor
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(if (isNight) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f))
                        )
                        MetricStatItem(
                            label = "Maximum",
                            value = "${formatVal(maxVal, selectedCondition, temperatureUnit)} ${getUnitLabel(selectedCondition, temperatureUnit)}",
                            textColor = textColor,
                            subTextColor = subTextColor
                        )
                    }
                }
            }

            // Hourly List with values and relative bars
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(hourlyList) { index, hour ->
                    val metricValue = getMetricValue(hour, selectedCondition)
                    val progress = ((metricValue - minVal) / range).toFloat().coerceIn(0.08f, 1.0f)

                    val dayLabel = remember(hour.timeIso, firstIsoDatePrefix) {
                        resolveHourlyDayLabel(hour.timeIso, firstIsoDatePrefix)
                    }
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                palette.cardBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .testTag("hourly_item_$index")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Day, Hour & Condition
                            Column(modifier = Modifier.width(74.dp)) {
                                if (dayLabel != null) {
                                    Text(
                                        text = dayLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (dayLabel == "Today") {
                                            if (palette.isChristmas) palette.secondaryAccent else if (isNight) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                        } else {
                                            if (palette.isChristmas) palette.primaryAccent else subTextColor
                                        },
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = hour.displayHour,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = textColor
                                )
                                Text(
                                    text = if (hour.isDay) "Day" else "Night",
                                    fontSize = 11.sp,
                                    color = subTextColor
                                )
                            }

                            ConditionIcon(
                                weatherCode = hour.weatherCode,
                                isDay = hour.isDay,
                                size = 28.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            // Bar showing relative magnitude
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = hour.conditionDescription,
                                        fontSize = 12.sp,
                                        color = subTextColor,
                                        maxLines = 1
                                    )
                                    // Show Real Feel when Temperature is selected, or Rain mm when Rain is selected
                                    if (selectedCondition == HourlyConditionType.TEMPERATURE) {
                                        Text(
                                            text = "Feels ${TemperatureFormatter.format(hour.realFeel, temperatureUnit)}",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.goldAccent,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    } else if (selectedCondition == HourlyConditionType.PRECIPITATION) {
                                        Text(
                                            text = "${"%.1f".format(hour.precipitationMm)} mm",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (palette.isChristmas) palette.secondaryAccent else if (isNight) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Visual indicator bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (palette.isChristmas) palette.innerWellBg else if (isNight) Color(0xFF243356) else Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progress)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                brush = Brush.horizontalGradient(
                                                    colors = getConditionColors(selectedCondition, isNight)
                                                )
                                            )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Primary Metric Number Display
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${formatVal(metricValue, selectedCondition, temperatureUnit)}${getUnitLabel(selectedCondition, temperatureUnit)}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor
                                )
                                if (selectedCondition == HourlyConditionType.PRECIPITATION) {
                                    Text(
                                        text = "${"%.1f".format(hour.precipitationMm)} mm",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (palette.isChristmas) palette.secondaryAccent else if (isNight) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                    )
                                }
                            }
                        }
                    }
                }

                // Mandatory Copyright at the bottom of the screen
                item {
                    AppCopyrightFooter(isNight = isNight)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MetricStatItem(
    label: String,
    value: String,
    textColor: Color,
    subTextColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, color = subTextColor, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textColor)
    }
}

private fun getMetricValue(hourly: HourlyWeather, type: HourlyConditionType): Double {
    return when (type) {
        HourlyConditionType.TEMPERATURE -> hourly.temperature
        HourlyConditionType.PRECIPITATION -> hourly.precipitationProbability.toDouble()
        HourlyConditionType.WIND_SPEED -> hourly.windSpeed
        HourlyConditionType.HUMIDITY -> hourly.humidity.toDouble()
        HourlyConditionType.UV_INDEX -> hourly.uvIndex
        HourlyConditionType.CLOUD_COVER -> hourly.cloudCover.toDouble()
    }
}

private fun formatVal(value: Double, type: HourlyConditionType, tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS): String {
    return when (type) {
        HourlyConditionType.UV_INDEX -> "%.1f".format(value)
        HourlyConditionType.TEMPERATURE -> "${TemperatureFormatter.toDisplayInt(value, tempUnit)}"
        HourlyConditionType.WIND_SPEED -> "%.0f".format(value)
        else -> "${value.toInt()}"
    }
}

private fun getUnitLabel(type: HourlyConditionType, tempUnit: TemperatureUnit): String {
    return if (type == HourlyConditionType.TEMPERATURE) tempUnit.symbol else type.unit
}

private fun getConditionChipIcon(type: HourlyConditionType): ImageVector {
    return when (type) {
        HourlyConditionType.TEMPERATURE -> Icons.Default.Thermostat
        HourlyConditionType.PRECIPITATION -> Icons.Default.Grain
        HourlyConditionType.WIND_SPEED -> Icons.Default.Air
        HourlyConditionType.HUMIDITY -> Icons.Default.WaterDrop
        HourlyConditionType.UV_INDEX -> Icons.Default.WbSunny
        HourlyConditionType.CLOUD_COVER -> Icons.Default.Cloud
    }
}

private fun getConditionColors(type: HourlyConditionType, isNight: Boolean): List<Color> {
    return when (type) {
        HourlyConditionType.TEMPERATURE -> listOf(Color(0xFFFF9F1C), Color(0xFFFF4040))
        HourlyConditionType.PRECIPITATION -> listOf(Color(0xFF48CAE4), Color(0xFF0077B6))
        HourlyConditionType.WIND_SPEED -> listOf(Color(0xFF64DFDF), Color(0xFF48BFE3))
        HourlyConditionType.HUMIDITY -> listOf(Color(0xFF00B4D8), Color(0xFF0077B6))
        HourlyConditionType.UV_INDEX -> listOf(Color(0xFFFFD166), Color(0xFFEF476F))
        HourlyConditionType.CLOUD_COVER -> listOf(Color(0xFF90A4AE), Color(0xFF546E7A))
    }
}

internal fun resolveHourlyDayLabel(timeIso: String, firstIsoDatePrefix: String?): String? {
    if (timeIso.length < 10 || firstIsoDatePrefix.isNullOrBlank() || firstIsoDatePrefix.length < 10) {
        return null
    }
    val dateStr = timeIso.substring(0, 10)
    val baseStr = firstIsoDatePrefix.substring(0, 10)
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = sdf.parse(dateStr) ?: return null
        val base = sdf.parse(baseStr) ?: return null
        val diffDays = Math.round((date.time - base.time) / 86_400_000.0).toInt()
        when (diffDays) {
            0 -> "Today"
            1 -> "Tomorrow"
            else -> SimpleDateFormat("EEE", Locale.US).format(date)
        }
    } catch (_: Exception) {
        null
    }
}
