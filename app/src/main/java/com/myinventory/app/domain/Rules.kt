package com.myinventory.app.domain

import java.time.LocalDate
import java.time.LocalDateTime

private val SHOPPING_STATUSES = setOf(Status.LOW, Status.OUT)

val Item.needsBuying: Boolean get() = status in SHOPPING_STATUSES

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
    return when {
        items.isEmpty() -> "No items yet"
        parts.isEmpty() -> "All stocked up"
        else -> parts.joinToString(" · ")
    }
}

fun shareText(items: List<Item>): String {
    val list = shoppingList(items)
    if (list.isEmpty()) return "Shopping list\n\nNothing to buy"
    val body = list.groupBy { it.location }.entries.joinToString("\n\n") { (loc, its) ->
        loc.label + "\n" + its.joinToString("\n") { item ->
            val qty = item.quantity?.let { ", $it left" } ?: ""
            "• ${item.name} (${item.status.label.lowercase()}$qty)"
        }
    }
    return "Shopping list\n\n$body"
}

/** The three shortcut tiles at the top of Inventory. */
enum class QuickFilter(val label: String) {
    TO_BUY("To buy"),
    USE_FIRST("Use first"),
    CHECK_DUE("Check due"),
}

fun QuickFilter.matches(item: Item, today: LocalDate): Boolean = when (this) {
    QuickFilter.TO_BUY -> item.status in SHOPPING_STATUSES
    QuickFilter.USE_FIRST -> item.status == Status.USE_FIRST
    QuickFilter.CHECK_DUE -> isCheckDue(item, today)
}

fun QuickFilter.count(items: List<Item>, today: LocalDate): Int = items.count { matches(it, today) }

fun filterItems(items: List<Item>, filter: QuickFilter?, query: String, today: LocalDate): List<Item> {
    val q = query.trim()
    return items.filter { (filter == null || filter.matches(it, today)) && (q.isEmpty() || it.name.contains(q, ignoreCase = true)) }
}

/** Items grouped in location display order, alphabetical inside each group. */
fun groupByLocation(items: List<Item>): List<Pair<Location, List<Item>>> =
    Location.entries.mapNotNull { loc ->
        items.filter { it.location == loc }.sortedBy { it.name.lowercase() }.takeIf { it.isNotEmpty() }?.let { loc to it }
    }

private val DAY_MONTH = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH)
private val DAY_MONTH_YEAR = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)

/** "1 Aug" this year, "1 Aug 2027" otherwise, so dates in other years can't be mistaken for this year's (bug 5). */
fun displayDate(date: LocalDate, today: LocalDate): String =
    date.format(if (date.year == today.year) DAY_MONTH else DAY_MONTH_YEAR)

/** v1.0 had no limit; 100 keeps any realistic existing name intact through edit and import. */
const val MAX_NAME_LENGTH = 100
const val MAX_QUANTITY_LENGTH = 40

private val WHITESPACE = Regex("\\s+")

/** Cuts [s] to at most [max] characters without splitting an emoji. */
fun capCodePoints(s: String, max: Int): String =
    if (s.codePointCount(0, s.length) <= max) s else s.substring(0, s.offsetByCodePoints(0, max))

/** Trims, collapses whitespace (including pasted newlines) and caps length without splitting an emoji. */
private fun clean(raw: String?, max: Int): String? {
    val s = raw?.replace(WHITESPACE, " ")?.trim().orEmpty()
    if (s.isEmpty()) return null
    return capCodePoints(s, max).trim()
}

fun normalizeQuantity(raw: String?): String? = clean(raw, MAX_QUANTITY_LENGTH)

/** The form every item is stored in. An Out item has nothing left, so its quantity is dropped. */
fun Item.normalized(): Item = copy(
    name = clean(name, MAX_NAME_LENGTH).orEmpty(),
    quantity = if (status == Status.OUT) null else normalizeQuantity(quantity),
)
