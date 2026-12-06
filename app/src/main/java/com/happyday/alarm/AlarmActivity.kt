package com.happyday.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.happyday.alarm.alarm.AlarmForegroundService
import com.happyday.alarm.alarm.AlarmReceiver
import com.happyday.alarm.data.model.AppSettings
import com.happyday.alarm.ui.screens.WakeUpScreen
import com.happyday.alarm.ui.theme.HappyDayTheme

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenBehavior()

        val isTestAlarm = intent?.getBooleanExtra(AlarmReceiver.EXTRA_IS_TEST_ALARM, false) ?: false
        val app = application as HappyDayApplication

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsState(
                initial = AppSettings()
            )
            val cachedNews by app.newsCacheRepository.cachedNews.collectAsState()
            val isAlarmRinging by AlarmForegroundService.isAlarmRinging.collectAsState()
            val isTtsSpeaking by app.newsTtsManager.isSpeaking.collectAsState()

            var isReadingNewsMode by remember { mutableStateOf(false) }

            BackHandler(enabled = isAlarmRinging) {
                // Require explicit wake-up button tap while alarm is ringing.
            }

            // Return automatically to MainScreen if the 15-minute auto-timeout stopped the alarm.
            LaunchedEffect(isAlarmRinging, isReadingNewsMode, isTtsSpeaking) {
                if (!isAlarmRinging && !isReadingNewsMode && !isTtsSpeaking) {
                    navigateToMainAndFinish()
                }
            }

            HappyDayTheme(themeMode = settings.themeMode) {
                WakeUpScreen(
                    isAlarmRinging = isAlarmRinging,
                    isReadingNews = isReadingNewsMode,
                    isTtsSpeaking = isTtsSpeaking,
                    isTestAlarm = isTestAlarm,
                    cachedNews = cachedNews,
                    onImAwakeClick = {
                        AlarmForegroundService.stopAlarm(this)
                        navigateToMainAndFinish()
                    },
                    onGiveMeNewsClick = {
                        AlarmForegroundService.stopAlarm(this)
                        val news = cachedNews
                        if (news != null) {
                            app.newsTtsManager.speakNews(news)
                            val keyguardManager =
                                getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                            if (keyguardManager.isKeyguardLocked) {
                                isReadingNewsMode = true
                            } else {
                                navigateToMainAndFinish()
                            }
                        } else {
                            navigateToMainAndFinish()
                        }
                    },
                    onStopTtsClick = {
                        app.newsTtsManager.stop()
                    },
                    onCloseReadingScreen = {
                        navigateToMainAndFinish()
                    }
                )
            }
        }
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun navigateToMainAndFinish() {
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(mainIntent)
        finish()
    }
}
