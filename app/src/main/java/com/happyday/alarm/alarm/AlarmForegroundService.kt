package com.happyday.alarm.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.happyday.alarm.AlarmActivity
import com.happyday.alarm.HappyDayApplication
import com.happyday.alarm.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var volumeRampJob: Job? = null
    private var autoTimeoutJob: Job? = null

    private var audioManager: AudioManager? = null
    private var originalAlarmVolume: Int? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopAlarmAndService()
                return START_NOT_STICKY
            }
            ACTION_START_ALARM, null -> {
                if (_isAlarmRinging.value) {
                    return START_STICKY
                }
                val isTestAlarm = intent?.getBooleanExtra(
                    AlarmReceiver.EXTRA_IS_TEST_ALARM,
                    false
                ) ?: false
                startAlarmExperience(isTestAlarm)
            }
        }
        return START_STICKY
    }

    private fun startAlarmExperience(isTestAlarm: Boolean) {
        _isAlarmRinging.value = true

        val notification = buildAlarmNotification(isTestAlarm)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        acquireWakeLock()
        launchAlarmActivity(isTestAlarm)

        serviceScope.launch {
            val app = applicationContext as HappyDayApplication
            val settings = app.settingsRepository.getCurrentSettings()
            val customMp3 = app.alarmSoundRepository.resolvePlayableMp3(
                settings.selectedAlarmFileName
            )
            startAlarmAudioWithRamp(
                mp3File = customMp3,
                maxVolumePercent = settings.maxVolumePercent
            )
            startAutoTimeoutTimer()
        }
    }

    private fun buildAlarmNotification(isTestAlarm: Boolean): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmReceiver.EXTRA_IS_TEST_ALARM, isTestAlarm)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            3001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmForegroundService::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            3002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTestAlarm) {
            "HappyDay Test Alarm"
        } else {
            "Good Morning — HappyDay"
        }

        return NotificationCompat.Builder(this, HappyDayApplication.ALARM_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText("Tap to open wake-up controls")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "I'm awake", stopPendingIntent)
            .build()
    }

    private fun launchAlarmActivity(isTestAlarm: Boolean) {
        try {
            val activityIntent = Intent(this, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(AlarmReceiver.EXTRA_IS_TEST_ALARM, isTestAlarm)
            }
            startActivity(activityIntent)
        } catch (_: Exception) {
            // Full-screen notification intent serves as the fallback on restricted OEMs.
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "HappyDay:AlarmServiceWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(AUTO_TIMEOUT_MILLIS + 60_000L)
        }
    }

    private fun startAlarmAudioWithRamp(mp3File: File?, maxVolumePercent: Float) {
        val manager = audioManager ?: return
        val clampedCeiling = maxVolumePercent.coerceIn(0.10f, 1.0f)

        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(alarmAttributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .build()
        audioFocusRequest = focusReq
        manager.requestAudioFocus(focusReq)

        try {
            val currentVol = manager.getStreamVolume(AudioManager.STREAM_ALARM)
            val maxStreamVol = manager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            originalAlarmVolume = currentVol
            val targetStreamVol = (maxStreamVol * clampedCeiling)
                .roundToInt()
                .coerceIn(1, maxStreamVol)
            manager.setStreamVolume(AudioManager.STREAM_ALARM, targetStreamVol, 0)
        } catch (_: SecurityException) {
            originalAlarmVolume = null
        }

        val player = createPreparedMediaPlayer(mp3File, alarmAttributes)
            ?: createPreparedFallbackRingtonePlayer(alarmAttributes)

        if (player == null) {
            return
        }

        mediaPlayer = player
        player.setVolume(INITIAL_RAMP_VOLUME, INITIAL_RAMP_VOLUME)
        player.start()

        volumeRampJob?.cancel()
        volumeRampJob = serviceScope.launch {
            val steps = (VOLUME_RAMP_DURATION_MILLIS / RAMP_STEP_MILLIS).toInt().coerceAtLeast(1)
            for (step in 1..steps) {
                if (!isActive || !_isAlarmRinging.value) break
                delay(RAMP_STEP_MILLIS)
                val progress = step.toFloat() / steps.toFloat()
                val eased = INITIAL_RAMP_VOLUME +
                    (1.0f - INITIAL_RAMP_VOLUME) * (progress * progress)
                val safeVol = eased.coerceIn(INITIAL_RAMP_VOLUME, 1.0f)
                try {
                    mediaPlayer?.setVolume(safeVol, safeVol)
                } catch (_: IllegalStateException) {
                    break
                }
            }
        }
    }

    private fun createPreparedMediaPlayer(
        mp3File: File?,
        alarmAttributes: AudioAttributes
    ): MediaPlayer? {
        if (mp3File == null || !mp3File.exists() || mp3File.length() == 0L) {
            return null
        }
        return try {
            MediaPlayer().apply {
                setAudioAttributes(alarmAttributes)
                setDataSource(mp3File.absolutePath)
                isLooping = true
                prepare()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun createPreparedFallbackRingtonePlayer(
        alarmAttributes: AudioAttributes
    ): MediaPlayer? {
        val candidateUris: List<Uri?> = listOf(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )

        for (uri in candidateUris) {
            if (uri == null) continue
            try {
                return MediaPlayer().apply {
                    setAudioAttributes(alarmAttributes)
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                }
            } catch (_: Exception) {
                // Try next fallback URI
            }
        }
        return null
    }

    private fun startAutoTimeoutTimer() {
        autoTimeoutJob?.cancel()
        autoTimeoutJob = serviceScope.launch {
            delay(AUTO_TIMEOUT_MILLIS)
            stopAlarmAndService()
        }
    }

    private fun stopAlarmAndService() {
        _isAlarmRinging.value = false
        volumeRampJob?.cancel()
        autoTimeoutJob?.cancel()

        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.reset()
                player.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }

        restoreOriginalAlarmVolume()

        audioFocusRequest?.let { req ->
            audioManager?.abandonAudioFocusRequest(req)
        }
        audioFocusRequest = null

        try {
            wakeLock?.let { lock ->
                if (lock.isHeld) {
                    lock.release()
                }
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun restoreOriginalAlarmVolume() {
        val previous = originalAlarmVolume ?: return
        originalAlarmVolume = null
        try {
            audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, previous, 0)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        if (_isAlarmRinging.value) {
            _isAlarmRinging.value = false
        }
        volumeRampJob?.cancel()
        autoTimeoutJob?.cancel()
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        restoreOriginalAlarmVolume()
        audioFocusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.happyday.alarm.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.happyday.alarm.ACTION_STOP_ALARM"

        private const val NOTIFICATION_ID = 4001
        private const val AUTO_TIMEOUT_MILLIS = 15L * 60L * 1000L
        private const val VOLUME_RAMP_DURATION_MILLIS = 45_000L
        private const val RAMP_STEP_MILLIS = 100L
        private const val INITIAL_RAMP_VOLUME = 0.05f

        private val _isAlarmRinging = MutableStateFlow(false)
        val isAlarmRinging: StateFlow<Boolean> = _isAlarmRinging.asStateFlow()

        fun stopAlarm(context: Context) {
            val stopIntent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            context.startService(stopIntent)
        }
    }
}
