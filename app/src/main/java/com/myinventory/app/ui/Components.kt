package com.myinventory.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Status
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun LocalDate.short(today: LocalDate = LocalDate.now()): String = com.myinventory.app.domain.displayDate(this, today)

@Composable
fun Dot(color: Color, filled: Boolean = true, size: Int = 10) {
    val m = Modifier.size(size.dp).clip(CircleShape)
    Box(if (filled) m.background(color) else m.border(1.5.dp, color.copy(alpha = 0.45f), CircleShape))
}

/** Four one-tap status targets. The current status is a filled dot, the others are faint rings. */
@Composable
fun StatusDots(itemId: Long, itemName: String, current: Status, onSelect: (Status) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Status.entries.forEach { s ->
            val selected = s == current
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton) { onSelect(s) }
                    .semantics {
                        contentDescription = "$itemName: ${s.label}"
                        this.selected = selected
                    }
                    .testTag("status_${itemId}_${s.name}"),
                contentAlignment = Alignment.Center,
            ) { Dot(s.color, filled = selected, size = if (selected) 14 else 12) }
        }
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String?, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim, modifier = Modifier.testTag("header_subtitle"))
            }
        }
        trailing()
    }
}

@Composable
fun SectionLabel(text: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.TextDim, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelSmall, color = Palette.TextFaint)
    }
}

@Composable
fun Hairline() = HorizontalDivider(Modifier.padding(start = 20.dp), thickness = 0.5.dp, color = Palette.Divider)

/** Small rounded pill used for filters and choices. */
@Composable
fun Pill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Palette.SurfaceHigh else Color.Transparent)
            .border(0.5.dp, if (selected) Palette.TextFaint else Palette.Divider, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (dot != null) { Dot(dot, size = 8); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (selected) Palette.Text else Palette.TextDim)
    }
}
