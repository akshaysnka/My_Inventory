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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ROUTINE = listOf(
    Triple("After grocery shopping", "Update purchased items", "1 min"),
    Triple("After meal prepping", "Mark depleted ingredients", "30 sec"),
    Triple("Before shopping", "Check your shopping list", "15 sec"),
    Triple("Every Sunday", "Review fridge and pantry", "3 min"),
)

private val TIPS = listOf(
    "Track availability, not exact quantities. Keep upkeep under a minute a day.",
    "Keep one fridge section for Use first items. Leftover carrots, beans and tomatoes? Plan sambar rice before buying more vegetables.",
    "Buy fresh vegetables for one meal-prep cycle at a time.",
    "Buy rice, dal and spices in bulk.",
    "Keep frozen vegetables as backup for busy university weeks.",
    "Set a check date on perishables and they'll be flagged when you open the app.",
)

@Composable
fun RoutineScreen(
    reminders: List<Reminder>,
    itemCount: Int,
    onDeleteAllItems: () -> Unit,
    onSaveReminder: (Reminder) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onResetInventory: () -> Unit,
    backupSection: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var notificationsOn by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsOn = it }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun save(r: Reminder) {
        if (r.enabled) ensureNotificationPermission()
        onSaveReminder(r)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp).testTag("routine")) {
        ScreenHeader("Routine", "Under a minute a day")

        SectionLabel("Reminders")
        if (!notificationsOn && reminders.any { it.enabled }) {
            Text(
                "Notifications are off. Tap to allow.",
                Modifier.fillMaxWidth().clickable {
                    if (Build.VERSION.SDK_INT >= 33) ensureNotificationPermission()
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }.padding(horizontal = 20.dp, vertical = 8.dp),
                color = Palette.Amber,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        reminders.forEachIndexed { i, r ->
            Row(
                Modifier.fillMaxWidth().clickable { editing = r }.padding(start = 20.dp, end = 12.dp).height(64.dp)
                    .testTag("reminder_${r.id}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(formatTime(r.hour, r.minute, DateFormat.is24HourFormat(context)), style = MaterialTheme.typography.titleMedium,
                        color = if (r.enabled) Palette.Text else Palette.TextFaint)
                    Text("${r.label} · ${formatDays(r.days)}", style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
                }
                Switch(
                    checked = r.enabled,
                    onCheckedChange = { save(r.copy(enabled = it)) },
                    modifier = Modifier.testTag("reminder_toggle_${r.id}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Palette.Black,
                        checkedTrackColor = Palette.Text,
                        uncheckedThumbColor = Palette.TextFaint,
                        uncheckedTrackColor = Palette.Black,
                        uncheckedBorderColor = Palette.Divider,
                    ),
                )
            }
            if (i < reminders.lastIndex) Hairline()
        }
        TextButton(
            onClick = { editing = Reminder(label = "Check inventory", days = setOf(DayOfWeek.SUNDAY), hour = 10, minute = 0) },
            modifier = Modifier.padding(start = 8.dp).testTag("add_reminder"),
        ) { Text("+ Add reminder", color = Palette.Text) }

        SectionLabel("Statuses")
        Status.entries.forEach { s ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(s.color, size = 10)
                Spacer(Modifier.width(14.dp))
                Text(s.label, Modifier.width(84.dp), style = MaterialTheme.typography.bodyLarge)
                Text(s.meaning, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
            }
        }
        Text(
            "Anything Low or Out appears on your shopping list.",
            Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint,
        )

        SectionLabel("Routine")
        ROUTINE.forEachIndexed { i, (whenText, what, time) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(whenText, style = MaterialTheme.typography.bodyLarge)
                    Text(what, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
                }
                Text(time, style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint, fontWeight = FontWeight.Medium)
            }
            if (i < ROUTINE.lastIndex) Hairline()
        }

        SectionLabel("Tips")
        TIPS.forEach { tip ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("—", color = Palette.TextFaint, modifier = Modifier.width(20.dp))
                Text(tip, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
            }
        }

        SectionLabel("Backup & export")
        Text(
            "Your list lives only on this phone and never syncs. Export a backup before reinstalling or switching phones.",
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint,
        )
        backupSection()
        SectionLabel("Danger zone")
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.padding(start = 8.dp).testTag("reset")) {
            Text("Reset groceries to defaults", color = Palette.Red)
        }
        TextButton(
            onClick = { confirmDeleteAll = true },
            enabled = itemCount > 0,
            modifier = Modifier.padding(start = 8.dp).testTag("delete_all"),
        ) { Text("Delete all items", color = if (itemCount > 0) Palette.Red else Palette.TextFaint) }
    }

    editing?.let { r ->
        ReminderEditor(
            initial = r,
            is24h = DateFormat.is24HourFormat(context),
            onDismiss = { editing = null },
            onSave = { save(it); editing = null },
            onDelete = { onDeleteReminder(r.id); editing = null },
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = Palette.Surface,
            title = { Text("Delete all items?") },
            text = {
                Text(
                    "All $itemCount items will be permanently removed. Reminders are kept. " +
                        "This can't be undone, but \"Reset groceries to defaults\" brings back the preloaded list.",
                    color = Palette.TextDim,
                )
            },
            confirmButton = {
                TextButton(onClick = { onDeleteAllItems(); confirmDeleteAll = false }, modifier = Modifier.testTag("confirm_delete_all")) {
                    Text("Delete all", color = Palette.Red)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAll = false }) { Text("Cancel", color = Palette.TextDim) } },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Palette.Surface,
            title = { Text("Reset groceries?") },
            text = { Text("Your item list and statuses go back to the defaults. Reminders are kept.", color = Palette.TextDim) },
            confirmButton = {
                TextButton(onClick = { onResetInventory(); confirmReset = false }, modifier = Modifier.testTag("confirm_reset")) {
                    Text("Reset", color = Palette.Red)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = Palette.TextDim) } },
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DayOfWeek.entries.forEach { d ->
                        val on = d in days
                        Pill(
                            d.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            on,
                            Modifier.testTag("day_${d.name}"),
                        ) { days = if (on) days - d else days + d }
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

fun formatTime(hour: Int, minute: Int, is24h: Boolean): String =
    LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a"))

fun formatDays(days: Set<DayOfWeek>): String = when {
    days.size == 7 -> "Every day"
    days == setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) -> "Weekends"
    days.size == 5 && DayOfWeek.SATURDAY !in days && DayOfWeek.SUNDAY !in days -> "Weekdays"
    else -> days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}
