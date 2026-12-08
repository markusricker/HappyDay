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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onRequestFullScreenIntentPermission: () -> Unit
) {
    val colors = HappyDayTheme.colors
    Scaffold(
        containerColor = colors.background,
        topBar = { MainTopBar(settings, onToggleAlarm, onOpenSettings) },
        bottomBar = {
            if (isTtsSpeaking) Surface(color = colors.surface) {
                Column(
                    Modifier.fillMaxWidth().border(1.dp, colors.border)
                        .navigationBarsPadding().padding(16.dp)
                ) {
                    FlatPrimaryButton(
                        "Speaker Off",
                        onStopTts,
                        leadingIcon = FlatIcons.VolumeX,
                        backgroundColor = colors.error,
                        contentColor = colors.background,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
                val pullRefreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isFetching,
                    onRefresh = onFetchNewsClick,
                    state = pullRefreshState,
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullRefreshState,
                            isRefreshing = isFetching,
                            containerColor = colors.surface,
                            color = colors.brandAccent,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    LoadedNewsContent(cachedNews, fetchError)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Created with Google AI Studio",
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
    val wakeUpTime = LocalTime.of(
        settings.alarmHour.coerceIn(AppSettings.MIN_ALARM_HOUR, AppSettings.MAX_ALARM_HOUR),
        settings.alarmMinute.coerceIn(0, 59)
    ).format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))

    Column(Modifier.fillMaxWidth().background(colors.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlatToggleSwitch(
                    checked = settings.alarmEnabled,
                    onCheckedChange = onToggleAlarm
                )
                Text(
                    text = if (settings.alarmEnabled) "Wake-up time: $wakeUpTime" else "Alarm disabled",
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
                    if (isFetching) "Fetching…" else "Fetch News",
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
private fun LoadedNewsContent(payload: NewsPayload, fetchError: String?) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!fetchError.isNullOrBlank()) item { FlatSemanticBanner(fetchError, SemanticTone.ERROR) }
        item {
            Text(
                "Good News - ${payload.formattedDisplayDate()}",
                style = typography.headingLarge,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(12.dp))
            FlatCard {
                Text("MORNING NOTE", style = typography.labelMono, color = colors.brandAccent)
                Spacer(Modifier.height(8.dp))
                Text(payload.morningNote, style = typography.bodyLarge, color = colors.textPrimary)
            }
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
                        "zum Artikel",
                        style = typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                        color = colors.link
                    )
                    Icon(FlatIcons.ExternalLink, "Open article", tint = colors.link, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
