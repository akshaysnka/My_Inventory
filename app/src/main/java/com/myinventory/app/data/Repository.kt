package com.myinventory.app.data

import com.myinventory.app.domain.DEFAULT_ITEMS
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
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
    suspend fun reminder(id: Long): Reminder? = reminderDao.get(id)?.toDomain()

    suspend fun setStatus(id: Long, status: Status) = itemDao.setStatus(id, status.name, now())
    suspend fun markAllBought() =
        itemDao.setStatusWhere(listOf(Status.LOW.name, Status.OUT.name), Status.ENOUGH.name, now())
    suspend fun setCheckDate(id: Long, date: LocalDate?) = itemDao.setCheckDate(id, date?.toString(), now())

    /** Inserts when id == 0, otherwise updates. Returns the item id. */
    suspend fun saveItem(item: Item): Long =
        if (item.id == 0L) itemDao.insert(item.toEntity(now())) else item.id.also { itemDao.update(item.toEntity(now())) }

    suspend fun deleteItem(id: Long) = itemDao.delete(id)

    suspend fun deleteAllItems() = itemDao.deleteAll()

    suspend fun resetInventory() = db.withTransaction {
        itemDao.deleteAll()
        itemDao.insertAll(DEFAULT_ITEMS.map { it.toEntity(now()) })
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
