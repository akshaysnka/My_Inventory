package com.myinventory.app.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LONG_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun markdownFileName(date: LocalDate) = "inventory-$date.md"

/** Escapes text so it shows literally in Markdown, including inside table cells. */
fun mdEscape(text: String): String = buildString {
    for (c in text.replace(Regex("\\s+"), " ").trim()) {
        when (c) {
            '\\', '*', '_', '[', ']', '#', '|', '`' -> append('\\').append(c)
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            else -> append(c)
        }
    }
}

/** The whole inventory as one Markdown document, meant for pasting into AI tools or notes. */
fun markdownReport(items: List<Item>, today: LocalDate): String = buildString {
    val count = items.size
    append("# Grocery inventory\n\n")
    append("_Exported ${today.format(LONG_DATE)} from the Inventory app · $count item${if (count == 1) "" else "s"}_\n\n")
    if (items.isEmpty()) {
        append("No items in the inventory.\n")
        return@buildString
    }
    append("**Summary:** ${summary(items, today)}\n\n")

    val toBuy = shoppingList(items)
    if (toBuy.isNotEmpty()) {
        append("## Shopping list (Low or Out)\n\n")
        toBuy.forEach { item ->
            val qty = item.quantity?.let { ", ${mdEscape(it)} left" } ?: ""
            append("- [ ] ${mdEscape(item.name)} — ${item.status.label}$qty (${item.location.label})\n")
        }
        append("\n")
    }

    val needs = attention(items, today)
    if (needs.isNotEmpty()) {
        append("## Needs attention\n\n")
        needs.forEach { item ->
            val why = buildList {
                if (item.status == Status.USE_FIRST) add("use first")
                if (isCheckDue(item, today)) add("check due ${item.checkDate!!.format(LONG_DATE)}")
            }.joinToString(", ")
            append("- ${mdEscape(item.name)} — $why\n")
        }
        append("\n")
    }

    groupByLocation(items).forEach { (loc, its) ->
        append("## ${loc.label} (${its.size})\n\n")
        append("| Item | Status | Quantity left | Check date |\n| --- | --- | --- | --- |\n")
        its.forEach { item ->
            val check = item.checkDate?.let { d -> d.format(LONG_DATE) + if (isCheckDue(item, today)) " (due)" else "" } ?: ""
            val cells = listOf(mdEscape(item.name), item.status.label, item.quantity?.let(::mdEscape) ?: "", check)
            append("| ").append(cells.joinToString(" | ")).append(" |\n")
        }
        append("\n")
    }

    append("## Status key\n\n")
    Status.entries.forEach { append("- ${it.label}: ${it.meaning}\n") }
}
