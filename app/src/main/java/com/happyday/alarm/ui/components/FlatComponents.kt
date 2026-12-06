package com.happyday.alarm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.happyday.alarm.ui.theme.HappyDayTheme

enum class SemanticTone {
    SUCCESS,
    WARNING,
    ERROR
}

@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HappyDayTheme.colors.border,
    borderWidth: Dp = 1.dp,
    backgroundColor: Color = HappyDayTheme.colors.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun FlatPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    leadingIcon: ImageVector? = null,
    backgroundColor: Color = HappyDayTheme.colors.brandAccent,
    contentColor: Color = HappyDayTheme.colors.onBrandAccent
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val actualBg = if (enabled) backgroundColor else colors.surface
    val actualFg = if (enabled) contentColor else colors.textSecondary
    val border = if (enabled) BorderStroke(1.dp, backgroundColor) else BorderStroke(1.dp, colors.border)

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = actualBg,
        border = border,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = actualFg,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = typography.buttonLabel,
                color = actualFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FlatSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    leadingIcon: ImageVector? = null,
    borderColor: Color = HappyDayTheme.colors.border,
    contentColor: Color = HappyDayTheme.colors.textPrimary,
    backgroundColor: Color = HappyDayTheme.colors.surface
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val actualFg = if (enabled) contentColor else colors.textSecondary

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = actualFg,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = typography.buttonLabel,
                color = actualFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FlatIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = HappyDayTheme.colors.textPrimary
) {
    val colors = HappyDayTheme.colors
    Surface(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun FlatToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HappyDayTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.brandAccent else colors.background,
        label = "switchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.brandAccent else colors.border,
        label = "switchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.onBrandAccent else colors.textSecondary,
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        label = "switchOffset"
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
fun FlatTagPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.background)
            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = typography.labelMono,
            color = colors.brandAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FlatSemanticBanner(
    message: String,
    tone: SemanticTone,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography
    val semanticColor = when (tone) {
        SemanticTone.SUCCESS -> colors.success
        SemanticTone.WARNING -> colors.warning
        SemanticTone.ERROR -> colors.error
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(semanticColor.copy(alpha = 0.12f))
            .border(1.dp, semanticColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = FlatIcons.AlertCircle,
            contentDescription = null,
            tint = semanticColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = typography.bodySmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, semanticColor, RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel.uppercase(),
                    style = typography.labelMono,
                    color = semanticColor
                )
            }
        }
    }
}

@Composable
fun <T> FlatSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HappyDayTheme.colors
    val typography = HappyDayTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.background)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) colors.brandAccent.copy(alpha = 0.14f)
                        else Color.Transparent
                    )
                    .then(
                        if (isSelected) {
                            Modifier.border(2.dp, colors.brandAccent, RoundedCornerShape(8.dp))
                        } else {
                            Modifier
                        }
                    )
                    .clickable(role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = typography.bodySmall,
                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun FlatVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Float = 0.10f,
    maxValue: Float = 1.0f
) {
    val colors = HappyDayTheme.colors
    val fraction = ((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val thumbSize = 24.dp
        val thumbSizePx = with(density) { thumbSize.toPx() }
        val usableWidthPx = (totalWidthPx - thumbSizePx).coerceAtLeast(1f)

        val updateFromX: (Float) -> Unit = { x ->
            val adjusted = ((x - thumbSizePx / 2f) / usableWidthPx).coerceIn(0f, 1f)
            val mapped = minValue + adjusted * (maxValue - minValue)
            onValueChange(mapped.coerceIn(minValue, maxValue))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(minValue, maxValue) {
                    detectTapGestures { offset ->
                        updateFromX(offset.x)
                    }
                }
                .pointerInput(minValue, maxValue) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        updateFromX(change.position.x)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Track background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(4.dp))
            )

            // Active fill
            val activeWidth = with(density) { (usableWidthPx * fraction + thumbSizePx / 2f).toDp() }
            Box(
                modifier = Modifier
                    .width(activeWidth)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.brandAccent)
            )

            // Flat bordered thumb
            val thumbOffset = with(density) { (usableWidthPx * fraction).toDp() }
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(colors.background)
                    .border(2.dp, colors.brandAccent, CircleShape)
            )
        }
    }
}
