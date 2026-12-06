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
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isReadingNews) {
            Spacer(modifier = Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FlatIcons.Sun,
                        contentDescription = null,
                        tint = colors.brandAccent,
                        modifier = Modifier.size(30.dp)
                    )
                }

                FlatTagPill(
                    text = if (isTestAlarm) "Test Alarm Active" else "Good Morning"
                )

                Text(
                    text = currentTimeText,
                    style = typography.displayClock,
                    color = colors.textPrimary
                )

                Text(
                    text = if (cachedNews != null) {
                        "Today's positive news edition is ready."
                    } else {
                        "No News means Good News."
                    },
                    style = typography.bodyLarge,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Action Controls (shown only while alarm is ringing)
            if (isAlarmRinging) {
                if (cachedNews != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        FlatSecondaryButton(
                            text = "I'm awake",
                            onClick = onImAwakeClick,
                            height = 54.dp,
                            modifier = Modifier.fillMaxWidth(0.75f)
                        )

                        FlatPrimaryButton(
                            text = "Give me the News.",
                            onClick = onGiveMeNewsClick,
                            height = 68.dp,
                            leadingIcon = FlatIcons.Volume2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    FlatPrimaryButton(
                        text = "I'm awake",
                        onClick = onImAwakeClick,
                        height = 68.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Lock-screen Reading View after tapping "Give me the News."
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Good News - ${cachedNews?.formattedDisplayDate().orEmpty()}",
                    style = typography.headingLarge,
                    color = colors.textPrimary
                )

                if (cachedNews != null) {
                    FlatCard {
                        Text(
                            text = "MORNING NOTE",
                            style = typography.labelMono,
                            color = colors.brandAccent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = cachedNews.morningNote,
                            style = typography.bodyLarge,
                            color = colors.textPrimary
                        )
                    }

                    cachedNews.items.forEach { item ->
                        FlatCard {
                            if (item.tag.isNotBlank()) {
                                FlatTagPill(text = item.tag)
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(
                                text = item.headline,
                                style = typography.headingCard,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.summary,
                                style = typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isTtsSpeaking) {
                    FlatPrimaryButton(
                        text = "Speaker Off",
                        onClick = onStopTtsClick,
                        leadingIcon = FlatIcons.VolumeX,
                        height = 60.dp,
                        backgroundColor = colors.error,
                        contentColor = colors.background,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FlatSecondaryButton(
                    text = "Done",
                    onClick = onCloseReadingScreen,
                    height = 52.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
