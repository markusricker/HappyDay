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
import androidx.compose.foundation.shape.CircleShape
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
        topBar = {
            MainTopBar(
                settings = settings,
                onToggleAlarm = onToggleAlarm,
                onOpenSettings = onOpenSettings
            )
        },
        bottomBar = {
            if (isTtsSpeaking) {
                Surface(
                    color = colors.surface,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(width = 1.dp, color = colors.border)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        FlatPrimaryButton(
                            text = "Speaker Off",
                            onClick = onStopTts,
                            leadingIcon = FlatIcons.VolumeX,
                            height = 56.dp,
                            backgroundColor = colors.error,
                            contentColor = colors.background,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showNotificationPermissionBanner || showExactAlarmBanner || showFullScreenIntentBanner) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showNotificationPermissionBanner) {
                        FlatSemanticBanner(
                            message = "Notifications permission is required for reliable alarm alerts.",
                            tone = SemanticTone.WARNING,
                            actionLabel = "Allow",
                            onActionClick = onRequestNotificationPermission
                        )
                    }
                    if (showExactAlarmBanner) {
                        FlatSemanticBanner(
                            message = "Exact alarm permission is needed so your morning alarm rings on time.",
                            tone = SemanticTone.WARNING,
                            actionLabel = "Grant",
                            onActionClick = onRequestExactAlarmPermission
                        )
                    }
                    if (showFullScreenIntentBanner) {
                        FlatSemanticBanner(
                            message = "Full-screen alarm alerts allow wake-up controls to appear over your lock screen.",
                            tone = SemanticTone.WARNING,
                            actionLabel = "Enable",
                            onActionClick = onRequestFullScreenIntentPermission
                        )
                    }
                }
            }

            if (cachedNews == null) {
                EmptyNewsContent(
                    isFetching = isFetching,
                    fetchError = fetchError,
                    onFetchNewsClick = onFetchNewsClick,
                    modifier = Modifier.weight(1f)
                )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    LoadedNewsContent(
                        payload = cachedNews,
                        fetchError = fetchError
                    )
                }
            }

            MainFooterCredits()
        }
    }
}

@Composable
private fun MainFooterCredits() {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = "Created with Google AI Studio",
            style = typography.bodySmall.copy(
                fontSize = 10.sp,
                lineHeight = 13.sp
            ),
            color = colors.textSecondary.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
        Text(
            text = "News fetched with Make",
            style = typography.bodySmall.copy(
                fontSize = 10.sp,
                lineHeight = 13.sp
            ),
            color = colors.textSecondary.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "HappyDay",
                    style = typography.headingLarge,
                    color = colors.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.alarmEnabled) colors.brandAccent
                                else colors.textSecondary
                            )
                    )
                    Text(
                        text = if (settings.alarmEnabled) {
                            "Alarm active: ${settings.formattedAlarmTime()}"
                        } else {
                            "Alarm off · ${settings.formattedAlarmTime()}"
                        },
                        style = typography.bodySmall,
                        color = if (settings.alarmEnabled) colors.textPrimary else colors.textSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatToggleSwitch(
                    checked = settings.alarmEnabled,
                    onCheckedChange = onToggleAlarm
                )
                FlatIconButton(
                    icon = FlatIcons.Settings,
                    contentDescription = "Open Settings",
                    onClick = onOpenSettings
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.border)
        )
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
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlatCard(
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FlatIcons.Sun,
                        contentDescription = null,
                        tint = colors.brandAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "No News means Good News.",
                    style = typography.headingMedium,
                    color = colors.textPrimary
                )

                Text(
                    text = "Morning news updates automatically at 04:45 AM, or you can load today's edition now.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )

                if (!fetchError.isNullOrBlank()) {
                    FlatSemanticBanner(
                        message = fetchError,
                        tone = SemanticTone.ERROR
                    )
                }

                FlatPrimaryButton(
                    text = if (isFetching) "Fetching..." else "Fetch News",
                    onClick = onFetchNewsClick,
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
    fetchError: String?
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!fetchError.isNullOrBlank()) {
            item(key = "fetch_error_banner") {
                FlatSemanticBanner(
                    message = fetchError,
                    tone = SemanticTone.ERROR
                )
            }
        }

        item(key = "header") {
            Text(
                text = "Good News - ${payload.formattedDisplayDate()}",
                style = typography.headingLarge,
                color = colors.textPrimary
            )
        }

        item(key = "morning_note") {
            FlatCard(
                borderColor = colors.border,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "MORNING NOTE",
                    style = typography.labelMono,
                    color = colors.brandAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = payload.morningNote,
                    style = typography.bodyLarge,
                    color = colors.textPrimary
                )
            }
        }

        if (payload.items.isEmpty()) {
            item(key = "empty_items_notice") {
                FlatCard {
                    Text(
                        text = "No additional news items in today's edition.",
                        style = typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(
                items = payload.items,
                key = { item -> "${item.tag}_${item.headline}_${item.link}" }
            ) { item ->
                NewsItemCard(item = item)
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun NewsItemCard(item: NewsItem) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val context = LocalContext.current

    FlatCard(
        contentPadding = PaddingValues(16.dp)
    ) {
        if (item.tag.isNotBlank()) {
            FlatTagPill(text = item.tag)
            Spacer(modifier = Modifier.height(10.dp))
        }

        Text(
            text = item.headline,
            style = typography.headingCard,
            color = colors.textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = item.summary,
            style = typography.bodyMedium,
            color = colors.textSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.source,
                style = typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )

            if (item.link.isNotBlank()) {
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button) {
                            openExternalArticle(context, item.link)
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "zum Artikel",
                        style = typography.bodySmall.copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = colors.link
                    )
                    Icon(
                        imageVector = FlatIcons.ExternalLink,
                        contentDescription = "Open article",
                        tint = colors.link,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private fun openExternalArticle(context: android.content.Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
