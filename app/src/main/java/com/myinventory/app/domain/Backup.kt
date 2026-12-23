package com.myinventory.app.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

const val BACKUP_APP = "Inventory"
const val BACKUP_FORMAT = 1
const val MAX_IMPORT_ITEMS = 5000
const val MAX_IMPORT_REMINDERS = 200
const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

const val NOT_A_BACKUP_EMPTY = "The file is empty."
const val NOT_A_BACKUP = "This isn't an Inventory backup file."
const val NEWER_FORMAT = "This backup was made by a newer version of Inventory. Update the app, then import it."

@Serializable
private data class BackupFileDto(
    val app: String? = null,
    val format: Int? = null,
    val exportedAt: String? = null,
    val items: List<BackupItemDto>? = null,
    val reminders: List<BackupReminderDto>? = null,
)

@Serializable
private data class BackupItemDto(
    val name: String? = null,
    val location: String? = null,
    val status: String? = null,
    val quantity: String? = null,
    val checkDate: String? = null,
)

@Serializable
private data class BackupReminderDto(
    val label: String? = null,
    val days: List<String>? = null,
    val time: String? = null,
    val enabled: Boolean? = null,
)

private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    explicitNulls = false
    coerceInputValues = true
}

sealed interface BackupResult {
    data class Ok(
        val items: List<Item>,
        val reminders: List<Reminder>,
        val exportedAt: LocalDateTime?,
        val warnings: List<String>,
    ) : BackupResult

    data class Failed(val message: String) : BackupResult
}

fun backupFileName(date: LocalDate) = "inventory-backup-$date.json"

fun encodeBackup(items: List<Item>, reminders: List<Reminder>, now: LocalDateTime): String =
    json.encodeToString(
        BackupFileDto.serializer(),
        BackupFileDto(
            app = BACKUP_APP,
            format = BACKUP_FORMAT,
            exportedAt = now.withNano(0).toString(),
            items = items.map {
                BackupItemDto(it.name, it.location.name, it.status.name, it.quantity, it.checkDate?.toString())
            },
            reminders = reminders.map {
                BackupReminderDto(
                    label = it.label,
                    days = it.days.sorted().map(DayOfWeek::name),
                    time = "%02d:%02d".format(it.hour, it.minute),
                    enabled = it.enabled,
                )
            },
        ),
    ) + "\n"

private fun key(s: String) = s.trim().uppercase().replace(Regex("[\\s-]+"), "_")

private inline fun <reified E : Enum<E>> parseEnum(raw: String?): E? =
    raw?.let { r -> enumValues<E>().firstOrNull { it.name == key(r) } }

private fun parseDay(raw: String): DayOfWeek? {
    val k = key(raw)
    if (k.length < 3) return null
    return DayOfWeek.entries.firstOrNull { it.name == k } ?: DayOfWeek.entries.firstOrNull { k.length == 3 && it.name.startsWith(k) }
}

private val TIME = Regex("^(\\d{1,2}):(\\d{2})$")

fun decodeBackup(text: String): BackupResult {
    if (text.isBlank()) return BackupResult.Failed(NOT_A_BACKUP_EMPTY)
    val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        ?: return BackupResult.Failed(NOT_A_BACKUP)
    val app = runCatching { root["app"]?.jsonPrimitive?.contentOrNull }.getOrNull()
    if (app != BACKUP_APP) return BackupResult.Failed(NOT_A_BACKUP)
    val format = runCatching { root["format"]?.jsonPrimitive?.intOrNull }.getOrNull() ?: BACKUP_FORMAT
    if (format > BACKUP_FORMAT) return BackupResult.Failed(NEWER_FORMAT)
    val dto = runCatching { json.decodeFromJsonElement(BackupFileDto.serializer(), root) }.getOrNull()
    val rawItems = dto?.items ?: return BackupResult.Failed(NOT_A_BACKUP)
    if (rawItems.size > MAX_IMPORT_ITEMS) {
        return BackupResult.Failed("Too many items (${rawItems.size}). The limit is $MAX_IMPORT_ITEMS.")
    }
    val rawReminders = dto.reminders.orEmpty()
    if (rawReminders.size > MAX_IMPORT_REMINDERS) {
        return BackupResult.Failed("Too many reminders (${rawReminders.size}). The limit is $MAX_IMPORT_REMINDERS.")
    }

    val warnings = mutableListOf<String>()
    val items = rawItems.mapNotNull { d ->
        val name = d.name?.replace(Regex("\\s+"), " ")?.trim()
        if (name.isNullOrEmpty()) {
            warnings += "Skipped an item with no name."
            return@mapNotNull null
        }
        val location = parseEnum<Location>(d.location) ?: Location.PANTRY.also {
            if (d.location != null) warnings += "“$name”: unknown place “${d.location}”, put in Pantry."
        }
        val status = parseEnum<Status>(d.status) ?: Status.ENOUGH.also {
            if (d.status != null) warnings += "“$name”: unknown status “${d.status}”, set to Enough."
        }
        val checkDate = d.checkDate?.let { raw ->
            runCatching { LocalDate.parse(raw.trim()) }.getOrNull()
                ?: null.also { warnings += "“$name”: couldn't read check date “$raw”, removed it." }
        }
        Item(name = name, location = location, status = status, checkDate = checkDate, quantity = d.quantity).normalized()
    }

    val reminders = rawReminders.mapNotNull { d ->
        val label = d.label?.replace(Regex("\\s+"), " ")?.trim().takeUnless { it.isNullOrEmpty() } ?: "Reminder"
        val match = d.time?.trim()?.let { TIME.matchEntire(it) }
        val hour = match?.groupValues?.get(1)?.toInt()
        val minute = match?.groupValues?.get(2)?.toInt()
        if (hour == null || minute == null || hour > 23 || minute > 59) {
            warnings += "Reminder “$label”: couldn't read time “${d.time}”, skipped it."
            return@mapNotNull null
        }
        val days = d.days.orEmpty().mapNotNull { raw ->
            parseDay(raw) ?: null.also { warnings += "Reminder “$label”: ignored unknown day “$raw”." }
        }.toSet()
        if (days.isEmpty()) {
            warnings += "Reminder “$label”: no days set, skipped it."
            return@mapNotNull null
        }
        Reminder(label = label, days = days, hour = hour, minute = minute, enabled = d.enabled ?: true)
    }

    val exportedAt = dto.exportedAt?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
    return BackupResult.Ok(items, reminders, exportedAt, warnings)
}
