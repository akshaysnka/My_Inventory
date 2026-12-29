package com.myinventory.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Status
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color
import java.time.LocalDate

fun LocalDate.short(today: LocalDate = LocalDate.now()): String = com.myinventory.app.domain.displayDate(this, today)

fun count(n: Int, noun: String) = "$n $noun${if (n == 1) "" else "s"}"

/** Critically damped: things settle without bouncing, because a tap carries no momentum. */
val Settle = spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)

/** Rows glide to their new place when the list changes, and fade in or out when they arrive or leave. */
fun LazyItemScope.listMotion(): Modifier = Modifier.animateItem(
    fadeInSpec = tween(200),
    placementSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset(1, 1)),
    fadeOutSpec = tween(160),
)

/** Shrinks a little while pressed, so a tap answers the moment the finger lands. */
@Composable
fun pressScale(source: MutableInteractionSource, pressed: Float = 0.94f): Float {
    val isPressed by source.collectIsPressedAsState()
    return animateFloatAsState(if (isPressed) pressed else 1f, Settle, label = "press").value
}

@Composable
fun Dot(color: Color, size: Int = 10) =
    Box(Modifier.size(size.dp).clip(CircleShape).background(color))

/**
 * Four one-tap status targets, each 48 dp. The current status is a filled dot that grows a little;
 * the others are rings strong enough to see on black.
 */
@Composable
fun StatusDots(itemId: Long, itemName: String, current: Status, onSelect: (Status) -> Unit) {
    Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
        Status.entries.forEach { s ->
            val selected = s == current
            val source = remember { MutableInteractionSource() }
            val isPressed by source.collectIsPressedAsState()
            val scale by animateFloatAsState(
                when {
                    isPressed -> 0.75f
                    selected -> 1.15f
                    else -> 1f
                },
                Settle, label = "dot",
            )
            val fill by animateColorAsState(if (selected) s.color else Color.Transparent, tween(180), label = "fill")
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .selectable(
                        selected = selected,
                        interactionSource = source,
                        indication = ripple(bounded = false, radius = 22.dp),
                        role = Role.RadioButton,
                    ) { onSelect(s) }
                    .semantics { contentDescription = "$itemName: ${s.label}" }
                    .testTag("status_${itemId}_${s.name}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(16.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .border(2.dp, if (selected) s.color else s.color.copy(alpha = 0.7f), CircleShape)
                        .background(fill, CircleShape),
                )
            }
        }
    }
}

/** Big bold title with an optional line under it and a round button on the right. */
@Composable
fun LargeHeader(title: String, subtitle: String?, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 20.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim, modifier = Modifier.testTag("header_subtitle"))
            }
        }
        trailing()
    }
}

/** A 48 dp round button holding one icon. */
@Composable
fun CircleIconButton(icon: ImageVector, description: String, tag: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source, 0.9f)
    Box(
        Modifier.size(48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Palette.Surface)
            .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = Palette.Text, modifier = Modifier.size(22.dp)) }
}

/** Section title above a group of rows, with an optional count on the right. */
@Composable
fun SectionTitle(text: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint)
    }
}

/** Small grey note under a group. */
@Composable
fun GroupFooter(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = Palette.TextDim,
    )
}

private fun groupShape(first: Boolean, last: Boolean): RoundedCornerShape {
    val top = if (first) 12.dp else 0.dp
    val bottom = if (last) 12.dp else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * One row of a rounded group. Each row draws its own slice of the card (rounded only at the group's ends)
 * so rows can animate in and out of a lazy list one at a time.
 */
@Composable
fun GroupRow(
    first: Boolean,
    last: Boolean,
    modifier: Modifier = Modifier,
    minHeight: Int = 60,
    content: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(groupShape(first, last)).background(Palette.Surface)) {
        if (!first) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = Palette.Divider)
        Row(Modifier.fillMaxWidth().heightIn(min = minHeight.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** A plain text row in a group that runs an action: a title, an optional line under it, and a chevron. */
@Composable
fun ActionRow(
    title: String,
    first: Boolean,
    last: Boolean,
    tag: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    color: Color = Palette.Text,
    chevron: Boolean = false,
    onClick: () -> Unit,
) {
    GroupRow(first, last, minHeight = 52) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .testTag(tag)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) color else Palette.TextFaint)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Palette.TextDim)
            }
            if (chevron) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null, tint = Palette.TextFaint,
                )
            }
        }
    }
}

/** A rounded pill button: grey by default, white when [selected]. Pass [selected] only for a choice. */
@Composable
fun Capsule(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    val on = selected == true
    val bg by animateColorAsState(if (on) Palette.Text else Palette.SurfaceHigh, tween(160), label = "capsule")
    val tap = if (selected == null) Modifier.clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
    else Modifier.selectable(selected = on, interactionSource = source, indication = ripple(), role = Role.RadioButton, onClick = onClick)
    Box(
        modifier.heightIn(min = 40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .background(bg)
            .then(tap)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) Palette.Black else Palette.Text)
    }
}

/** A full-width rounded button for the one main action at the bottom of a list or sheet. */
@Composable
fun WideButton(text: String, tag: String, color: Color = Palette.Text, background: Color = Palette.Surface, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source, 0.97f)
    Box(
        Modifier.fillMaxWidth().height(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = color) }
}

/** Text that normally stays on one line gets room to wrap when the phone's font is set large (bug 9). */
@Composable
fun linesForFont(normal: Int = 1): Int = if (LocalDensity.current.fontScale > 1.3f) normal + 2 else normal

/**
 * A segmented control: one choice of a few, each segment the same width. When the segments would be too narrow
 * for their labels (large fonts, small screens) it becomes two rows instead of cutting words off (bug 9).
 */
@Composable
fun <T> Segmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    tag: (T) -> String,
    onSelect: (T) -> Unit,
    dot: ((T) -> Color)? = null,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perRow = if (maxWidth / options.size < 76.dp * fontScale) 2 else options.size
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Palette.SurfaceHigh).padding(2.dp).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEach { o -> Segment(label(o), o == selected, dot?.invoke(o), Modifier.weight(1f).testTag(tag(o))) { onSelect(o) } }
                }
            }
        }
    }
}

@Composable
private fun Segment(text: String, on: Boolean, dot: Color?, modifier: Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) Palette.Selected else Color.Transparent, tween(180), label = "segment")
    Row(
        modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).background(bg)
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) { Dot(dot, size = 8); Spacer(Modifier.width(5.dp)) }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (on) Color.White else Color(0xFFD1D1D6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A filled, rounded single-line text field. */
@Composable
fun FilledField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    background: Color = Palette.SurfaceHigh,
    height: Int = 52,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (enabled) Palette.Text else Palette.TextFaint),
        cursorBrush = SolidColor(Palette.Text),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier.fillMaxWidth().testTag(tag),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = height.dp).clip(RoundedCornerShape(12.dp)).background(background)
                    .padding(start = if (leading != null) 10.dp else 16.dp, end = if (trailing != null) 4.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leading?.invoke()
                if (leading != null) Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = Palette.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/** The floating message at the bottom of the screen, with Undo when the change can be taken back. */
@Composable
fun Toast(data: SnackbarData) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp))
            .background(Palette.SurfaceHigh).heightIn(min = 52.dp).padding(start = 16.dp, end = 4.dp)
            .testTag("snackbar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium, color = Palette.Text, modifier = Modifier.weight(1f).padding(vertical = 14.dp))
        data.visuals.actionLabel?.let { action ->
            Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { data.performAction() }
                    .testTag("snackbar_undo")
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text(action, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Palette.Text) }
        }
    }
}
