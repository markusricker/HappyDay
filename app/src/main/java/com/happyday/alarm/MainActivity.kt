package com.happyday.alarm

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.happyday.alarm.data.local.AlarmSoundFile
import com.happyday.alarm.data.model.AppSettings
import com.happyday.alarm.data.remote.NewsFetchResult
import com.happyday.alarm.ui.components.SemanticTone
import com.happyday.alarm.ui.screens.MainScreen
import com.happyday.alarm.ui.screens.SettingsScreen
import com.happyday.alarm.ui.theme.HappyDayTheme
import kotlinx.coroutines.launch

private enum class AppRoute {
    MAIN,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as HappyDayApplication

        setContent {
            val scope = rememberCoroutineScope()
            val settings by app.settingsRepository.settingsFlow.collectAsState(
                initial = AppSettings()
            )
            val cachedNews by app.newsCacheRepository.cachedNews.collectAsState()
            val isTtsSpeaking by app.newsTtsManager.isSpeaking.collectAsState()

            var currentRoute by remember { mutableStateOf(AppRoute.MAIN) }
            var isFetching by remember { mutableStateOf(false) }
            var fetchError by remember { mutableStateOf<String?>(null) }

            var mp3Files by remember {
                mutableStateOf<List<AlarmSoundFile>>(app.alarmSoundRepository.listMp3Files())
            }
            var soundFeedback by remember {
                mutableStateOf<Pair<String, SemanticTone>?>(null)
            }

            var hasNotificationPermission by remember {
                mutableStateOf(checkNotificationPermission())
            }
            var canScheduleExact by remember {
                mutableStateOf(app.alarmScheduler.canScheduleExactAlarms())
            }
            var canUseFullScreenIntent by remember {
                mutableStateOf(checkFullScreenIntentPermission())
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasNotificationPermission = granted
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        hasNotificationPermission = checkNotificationPermission()
                        canScheduleExact = app.alarmScheduler.canScheduleExactAlarms()
                        canUseFullScreenIntent = checkFullScreenIntentPermission()
                        mp3Files = app.alarmSoundRepository.listMp3Files()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(Unit) {
                app.alarmScheduler.syncAlarmWithSettings()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !hasNotificationPermission
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            HappyDayTheme(themeMode = settings.themeMode) {
                when (currentRoute) {
                    AppRoute.MAIN -> {
                        MainScreen(
                            settings = settings,
                            cachedNews = cachedNews,
                            isFetching = isFetching,
                            fetchError = fetchError,
                            isTtsSpeaking = isTtsSpeaking,
                            showNotificationPermissionBanner = !hasNotificationPermission,
                            showExactAlarmBanner = !canScheduleExact,
                            showFullScreenIntentBanner = !canUseFullScreenIntent,
                            onToggleAlarm = { enabled ->
                                scope.launch {
                                    app.settingsRepository.setAlarmEnabled(enabled)
                                    val latest = app.settingsRepository.getCurrentSettings()
                                    if (enabled) {
                                        app.alarmScheduler.scheduleDailyAlarm(
                                            latest.alarmHour,
                                            latest.alarmMinute
                                        )
                                    } else {
                                        app.alarmScheduler.cancelDailyAlarm()
                                    }
                                }
                            },
                            onFetchNewsClick = {
                                if (!isFetching) {
                                    scope.launch {
                                        isFetching = true
                                        fetchError = null
                                        val currentSettings =
                                            app.settingsRepository.getCurrentSettings()
                                        when (
                                            val result = app.gitHubNewsFetcher.fetchNews(
                                                currentSettings.githubJsonUrl
                                            )
                                        ) {
                                            is NewsFetchResult.Success -> {
                                                app.newsCacheRepository.saveValidNews(
                                                    result.rawJson,
                                                    result.payload
                                                )
                                                fetchError = null
                                            }
                                            is NewsFetchResult.Failure -> {
                                                fetchError = result.message
                                            }
                                        }
                                        isFetching = false
                                    }
                                }
                            },
                            onOpenSettings = {
                                soundFeedback = null
                                mp3Files = app.alarmSoundRepository.listMp3Files()
                                currentRoute = AppRoute.SETTINGS
                            },
                            onStopTts = {
                                app.newsTtsManager.stop()
                            },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            },
                            onRequestExactAlarmPermission = {
                                openExactAlarmSettings()
                            },
                            onRequestFullScreenIntentPermission = {
                                openFullScreenIntentSettings()
                            }
                        )
                    }

                    AppRoute.SETTINGS -> {
                        BackHandler {
                            currentRoute = AppRoute.MAIN
                        }
                        SettingsScreen(
                            settings = settings,
                            mp3Files = mp3Files,
                            soundFeedback = soundFeedback,
                            onBack = { currentRoute = AppRoute.MAIN },
                            onSelectTheme = { mode ->
                                scope.launch {
                                    app.settingsRepository.setThemeMode(mode)
                                }
                            },
                            onSelectAlarmTime = { hour, minute ->
                                scope.launch {
                                    app.settingsRepository.setAlarmTime(hour, minute)
                                    val latest = app.settingsRepository.getCurrentSettings()
                                    if (latest.alarmEnabled) {
                                        app.alarmScheduler.scheduleDailyAlarm(
                                            latest.alarmHour,
                                            latest.alarmMinute
                                        )
                                    }
                                }
                            },
                            onSelectAlarmFile = { fileName ->
                                scope.launch {
                                    app.settingsRepository.setSelectedAlarmFile(fileName)
                                }
                            },
                            onImportMp3Uri = { uri ->
                                scope.launch {
                                    val importResult = app.alarmSoundRepository.importMp3FromUri(uri)
                                    importResult.onSuccess { importedFileName ->
                                        mp3Files = app.alarmSoundRepository.listMp3Files()
                                        app.settingsRepository.setSelectedAlarmFile(importedFileName)
                                        soundFeedback = "Imported and selected $importedFileName" to
                                            SemanticTone.SUCCESS
                                    }.onFailure { error ->
                                        soundFeedback =
                                            (error.message ?: "Failed to import MP3") to
                                            SemanticTone.ERROR
                                    }
                                }
                            },
                            onDeleteMp3File = { fileName ->
                                scope.launch {
                                    val deleted = app.alarmSoundRepository.deleteMp3File(fileName)
                                    if (deleted) {
                                        mp3Files = app.alarmSoundRepository.listMp3Files()
                                        if (settings.selectedAlarmFileName == fileName) {
                                            app.settingsRepository.setSelectedAlarmFile(null)
                                        }
                                        soundFeedback = "Removed $fileName" to SemanticTone.WARNING
                                    }
                                }
                            },
                            onMaxVolumeChange = { volume ->
                                scope.launch {
                                    app.settingsRepository.setMaxVolumePercent(volume)
                                }
                            },
                            onSaveGitHubUrl = { newUrl ->
                                scope.launch {
                                    app.settingsRepository.setGitHubJsonUrl(newUrl)
                                }
                            },
                            onTriggerTestAlarm = {
                                app.alarmScheduler.scheduleTestAlarmIn3Seconds()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun checkFullScreenIntentPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else {
            true
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
        }
    }

    private fun openFullScreenIntentSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
        }
    }
}
