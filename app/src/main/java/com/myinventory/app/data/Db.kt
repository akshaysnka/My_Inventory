package com.myinventory.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import com.myinventory.app.domain.DEFAULT_ITEMS
import com.myinventory.app.domain.DEFAULT_REMINDER
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String,
    val status: String,
    val checkDate: String?,
    val updatedAt: Long,
    /** Added in database version 2. */
    val quantity: String? = null,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    /** Bitmask: bit (dayOfWeek.value - 1) set when the reminder fires that day. */
    val days: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
)

fun ItemEntity.toDomain() = Item(
    id = id,
    name = name,
    location = runCatching { Location.valueOf(location) }.getOrDefault(Location.PANTRY),
    status = runCatching { Status.valueOf(status) }.getOrDefault(Status.ENOUGH),
    checkDate = checkDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    updatedAt = updatedAt,
    quantity = quantity,
)

fun Item.toEntity(now: Long = System.currentTimeMillis()) = ItemEntity(
    id = id, name = name.trim(), location = location.name, status = status.name,
    checkDate = checkDate?.toString(), updatedAt = now, quantity = quantity,
)

fun daysToMask(days: Set<DayOfWeek>) = days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }
fun maskToDays(mask: Int) = DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

fun ReminderEntity.toDomain() = Reminder(id, label, maskToDays(days), hour, minute, enabled)
fun Reminder.toEntity() = ReminderEntity(id, label.trim(), daysToMask(days), hour, minute, enabled)

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items")
    suspend fun getAll(): List<ItemEntity>

    @Query("SELECT COUNT(*) FROM items")
    suspend fun count(): Int

    @Insert suspend fun insert(item: ItemEntity): Long
    @Insert suspend fun insertAll(items: List<ItemEntity>)
    @Update suspend fun update(item: ItemEntity)

    @Query("UPDATE items SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, now: Long)

    @Query("UPDATE items SET status = :status, quantity = NULL, updatedAt = :now WHERE id = :id")
    suspend fun setStatusClearingQuantity(id: Long, status: String, now: Long)

    @Query("UPDATE items SET status = :status, quantity = NULL, updatedAt = :now WHERE status IN (:from)")
    suspend fun setStatusWhereClearingQuantity(from: List<String>, status: String, now: Long)

    @Query("UPDATE items SET checkDate = :date, updatedAt = :now WHERE id = :id")
    suspend fun setCheckDate(id: Long, date: String?, now: Long)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM items")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY hour, minute, id")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun get(id: Long): ReminderEntity?

    @Insert suspend fun insert(reminder: ReminderEntity): Long
    @Update suspend fun update(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Database(
    entities = [ItemEntity::class, ReminderEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun items(): ItemDao
    abstract fun reminders(): ReminderDao

    companion object {
        /** Seeds default groceries and the Sunday review reminder the first time the database is created. */
        val SEED = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                DEFAULT_ITEMS.forEach { item ->
                    db.insert("items", SQLiteDatabase.CONFLICT_NONE, ContentValues().apply {
                        put("name", item.name)
                        put("location", item.location.name)
                        put("status", item.status.name)
                        putNull("checkDate")
                        put("updatedAt", now)
                    })
                }
                val r = DEFAULT_REMINDER.toEntity()
                db.insert("reminders", SQLiteDatabase.CONFLICT_NONE, ContentValues().apply {
                    put("label", r.label)
                    put("days", r.days)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("enabled", if (r.enabled) 1 else 0)
                })
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "inventory.db").addCallback(SEED).build()
    }
}
