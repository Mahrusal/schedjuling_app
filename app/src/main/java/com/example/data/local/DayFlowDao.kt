package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

class DayFlowTypeConverters {
    @TypeConverter fun fromContactCategory(v: ContactCategory): String = v.name
    @TypeConverter fun toContactCategory(v: String): ContactCategory = runCatching { ContactCategory.valueOf(v) }.getOrDefault(ContactCategory.OTHER)

    @TypeConverter fun fromReminderChannel(v: ReminderChannel): String = v.name
    @TypeConverter fun toReminderChannel(v: String): ReminderChannel = runCatching { ReminderChannel.valueOf(v) }.getOrDefault(ReminderChannel.PERSONAL_NOTIFICATION)

    @TypeConverter fun fromReminderStatus(v: ReminderStatus): String = v.name
    @TypeConverter fun toReminderStatus(v: String): ReminderStatus = runCatching { ReminderStatus.valueOf(v) }.getOrDefault(ReminderStatus.PENDING)

    @TypeConverter fun fromTaskPriority(v: TaskPriority): String = v.name
    @TypeConverter fun toTaskPriority(v: String): TaskPriority = runCatching { TaskPriority.valueOf(v) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter fun fromScheduleCategory(v: ScheduleCategory): String = v.name
    @TypeConverter fun toScheduleCategory(v: String): ScheduleCategory = runCatching { ScheduleCategory.valueOf(v) }.getOrDefault(ScheduleCategory.MEETING)

    @TypeConverter fun fromTemplateStyle(v: MessageTemplateStyle): String = v.name
    @TypeConverter fun toTemplateStyle(v: String): MessageTemplateStyle = runCatching { MessageTemplateStyle.valueOf(v) }.getOrDefault(MessageTemplateStyle.CONCISE)
}

@Dao
interface DayFlowDao {

    // Contacts
    @Query("SELECT * FROM reminder_contacts ORDER BY name COLLATE NOCASE ASC")
    fun observeContacts(): Flow<List<ReminderContactEntity>>

    @Query("SELECT * FROM reminder_contacts ORDER BY name COLLATE NOCASE ASC")
    suspend fun getContactsOnce(): List<ReminderContactEntity>

    @Query("SELECT * FROM reminder_contacts WHERE id = :id")
    suspend fun getContactById(id: Long): ReminderContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ReminderContactEntity): Long

    @Update
    suspend fun updateContact(contact: ReminderContactEntity)

    @Delete
    suspend fun deleteContact(contact: ReminderContactEntity)

    @Query("SELECT COUNT(*) FROM reminder_contacts")
    suspend fun countContacts(): Int

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueDateMillis ASC, id DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE parentScheduleId = :scheduleId ORDER BY isCompleted ASC, dueDateMillis ASC")
    fun observeTasksForSchedule(scheduleId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun countTasks(): Int

    // Schedules & Recipients
    @Transaction
    @Query("SELECT * FROM schedules ORDER BY startTimeMillis ASC")
    fun observeSchedulesWithRecipients(): Flow<List<ScheduleWithRecipients>>

    @Transaction
    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getScheduleWithRecipients(id: Long): ScheduleWithRecipients?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: ScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: ScheduleEntity)

    @Query("SELECT COUNT(*) FROM schedules")
    suspend fun countSchedules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipients(recipients: List<ScheduleRecipientEntity>): List<Long>

    @Query("DELETE FROM schedule_recipients WHERE scheduleId = :scheduleId")
    suspend fun deleteRecipientsForSchedule(scheduleId: Long)

    @Transaction
    suspend fun saveScheduleAndRecipients(
        schedule: ScheduleEntity,
        recipients: List<ScheduleRecipientEntity>
    ): Long {
        val scheduleId = if (schedule.id == 0L) {
            insertSchedule(schedule)
        } else {
            updateSchedule(schedule)
            schedule.id
        }
        deleteRecipientsForSchedule(scheduleId)
        if (recipients.isNotEmpty()) {
            insertRecipients(recipients.map { it.copy(id = 0, scheduleId = scheduleId) })
        }
        return scheduleId
    }

    // Reminder History Logs
    @Query("SELECT * FROM reminder_logs ORDER BY scheduledForMillis DESC, id DESC")
    fun observeReminderLogs(): Flow<List<ReminderLogEntity>>

    @Query("SELECT * FROM reminder_logs WHERE status = :status ORDER BY scheduledForMillis ASC")
    suspend fun getLogsByStatus(status: ReminderStatus): List<ReminderLogEntity>

    @Query("SELECT * FROM reminder_logs WHERE id = :id")
    suspend fun getReminderLogById(id: Long): ReminderLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminderLog(log: ReminderLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminderLogs(logs: List<ReminderLogEntity>): List<Long>

    @Update
    suspend fun updateReminderLog(log: ReminderLogEntity)

    @Delete
    suspend fun deleteReminderLog(log: ReminderLogEntity)

    @Query("UPDATE reminder_logs SET status = :status, sentAtMillis = :sentAt, lastError = NULL WHERE id = :id")
    suspend fun updateReminderStatus(id: Long, status: ReminderStatus, sentAt: Long?)

    @Query("UPDATE reminder_logs SET status = :status, lastError = :error WHERE id = :id")
    suspend fun markReminderError(id: Long, status: ReminderStatus, error: String?)

    @Query("SELECT * FROM reminder_logs WHERE channel = 'PERSONAL_NOTIFICATION' AND status = 'SCHEDULED' AND scheduledForMillis > :nowMillis")
    suspend fun getFutureScheduledLocalReminders(nowMillis: Long): List<ReminderLogEntity>
}
