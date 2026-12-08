package com.happyday.alarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happyday.alarm.data.model.NewsPayload
import com.happyday.alarm.ui.components.FlatCard
import com.happyday.alarm.ui.components.FlatIcons
import com.happyday.alarm.ui.components.FlatPrimaryButton
import com.happyday.alarm.ui.components.FlatSecondaryButton
import com.happyday.alarm.ui.components.FlatTagPill
import com.happyday.alarm.ui.theme.HappyDayTheme
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun WakeUpScreen(
    isAlarmRinging: Boolean,
    isReadingNews: Boolean,
    isTtsSpeaking: Boolean,
    isTestAlarm: Boolean,
    cachedNews: NewsPayload?,
    onImAwakeClick: () -> Unit,
    onGiveMeNewsClick: () -> Unit,
    onStopTtsClick: () -> Unit,
    onCloseReadingScreen: () -> Unit
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    var currentTimeText by remember { mutableStateOf(LocalTime.now().format(timeFormatter)) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = LocalTime.now().format(timeFormatter)
            delay(1_000L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.background)
            .statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isReadingNews) {
            Text(
                text = "Have a happy day!",
                modifier = Modifier.fillMaxWidth(),
                style = typography.headingLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                        .background(colors.surface).border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(FlatIcons.Sun, null, tint = colors.brandAccent, modifier = Modifier.size(30.dp))
                }
                FlatTagPill(if (isTestAlarm) "Test Alarm Active" else "Good Morning")
                Text(currentTimeText, style = typography.displayClock, color = colors.textPrimary)
                Text(
                    if (cachedNews != null) "Today's positive news edition is ready." else "No News means Good News.",
                    style = typography.bodyLarge,
                    color = colors.textSecondary
                )
            }

            Spacer(Modifier.weight(1f))

            if (isAlarmRinging) {
                if (cachedNews != null) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        FlatSecondaryButton("I'm awake", onImAwakeClick, height = 54.dp,
                            modifier = Modifier.fillMaxWidth(0.75f))
                        FlatPrimaryButton(
                            text = if (isTtsSpeaking) "Stop reading" else "Give me the News",
                            onClick = if (isTtsSpeaking) onStopTtsClick else onGiveMeNewsClick,
                            height = 68.dp,
                            leadingIcon = if (isTtsSpeaking) FlatIcons.VolumeX else FlatIcons.Volume2,
                            backgroundColor = if (isTtsSpeaking) colors.error else colors.brandAccent,
                            contentColor = if (isTtsSpeaking) colors.background else colors.onBrandAccent,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    FlatPrimaryButton("I'm awake", onImAwakeClick, height = 68.dp,
                        modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            Text(
                text = "Have a happy day!",
                modifier = Modifier.fillMaxWidth(),
                style = typography.headingLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (cachedNews != null) {
                    Text(
                        "Good morning! Today is ${cachedNews.formattedDisplayDate()}.",
                        modifier = Modifier.fillMaxWidth(),
                        style = typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        cachedNews.morningNote,
                        modifier = Modifier.fillMaxWidth(),
                        style = typography.bodyLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    cachedNews.items.forEach { item ->
                        Spacer(Modifier.height(8.dp))
                        FlatCard {
                            if (item.tag.isNotBlank()) {
                                FlatTagPill(item.tag)
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(item.headline, style = typography.headingCard, color = colors.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(item.summary, style = typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isTtsSpeaking) {
                    FlatPrimaryButton("Stop reading", onStopTtsClick,
                        leadingIcon = FlatIcons.VolumeX, height = 60.dp,
                        backgroundColor = colors.error, contentColor = colors.background,
                        modifier = Modifier.fillMaxWidth())
                }
                FlatSecondaryButton("Done", onCloseReadingScreen, height = 52.dp,
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
