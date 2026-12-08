package com.happyday.alarm.ui.screens

import android.app.TimePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.happyday.alarm.BuildConfig
import com.happyday.alarm.data.local.AlarmSoundFile
import com.happyday.alarm.data.model.AppSettings
import com.happyday.alarm.data.model.ThemeMode
import com.happyday.alarm.data.remote.GitHubUrlUtils
import com.happyday.alarm.ui.components.FlatCard
import com.happyday.alarm.ui.components.FlatIconButton
import com.happyday.alarm.ui.components.FlatIcons
import com.happyday.alarm.ui.components.FlatPrimaryButton
import com.happyday.alarm.ui.components.FlatSecondaryButton
import com.happyday.alarm.ui.components.FlatSegmentedControl
import com.happyday.alarm.ui.components.FlatSemanticBanner
import com.happyday.alarm.ui.components.FlatVolumeSlider
import com.happyday.alarm.ui.components.SemanticTone
import com.happyday.alarm.ui.theme.HappyDayTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    mp3Files: List<AlarmSoundFile>,
    soundFeedback: Pair<String, SemanticTone>?,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAlarmTime: (Int, Int) -> Unit,
    onSelectAlarmFile: (String?) -> Unit,
    onImportMp3Uri: (Uri) -> Unit,
    onDeleteMp3File: (String) -> Unit,
    onMaxVolumeChange: (Float) -> Unit,
    onSaveGitHubUrl: (String) -> Unit,
    onReloadNews: () -> Unit,
    onTriggerTestAlarm: () -> Unit
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val context = androidx.compose.ui.platform.LocalContext.current
    var urlInput by remember(settings.githubJsonUrl) { mutableStateOf(settings.githubJsonUrl) }
    var urlFocused by remember { mutableStateOf(false) }
    var urlSaved by remember { mutableStateOf(false) }
    var developerToolsExpanded by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1_000L)
            countdown--
            if (countdown == 0) onTriggerTestAlarm()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportMp3Uri(uri)
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Column(Modifier.fillMaxWidth().background(colors.background).statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlatIconButton(FlatIcons.ArrowLeft, "Back", onBack)
                    Spacer(Modifier.width(12.dp))
                    Text("Settings", style = typography.headingLarge, color = colors.textPrimary)
                    Spacer(Modifier.weight(1f))
                    Text("v${BuildConfig.VERSION_NAME}", style = typography.bodySmall, color = colors.textSecondary)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            }
        }
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FlatCard {
                Text("APPEARANCE", style = typography.labelMono, color = colors.brandAccent)
                Spacer(Modifier.height(8.dp))
                Text("Theme", style = typography.headingCard, color = colors.textPrimary)
                Spacer(Modifier.height(12.dp))
                FlatSegmentedControl(
                    listOf(ThemeMode.DARK to "Dark", ThemeMode.LIGHT to "Light", ThemeMode.SYSTEM to "System"),
                    settings.themeMode, onSelectTheme
                )
            }

            FlatCard {
                Text("WAKE-UP SCHEDULE", style = typography.labelMono, color = colors.brandAccent)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Daily Alarm Time", style = typography.headingCard, color = colors.textPrimary)
                    Text(settings.formattedAlarmTime(), style = typography.headingLarge, color = colors.brandAccent)
                }
                Spacer(Modifier.height(16.dp))
                FlatSecondaryButton(
                    text = "Change Alarm Time",
                    leadingIcon = FlatIcons.Clock,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                if (hour < AppSettings.MIN_ALARM_HOUR) {
                                    Toast.makeText(context, "Choose a time from 05:00 onward.", Toast.LENGTH_SHORT).show()
                                } else {
                                    onSelectAlarmTime(hour, minute)
                                }
                            },
                            settings.alarmHour.coerceIn(AppSettings.MIN_ALARM_HOUR, AppSettings.MAX_ALARM_HOUR),
                            settings.alarmMinute.coerceIn(0, 59),
                            true
                        ).show()
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text("Android 24-hour time picker · Earliest alarm: 05:00", style = typography.bodySmall, color = colors.textSecondary)
            }

            FlatCard {
                Text("ALARM AUDIO", style = typography.labelMono, color = colors.brandAccent)
                Spacer(Modifier.height(8.dp))
                Text("Alarm Sound", style = typography.headingCard, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text("Choose an imported MP3 or use the device's default alarm tone.", style = typography.bodySmall, color = colors.textSecondary)
                Spacer(Modifier.height(12.dp))
                AlarmSoundOptionRow("System Default Alarm", "Built-in device alarm ringtone", settings.selectedAlarmFileName == null,
                    { onSelectAlarmFile(null) }, null)
                mp3Files.forEach { sound ->
                    Spacer(Modifier.height(8.dp))
                    AlarmSoundOptionRow(sound.fileName, "${(sound.sizeBytes / 1024L).coerceAtLeast(1L)} KB · MP3",
                        settings.selectedAlarmFileName == sound.fileName, { onSelectAlarmFile(sound.fileName) },
                        { onDeleteMp3File(sound.fileName) })
                }
                if (soundFeedback != null) {
                    Spacer(Modifier.height(10.dp))
                    FlatSemanticBanner(soundFeedback.first, soundFeedback.second)
                }
                Spacer(Modifier.height(12.dp))
                FlatSecondaryButton("Import MP3", { importLauncher.launch(arrayOf("audio/mpeg")) },
                    leadingIcon = FlatIcons.Upload, modifier = Modifier.fillMaxWidth())
            }

            FlatCard {
                Text("AUDIO RAMP CEILING", style = typography.labelMono, color = colors.brandAccent)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Max Alarm Volume", style = typography.headingCard, color = colors.textPrimary)
                    Text("${(settings.maxVolumePercent * 100f).roundToInt()}%", style = typography.headingCard, color = colors.brandAccent)
                }
                Spacer(Modifier.height(6.dp))
                Text("Alarm volume gradually reaches this limit over one minute.", style = typography.bodySmall, color = colors.textSecondary)
                Spacer(Modifier.height(12.dp))
                FlatVolumeSlider(settings.maxVolumePercent, onMaxVolumeChange)
            }

            FlatCard {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { developerToolsExpanded = !developerToolsExpanded }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("DEVELOPER TOOLS", style = typography.labelMono, color = colors.brandAccent)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (developerToolsExpanded) "News source and testing options" else "Advanced options",
                            style = typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Text(
                        if (developerToolsExpanded) "−" else "+",
                        style = typography.headingMedium,
                        color = colors.brandAccent
                    )
                }

                if (developerToolsExpanded) {
                    Spacer(Modifier.height(16.dp))
                    Text("NEWS SOURCE", style = typography.labelMono, color = colors.brandAccent)
                    Spacer(Modifier.height(8.dp))
                    Text("GitHub JSON URL", style = typography.headingCard, color = colors.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.background)
                        .border(if (urlFocused) 2.dp else 1.dp, if (urlFocused) colors.brandAccent else colors.border,
                            RoundedCornerShape(10.dp)).padding(12.dp)) {
                        BasicTextField(urlInput, { urlInput = it; urlSaved = false },
                            textStyle = typography.bodySmall.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.brandAccent), modifier = Modifier.fillMaxWidth()
                                .onFocusChanged { urlFocused = it.isFocused })
                    }
                    val converted = GitHubUrlUtils.normalizeToRawUrl(urlInput)
                    if (converted.isNotBlank() && converted != urlInput.trim()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Raw URL: $converted", style = typography.bodySmall, color = colors.link)
                    }
                    if (urlSaved) {
                        Spacer(Modifier.height(8.dp))
                        FlatSemanticBanner("GitHub JSON URL saved.", SemanticTone.SUCCESS)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlatSecondaryButton("Reset Default", {
                            urlInput = AppSettings.DEFAULT_GITHUB_JSON_URL
                            onSaveGitHubUrl(urlInput)
                            urlSaved = true
                        }, modifier = Modifier.weight(1f))
                        FlatPrimaryButton("Save URL", {
                            urlInput = GitHubUrlUtils.normalizeToRawUrl(urlInput).ifBlank { AppSettings.DEFAULT_GITHUB_JSON_URL }
                            onSaveGitHubUrl(urlInput)
                            urlSaved = true
                        }, modifier = Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(20.dp))
                    Text("TESTING", style = typography.labelMono, color = colors.brandAccent)
                    Spacer(Modifier.height(8.dp))
                    Text("Test Wake-Up Experience", style = typography.headingCard, color = colors.textPrimary)
                    Spacer(Modifier.height(12.dp))
                    FlatPrimaryButton(
                        text = if (countdown > 0) "Alarm in ${countdown}s… (tap to cancel)" else "Test Alarm in 3 seconds",
                        onClick = { if (countdown > 0) countdown = 0 else countdown = 3 },
                        leadingIcon = FlatIcons.Volume2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(20.dp))
                    Text("NEWS", style = typography.labelMono, color = colors.brandAccent)
                    Spacer(Modifier.height(8.dp))
                    Text("Manually download the latest news file, even if news is already displayed.",
                        style = typography.bodySmall, color = colors.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    FlatSecondaryButton(
                        text = "Reload news.json now",
                        onClick = onReloadNews,
                        leadingIcon = FlatIcons.RefreshCw,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmSoundOptionRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.brandAccent.copy(alpha = 0.12f) else colors.background)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.brandAccent else colors.border,
                RoundedCornerShape(10.dp))
            .clickable(role = Role.RadioButton, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = typography.bodyMedium, color = colors.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = typography.bodySmall, color = colors.textSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) Icon(FlatIcons.Check, "Selected", tint = colors.brandAccent, modifier = Modifier.size(20.dp))
        if (onDelete != null) FlatIconButton(FlatIcons.Trash2, "Delete MP3", onDelete, modifier = Modifier.size(36.dp))
    }
}
