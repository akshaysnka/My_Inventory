package com.myinventory.app.data

import com.myinventory.app.domain.DEFAULT_ITEMS
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import com.myinventory.app.domain.normalized
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import androidx.room.withTransaction

class Repository(
    private val db: AppDatabase,
    private val onRemindersChanged: (List<Reminder>) -> Unit = {},
) {
    private val itemDao = db.items()
    private val reminderDao = db.reminders()
    private fun now() = System.currentTimeMillis()

    val items: Flow<List<Item>> = itemDao.observeAll().map { list -> list.map { it.toDomain() } }
    val reminders: Flow<List<Reminder>> = reminderDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun allItems(): List<Item> = itemDao.getAll().map { it.toDomain() }
    suspend fun item(id: Long): Item? = itemDao.get(id)?.toDomain()

    /** Undo: writes [items] back as they were before the change, re-creating any that were deleted. */
    suspend fun restore(items: List<Item>) = itemDao.upsertAll(items.map { it.toEntity(now()) })
    suspend fun reminder(id: Long): Reminder? = reminderDao.get(id)?.toDomain()

    /** Marking an item Out means nothing is left, so any quantity note is cleared. */
    suspend fun setStatus(id: Long, status: Status) =
        if (status == Status.OUT) itemDao.setStatusClearingQuantity(id, status.name, now())
        else itemDao.setStatus(id, status.name, now())

    /** Bought: back to Enough, and the old "quantity left" no longer applies. */
    suspend fun markBought(id: Long) = itemDao.setStatusClearingQuantity(id, Status.ENOUGH.name, now())

    suspend fun markAllBought() =
        itemDao.setStatusWhereClearingQuantity(listOf(Status.LOW.name, Status.OUT.name), Status.ENOUGH.name, now())
    suspend fun setCheckDate(id: Long, date: LocalDate?) = itemDao.setCheckDate(id, date?.toString(), now())

    /** Inserts when id == 0, otherwise updates. Returns the item id. */
    suspend fun saveItem(item: Item): Long {
        val clean = item.normalized()
        require(clean.name.isNotEmpty()) { "Item name is empty" }
        return if (clean.id == 0L) itemDao.insert(clean.toEntity(now())) else clean.id.also { itemDao.update(clean.toEntity(now())) }
    }

    suspend fun deleteItem(id: Long) = itemDao.delete(id)

    suspend fun deleteAllItems() = itemDao.deleteAll()

    suspend fun resetInventory() = db.withTransaction {
        itemDao.deleteAll()
        itemDao.insertAll(DEFAULT_ITEMS.map { it.toEntity(now()) })
    }

    suspend fun allReminders(): List<Reminder> = reminderDao.getAll().map { it.toDomain() }

    /** Import: swap the whole list and all reminders in one transaction, then reschedule alarms. */
    suspend fun replaceAll(items: List<Item>, reminders: List<Reminder>) {
        db.withTransaction {
            itemDao.deleteAll()
            itemDao.insertAll(items.map { it.normalized().copy(id = 0).toEntity(now()) })
            reminderDao.deleteAll()
            reminders.forEach { reminderDao.insert(it.copy(id = 0).toEntity()) }
        }
        rescheduleAll()
    }

    suspend fun saveReminder(reminder: Reminder): Long {
        val id = if (reminder.id == 0L) reminderDao.insert(reminder.toEntity())
        else reminder.id.also { reminderDao.update(reminder.toEntity()) }
        rescheduleAll()
        return id
    }

    suspend fun deleteReminder(id: Long) {
        reminderDao.delete(id)
        rescheduleAll()
    }

    suspend fun rescheduleAll() = onRemindersChanged(reminderDao.getAll().map { it.toDomain() })
}
