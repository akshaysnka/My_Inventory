package com.myinventory.app.domain

import java.time.LocalDate
import java.time.LocalDateTime

private val SHOPPING_STATUSES = setOf(Status.LOW, Status.OUT)

/** Anything marked Low or Out, grouped by location, Out before Low, then alphabetical. */
fun shoppingList(items: List<Item>): List<Item> =
    items.filter { it.status in SHOPPING_STATUSES }
        .sortedWith(
            compareBy<Item> { it.location.ordinal }
                .thenBy { if (it.status == Status.OUT) 0 else 1 }
                .thenBy { it.name.lowercase() },
        )

fun isCheckDue(item: Item, today: LocalDate): Boolean =
    item.checkDate?.let { !it.isAfter(today) } ?: false

/** Use-first items and items whose check date has arrived. Due checks first (oldest first), then use-first. */
fun attention(items: List<Item>, today: LocalDate): List<Item> =
    items.filter { it.status == Status.USE_FIRST || isCheckDue(it, today) }
        .sortedWith(
            compareBy<Item> { if (isCheckDue(it, today)) 0 else 1 }
                .thenBy { if (isCheckDue(it, today)) it.checkDate else null }
                .thenBy { it.name.lowercase() },
        )

/** Next time this reminder should fire strictly after [now], or null if it never will. */
fun nextTrigger(reminder: Reminder, now: LocalDateTime): LocalDateTime? {
    if (!reminder.enabled || reminder.days.isEmpty()) return null
    for (offset in 0L..7L) {
        val date = now.toLocalDate().plusDays(offset)
        if (date.dayOfWeek !in reminder.days) continue
        val candidate = date.atTime(reminder.hour, reminder.minute)
        if (candidate.isAfter(now)) return candidate
    }
    return null
}

fun summary(items: List<Item>, today: LocalDate): String {
    val toBuy = items.count { it.status in SHOPPING_STATUSES }
    val useFirst = items.count { it.status == Status.USE_FIRST }
    val checks = items.count { isCheckDue(it, today) }
    val parts = buildList {
        if (toBuy > 0) add("$toBuy to buy")
        if (useFirst > 0) add("$useFirst to use first")
        if (checks > 0) add("$checks check due")
    }
    return if (parts.isEmpty()) "All stocked up" else parts.joinToString(" · ")
}

fun shareText(items: List<Item>): String {
    val list = shoppingList(items)
    if (list.isEmpty()) return "Shopping list\n\nNothing to buy"
    val body = list.groupBy { it.location }.entries.joinToString("\n\n") { (loc, its) ->
        loc.label + "\n" + its.joinToString("\n") { "• ${it.name} (${it.status.label.lowercase()})" }
    }
    return "Shopping list\n\n$body"
}

fun filterItems(items: List<Item>, status: Status?, query: String): List<Item> {
    val q = query.trim()
    return items.filter { (status == null || it.status == status) && (q.isEmpty() || it.name.contains(q, ignoreCase = true)) }
}

/** Items grouped in location display order, alphabetical inside each group. */
fun groupByLocation(items: List<Item>): List<Pair<Location, List<Item>>> =
    Location.entries.mapNotNull { loc ->
        items.filter { it.location == loc }.sortedBy { it.name.lowercase() }.takeIf { it.isNotEmpty() }?.let { loc to it }
    }
