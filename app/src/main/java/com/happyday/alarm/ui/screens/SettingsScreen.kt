package com.happyday.alarm.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import java.util.Locale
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
    onImportMp3Uri: (android.net.Uri) -> Unit,
    onDeleteMp3File: (String) -> Unit,
    onMaxVolumeChange: (Float) -> Unit,
    onSaveGitHubUrl: (String) -> Unit,
    onTriggerTestAlarm: () -> Unit
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography

    var showTimePickerDialog by remember { mutableStateOf(false) }
    var urlInput by remember(settings.githubJsonUrl) {
        mutableStateOf(settings.githubJsonUrl)
    }
    var isUrlFieldFocused by remember { mutableStateOf(false) }
    var urlSavedBanner by remember { mutableStateOf(false) }

    var testCountdownSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(testCountdownSeconds) {
        if (testCountdownSeconds > 0) {
            delay(1_000L)
            val next = testCountdownSeconds - 1
            testCountdownSeconds = next
            if (next == 0) {
                onTriggerTestAlarm()
            }
        }
    }

    val openMp3Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportMp3Uri(uri)
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatIconButton(
                        icon = FlatIcons.ArrowLeft,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                    Text(
                        text = "Settings",
                        style = typography.headingLarge,
                        color = colors.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.border)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Theme Selector
            FlatCard {
                Text(
                    text = "APPEARANCE",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Theme",
                    style = typography.headingCard,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlatSegmentedControl(
                    options = listOf(
                        ThemeMode.DARK to "Dark",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.SYSTEM to "System"
                    ),
                    selected = settings.themeMode,
                    onSelect = onSelectTheme
                )
            }

            // 2. Daily Alarm Time (Strictly >= 05:00)
            FlatCard {
                Text(
                    text = "WAKE-UP SCHEDULE",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Daily Alarm Time",
                            style = typography.headingCard,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Minimum 05:00 AM (00:00–04:59 locked)",
                            style = typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Text(
                        text = settings.formattedAlarmTime(),
                        style = typography.headingLarge,
                        color = colors.brandAccent
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                FlatSecondaryButton(
                    text = "Change Alarm Time",
                    onClick = { showTimePickerDialog = true },
                    leadingIcon = FlatIcons.Clock,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Alarm Sound (filesDir/alarms + Import MP3)
            FlatCard {
                Text(
                    text = "ALARM AUDIO",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Alarm Sound",
                    style = typography.headingCard,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MP3 files stored in internal alarms folder. Falls back to system alarm tone if empty or unreadable.",
                    style = typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (soundFeedback != null) {
                    FlatSemanticBanner(
                        message = soundFeedback.first,
                        tone = soundFeedback.second
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // System default option
                AlarmSoundOptionRow(
                    label = "System Default Alarm (Fallback)",
                    subtitle = "Built-in device alarm ringtone",
                    isSelected = settings.selectedAlarmFileName == null,
                    onClick = { onSelectAlarmFile(null) },
                    onDelete = null
                )

                mp3Files.forEach { soundFile ->
                    Spacer(modifier = Modifier.height(8.dp))
                    val sizeKb = (soundFile.sizeBytes / 1024L).coerceAtLeast(1L)
                    AlarmSoundOptionRow(
                        label = soundFile.fileName,
                        subtitle = "${sizeKb} KB · MP3",
                        isSelected = settings.selectedAlarmFileName == soundFile.fileName,
                        onClick = { onSelectAlarmFile(soundFile.fileName) },
                        onDelete = { onDeleteMp3File(soundFile.fileName) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                FlatSecondaryButton(
                    text = "Import MP3",
                    onClick = { openMp3Launcher.launch(arrayOf("audio/mpeg")) },
                    leadingIcon = FlatIcons.Upload,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. Max Alarm Volume
            FlatCard {
                Text(
                    text = "AUDIO RAMP CEILING",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Max Alarm Volume",
                        style = typography.headingCard,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${(settings.maxVolumePercent * 100f).roundToInt()}%",
                        style = typography.headingMedium,
                        color = colors.brandAccent
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Alarm smoothly ramps up over 45 seconds and never exceeds this ceiling.",
                    style = typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlatVolumeSlider(
                    value = settings.maxVolumePercent,
                    onValueChange = onMaxVolumeChange
                )
            }

            // 5. GitHub JSON URL
            FlatCard {
                Text(
                    text = "NEWS SOURCE",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "GitHub JSON URL",
                    style = typography.headingCard,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Read-only GET requests. Pasted github.com/.../blob/... links automatically convert to raw.githubusercontent.com.",
                    style = typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.background)
                        .border(
                            width = if (isUrlFieldFocused) 2.dp else 1.dp,
                            color = if (isUrlFieldFocused) colors.brandAccent else colors.border,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    BasicTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            urlSavedBanner = false
                        },
                        singleLine = false,
                        textStyle = typography.bodySmall.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.brandAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isUrlFieldFocused = focusState.isFocused
                            }
                    )
                }

                val convertedPreview = GitHubUrlUtils.normalizeToRawUrl(urlInput)
                if (convertedPreview.isNotBlank() && convertedPreview != urlInput.trim()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Converted raw URL: $convertedPreview",
                        style = typography.bodySmall,
                        color = colors.link
                    )
                }

                if (urlSavedBanner) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlatSemanticBanner(
                        message = "GitHub JSON URL saved.",
                        tone = SemanticTone.SUCCESS
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlatSecondaryButton(
                        text = "Reset Default",
                        onClick = {
                            urlInput = AppSettings.DEFAULT_GITHUB_JSON_URL
                            onSaveGitHubUrl(AppSettings.DEFAULT_GITHUB_JSON_URL)
                            urlSavedBanner = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlatPrimaryButton(
                        text = "Save URL",
                        onClick = {
                            val normalized = GitHubUrlUtils.normalizeToRawUrl(urlInput)
                                .ifBlank { AppSettings.DEFAULT_GITHUB_JSON_URL }
                            urlInput = normalized
                            onSaveGitHubUrl(normalized)
                            urlSavedBanner = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 6. Test Trigger
            FlatCard {
                Text(
                    text = "VERIFICATION",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Test Wake-Up Experience",
                    style = typography.headingCard,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Triggers the full alarm screen, audio ramp, and TTS flow after 3 seconds without changing your daily schedule.",
                    style = typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                if (testCountdownSeconds > 0) {
                    FlatSecondaryButton(
                        text = "Alarm in ${testCountdownSeconds}s... (Tap to Cancel)",
                        onClick = { testCountdownSeconds = 0 },
                        borderColor = colors.brandAccent,
                        contentColor = colors.brandAccent,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    FlatPrimaryButton(
                        text = "Test Alarm in 3 seconds",
                        onClick = { testCountdownSeconds = 3 },
                        leadingIcon = FlatIcons.Volume2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTimePickerDialog) {
        FlatConstrainedTimePickerDialog(
            initialHour = settings.alarmHour,
            initialMinute = settings.alarmMinute,
            onDismiss = { showTimePickerDialog = false },
            onConfirm = { hour, minute ->
                onSelectAlarmTime(hour, minute)
                showTimePickerDialog = false
            }
        )
    }
}

@Composable
private fun AlarmSoundOptionRow(
    label: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isSelected) colors.brandAccent.copy(alpha = 0.12f)
                else colors.background
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) colors.brandAccent else colors.border,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSelected) colors.brandAccent else colors.surface)
                .border(
                    width = 1.dp,
                    color = if (isSelected) colors.brandAccent else colors.border,
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = FlatIcons.Check,
                    contentDescription = "Selected",
                    tint = colors.onBrandAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = typography.bodyMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onDelete != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = FlatIcons.Trash2,
                    contentDescription = "Delete MP3",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FlatConstrainedTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography

    var selectedHour by remember {
        mutableIntStateOf(initialHour.coerceIn(AppSettings.MIN_ALARM_HOUR, AppSettings.MAX_ALARM_HOUR))
    }
    var selectedMinute by remember {
        mutableIntStateOf(initialMinute.coerceIn(0, 59))
    }

    val validHours = remember { (AppSettings.MIN_ALARM_HOUR..AppSettings.MAX_ALARM_HOUR).toList() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SET ALARM TIME",
                        style = typography.labelMono,
                        color = colors.brandAccent
                    )
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute),
                        style = typography.displayClock,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Allowed range: 05:00 – 23:59",
                        style = typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HOUR (05 – 23)",
                        style = typography.labelMono,
                        color = colors.textSecondary
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                    ) {
                        items(validHours) { hour ->
                            val isSelected = hour == selectedHour
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) colors.brandAccent.copy(alpha = 0.14f)
                                        else colors.background
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.brandAccent else colors.border,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedHour = hour },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", hour),
                                    style = typography.bodySmall,
                                    color = if (isSelected) colors.textPrimary else colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MINUTE (00 – 59)",
                        style = typography.labelMono,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlatSecondaryButton(
                            text = "-5",
                            onClick = {
                                selectedMinute = (selectedMinute - 5 + 60) % 60
                            },
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                        FlatSecondaryButton(
                            text = "-1",
                            onClick = {
                                selectedMinute = (selectedMinute - 1 + 60) % 60
                            },
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                        FlatSecondaryButton(
                            text = "+1",
                            onClick = {
                                selectedMinute = (selectedMinute + 1) % 60
                            },
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                        FlatSecondaryButton(
                            text = "+5",
                            onClick = {
                                selectedMinute = (selectedMinute + 5) % 60
                            },
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlatSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    FlatPrimaryButton(
                        text = "Save",
                        onClick = { onConfirm(selectedHour, selectedMinute) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
