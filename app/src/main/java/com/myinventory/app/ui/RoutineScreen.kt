package com.myinventory.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.myinventory.app.domain.Reminder
import com.myinventory.app.ui.theme.Palette
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ROUTINE = listOf(
    Triple("After grocery shopping", "Update what you bought", "1 min"),
    Triple("After meal prepping", "Mark what ran low", "30 sec"),
    Triple("Before shopping", "Check your shopping list", "15 sec"),
    Triple("Every Sunday", "Review fridge and pantry", "3 min"),
)

@Composable
fun RoutineScreen(
    reminders: List<Reminder>,
    bottomPadding: Dp,
    onSaveReminder: (Reminder) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var notificationsOn by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsOn = it }
    val is24h = DateFormat.is24HourFormat(context)

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun save(r: Reminder) {
        if (r.enabled) ensureNotificationPermission()
        onSaveReminder(r)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = bottomPadding + 24.dp).testTag("routine")) {
        LargeHeader("Routine", "Under a minute a day") {
            CircleIconButton(Icons.Default.Settings, "Settings", "open_settings", onOpenSettings)
        }

        SectionTitle("Reminders", if (reminders.isEmpty()) null else "${reminders.count { it.enabled }} on")
        if (!notificationsOn && reminders.any { it.enabled }) {
            Text(
                "Notifications are off. Tap to allow.",
                Modifier.fillMaxWidth().clickable {
                    if (Build.VERSION.SDK_INT >= 33) ensureNotificationPermission()
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                color = Palette.Amber,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        reminders.forEachIndexed { i, r ->
            GroupRow(first = i == 0, last = false, modifier = Modifier.testTag("reminder_${r.id}"), minHeight = 64) {
                Column(Modifier.weight(1f).clickable(role = Role.Button) { editing = r }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(
                        formatTime(r.hour, r.minute, is24h),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (r.enabled) Palette.Text else Palette.TextFaint,
                    )
                    Text("${r.label} · ${formatDays(r.days)}", style = MaterialTheme.typography.bodySmall, color = Palette.TextDim)
                }
                Switch(
                    checked = r.enabled,
                    onCheckedChange = { save(r.copy(enabled = it)) },
                    modifier = Modifier.padding(horizontal = 16.dp).testTag("reminder_toggle_${r.id}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Palette.Green,
                        checkedBorderColor = Palette.Green,
                        uncheckedThumbColor = Palette.TextDim,
                        uncheckedTrackColor = Color(0xFF39393D),
                        uncheckedBorderColor = Color(0xFF39393D),
                    ),
                )
            }
        }
        ActionRow(
            "+ Add reminder", first = reminders.isEmpty(), last = true, tag = "add_reminder",
        ) { editing = Reminder(label = "Check inventory", days = setOf(DayOfWeek.SUNDAY), hour = 10, minute = 0) }

        SectionTitle("Suggested routine")
        ROUTINE.forEachIndexed { i, (whenText, what, time) ->
            GroupRow(first = i == 0, last = i == ROUTINE.lastIndex) {
                Column(Modifier.weight(1f).padding(start = 16.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(whenText, style = MaterialTheme.typography.bodyLarge)
                    Text(what, style = MaterialTheme.typography.bodySmall, color = Palette.TextDim)
                }
                Text(time, Modifier.padding(end = 16.dp), style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
            }
        }
    }

    editing?.let { r ->
        ReminderEditor(
            initial = r,
            is24h = is24h,
            onDismiss = { editing = null },
            onSave = { save(it); editing = null },
            onDelete = { onDeleteReminder(r.id); editing = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditor(
    initial: Reminder,
    is24h: Boolean,
    onDismiss: () -> Unit,
    onSave: (Reminder) -> Unit,
    onDelete: () -> Unit,
) {
    var label by remember { mutableStateOf(initial.label) }
    var days by remember { mutableStateOf(initial.days) }
    val time = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24h)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Surface,
        title = { Text(if (initial.id == 0L) "New reminder" else "Edit reminder") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    modifier = Modifier.fillMaxWidth().testTag("reminder_label"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Palette.Divider, focusedBorderColor = Palette.TextFaint, cursorColor = Palette.Text,
                    ),
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        val on = d in days
                        DayChip(d, on, Modifier.weight(1f)) { days = if (on) days - d else days + d }
                    }
                }
                Spacer(Modifier.height(16.dp))
                TimePicker(
                    state = time,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Palette.SurfaceHigh,
                        selectorColor = Palette.Text,
                        clockDialSelectedContentColor = Palette.Black,
                        timeSelectorSelectedContainerColor = Palette.Text,
                        timeSelectorSelectedContentColor = Palette.Black,
                        periodSelectorSelectedContainerColor = Palette.Text,
                        periodSelectorSelectedContentColor = Palette.Black,
                        periodSelectorBorderColor = Palette.Divider,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(initial.copy(label = label.trim(), days = days, hour = time.hour, minute = time.minute, enabled = true)) },
                enabled = label.isNotBlank() && days.isNotEmpty(),
                modifier = Modifier.testTag("reminder_save"),
            ) { Text("Save", color = if (label.isNotBlank() && days.isNotEmpty()) Palette.Text else Palette.TextFaint) }
        },
        dismissButton = {
            Row {
                if (initial.id != 0L) TextButton(onClick = onDelete, modifier = Modifier.testTag("reminder_delete")) {
                    Text("Delete", color = Palette.Red)
                }
                TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextDim) }
            }
        },
    )
}

/** One letter for the eye, the full day name for screen readers. */
@Composable
private fun DayChip(day: DayOfWeek, on: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(10.dp))
            .background(if (on) Palette.Text else Palette.SurfaceHigh)
            .toggleable(on, role = Role.Checkbox) { onToggle() }
            .testTag("day_${day.name}"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
            Modifier.semantics { contentDescription = day.getDisplayName(TextStyle.FULL, Locale.getDefault()) },
            style = MaterialTheme.typography.labelLarge,
            color = if (on) Palette.Black else Palette.Text,
        )
    }
}

fun formatTime(hour: Int, minute: Int, is24h: Boolean): String =
    LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a"))

fun formatDays(days: Set<DayOfWeek>): String = when {
    days.size == 7 -> "Every day"
    days == setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) -> "Weekends"
    days.size == 5 && DayOfWeek.SATURDAY !in days && DayOfWeek.SUNDAY !in days -> "Weekdays"
    else -> days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}
