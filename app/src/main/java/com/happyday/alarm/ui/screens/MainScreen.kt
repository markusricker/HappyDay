package com.happyday.alarm.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happyday.alarm.data.model.AppSettings
import com.happyday.alarm.data.model.NewsItem
import com.happyday.alarm.data.model.NewsPayload
import com.happyday.alarm.ui.components.FlatCard
import com.happyday.alarm.ui.components.FlatIconButton
import com.happyday.alarm.ui.components.FlatIcons
import com.happyday.alarm.ui.components.FlatPrimaryButton
import com.happyday.alarm.ui.components.FlatSemanticBanner
import com.happyday.alarm.ui.components.FlatTagPill
import com.happyday.alarm.ui.components.FlatToggleSwitch
import com.happyday.alarm.ui.components.SemanticTone
import com.happyday.alarm.ui.theme.HappyDayTheme

@Composable
fun MainScreen(
    settings: AppSettings,
    cachedNews: NewsPayload?,
    isFetching: Boolean,
    fetchError: String?,
    isTtsSpeaking: Boolean,
    showNotificationPermissionBanner: Boolean,
    showExactAlarmBanner: Boolean,
    showFullScreenIntentBanner: Boolean,
    onToggleAlarm: (Boolean) -> Unit,
    onFetchNewsClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onStopTts: () -> Unit,
    onSpeakNews: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onRequestFullScreenIntentPermission: () -> Unit
) {
    val colors = HappyDayTheme.colors
    Scaffold(
        containerColor = colors.background,
        topBar = { MainTopBar(settings, onToggleAlarm, onOpenSettings) },
        bottomBar = {
            Column(
                Modifier.fillMaxWidth().border(1.dp, colors.border)
                    .navigationBarsPadding().padding(16.dp)
            ) {
                FlatPrimaryButton(
                    text = if (isTtsSpeaking) "Stop reading" else "Give me the News",
                    onClick = if (isTtsSpeaking) onStopTts else onSpeakNews,
                    enabled = isTtsSpeaking || cachedNews != null,
                    leadingIcon = if (isTtsSpeaking) FlatIcons.VolumeX else FlatIcons.Volume2,
                    backgroundColor = if (isTtsSpeaking) colors.error else colors.brandAccent,
                    contentColor = if (isTtsSpeaking) colors.background else colors.onBrandAccent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            if (showNotificationPermissionBanner || showExactAlarmBanner || showFullScreenIntentBanner) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showNotificationPermissionBanner) {
                        FlatSemanticBanner(
                            "Notifications permission is required for reliable alarm alerts.",
                            SemanticTone.WARNING,
                            actionLabel = "Allow",
                            onActionClick = onRequestNotificationPermission
                        )
                    }
                    if (showExactAlarmBanner) {
                        FlatSemanticBanner(
                            "Exact alarm permission is needed so your morning alarm rings on time.",
                            SemanticTone.WARNING,
                            actionLabel = "Grant",
                            onActionClick = onRequestExactAlarmPermission
                        )
                    }
                    if (showFullScreenIntentBanner) {
                        FlatSemanticBanner(
                            "Full-screen alarm alerts allow wake-up controls to appear over your lock screen.",
                            SemanticTone.WARNING,
                            actionLabel = "Enable",
                            onActionClick = onRequestFullScreenIntentPermission
                        )
                    }
                }
            }
            if (cachedNews == null) {
                EmptyNewsContent(isFetching, fetchError, onFetchNewsClick, Modifier.weight(1f))
            } else {
                LoadedNewsContent(cachedNews, fetchError, Modifier.weight(1f))
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Created with Google AI Studio, GitHub Copilot and Google Gemini",
                    style = HappyDayTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = colors.textSecondary.copy(alpha = .7f),
                    textAlign = TextAlign.Center
                )
                Text(
                    "News fetched with Make",
                    style = HappyDayTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = colors.textSecondary.copy(alpha = .7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MainTopBar(
    settings: AppSettings,
    onToggleAlarm: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    Column(Modifier.fillMaxWidth().background(colors.background).statusBarsPadding()) {
        Text(
            "Have a happy day!",
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            style = typography.headingLarge,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlatToggleSwitch(checked = settings.alarmEnabled, onCheckedChange = onToggleAlarm)
                Text(
                    text = if (settings.alarmEnabled) "Wake-up time: ${settings.formattedAlarmTime()}" else "Alarm disabled",
                    style = typography.headingMedium,
                    color = if (settings.alarmEnabled) colors.brandAccent else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            FlatIconButton(FlatIcons.Settings, "Open Settings", onOpenSettings)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
    }
}

@Composable
private fun EmptyNewsContent(
    isFetching: Boolean,
    fetchError: String?,
    onFetchNewsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlatCard(contentPadding = PaddingValues(24.dp)) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(FlatIcons.Sun, null, tint = colors.brandAccent, modifier = Modifier.size(32.dp))
                Text("No News means Good News.", style = typography.headingMedium, color = colors.textPrimary)
                Text(
                    "Morning news updates automatically at 04:45 AM, or you can load today's edition now.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                if (!fetchError.isNullOrBlank()) FlatSemanticBanner(fetchError, SemanticTone.ERROR)
                FlatPrimaryButton(
                    if (isFetching) "Loading…" else "Load News",
                    onFetchNewsClick,
                    enabled = !isFetching,
                    leadingIcon = FlatIcons.RefreshCw,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LoadedNewsContent(
    payload: NewsPayload,
    fetchError: String?,
    modifier: Modifier = Modifier
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!fetchError.isNullOrBlank()) item { FlatSemanticBanner(fetchError, SemanticTone.ERROR) }
        item {
            Text(
                "Good morning! Today is ${payload.formattedDisplayDate()}.",
                modifier = Modifier.fillMaxWidth(),
                style = typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                payload.morningNote,
                modifier = Modifier.fillMaxWidth(),
                style = typography.bodyLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
        }
        if (payload.items.isEmpty()) {
            item { Text("No additional news items in today's edition.", color = colors.textSecondary) }
        }
        items(payload.items, key = { "${it.tag}_${it.headline}_${it.link}" }) { NewsItemCard(it) }
    }
}

@Composable
private fun NewsItemCard(item: NewsItem) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val context = LocalContext.current
    FlatCard {
        if (item.tag.isNotBlank()) {
            FlatTagPill(item.tag)
            Spacer(Modifier.height(10.dp))
        }
        Text(item.headline, style = typography.headingCard, color = colors.textPrimary)
        Spacer(Modifier.height(8.dp))
        Text(item.summary, style = typography.bodyMedium, color = colors.textSecondary)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                item.source,
                style = typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            if (item.link.isNotBlank()) {
                Spacer(Modifier.width(12.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button) {
                        val link = item.link.trim()
                        if (link.startsWith("https://", true) || link.startsWith("http://", true)) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                        }
                    }.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Open article",
                        style = typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                        color = colors.link
                    )
                    Icon(FlatIcons.ExternalLink, "Open article", tint = colors.link, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
