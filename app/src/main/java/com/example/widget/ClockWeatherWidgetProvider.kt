package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.ClockPreferencesRepository
import com.example.data.WeatherCodeMapper
import com.example.data.WeatherRepository
import com.example.ui.ClockViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ClockWeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ClockWeatherWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, ClockWeatherWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }

        private suspend fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefsRepo = ClockPreferencesRepository(context.applicationContext)
            val weatherRepo = WeatherRepository()
            val settings = prefsRepo.settingsFlow.first()
            val clockSnap = ClockViewModel.buildSnapshot(settings.is24Hour)

            var tempText = settings.cachedTempC?.let { t ->
                val sign = if (t > 0) "+" else ""
                "$sign${t}°C"
            } ?: "--°C"
            var condText = settings.cachedWeatherCode?.let {
                WeatherCodeMapper.describe(it).first
            } ?: "Об-ҳаво"

            weatherRepo.fetchCurrentWeather(
                cityName = settings.cityName,
                latitude = settings.latitude,
                longitude = settings.longitude
            ).onSuccess { weather ->
                val sign = if (weather.temperatureC > 0) "+" else ""
                tempText = "$sign${weather.temperatureC}°C"
                condText = weather.conditionLabel
                prefsRepo.saveCachedWeather(
                    tempC = weather.temperatureC,
                    weatherCode = weather.weatherCode,
                    isDay = weather.isDay
                )
            }

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_clock_weather)
                views.setTextViewText(R.id.widget_date, "${settings.cityName} • ${clockSnap.dateDisplay}")
                views.setTextViewText(R.id.widget_temp, tempText)
                views.setTextViewText(R.id.widget_condition, condText)
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
