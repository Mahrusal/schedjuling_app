package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "reminder_contacts")
data class ReminderContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val whatsappNumber: String = "",
    val telegramUsername: String = "",
    val telegramChatId: String = "",
    val category: ContactCategory = ContactCategory.TEAM,
    val notes: String = "",
    val hasConsent: Boolean = false,
    val consentNote: String = "",
    val consentUpdatedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val hasWhatsApp: Boolean get() = whatsappNumber.filter { it.isDigit() }.length >= 7
    val hasTelegram: Boolean get() = telegramUsername.trim().isNotEmpty() || telegramChatId.trim().isNotEmpty()
    val normalizedWhatsappDigits: String get() = whatsappNumber.filter { it.isDigit() }
    val normalizedTelegramHandle: String get() = telegramUsername.trim().removePrefix("@")
    val telegramDisplay: String
        get() = when {
            normalizedTelegramHandle.isNotEmpty() -> "@$normalizedTelegramHandle"
            telegramChatId.trim().isNotEmpty() -> "ID: ${telegramChatId.trim()}"
            else -> ""
        }
}

@Entity(
    tableName = "tasks",
    indices = [Index("parentScheduleId")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: String = "Work",
    val dueDateMillis: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val parentScheduleId: Long? = null,
    val parentTaskTitle: String? = null,
    val activityNotes: String = "",
    val isFollowUp: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: ScheduleCategory = ScheduleCategory.MEETING,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val location: String = "",
    val activityNotes: String = "",
    val completionReport: String = "",
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val templateStyle: MessageTemplateStyle = MessageTemplateStyle.CONCISE,
    val leadTimeMinutes: Int = 30,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "schedule_recipients",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ReminderContactEntity::class,
            parentColumns = ["id"],
            childColumns = ["contactId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("scheduleId"), Index("contactId")]
)
data class ScheduleRecipientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long,
    val contactId: Long?,
    val isSelf: Boolean = false,
    val channel: ReminderChannel,
    val recipientNameSnapshot: String,
    val recipientTargetSnapshot: String,
    val leadTimeMinutes: Int = 30,
    val customNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminder_logs",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("scheduleId"), Index("contactId"), Index("status")]
)
data class ReminderLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long? = null,
    val taskId: Long? = null,
    val contactId: Long? = null,
    val isSelf: Boolean = false,
    val recipientName: String,
    val recipientTarget: String,
    val channel: ReminderChannel,
    val eventTitle: String,
    val eventDateTimeMillis: Long,
    val eventLocation: String = "",
    val eventNotes: String = "",
    val scheduledForMillis: Long,
    val messageBody: String,
    val status: ReminderStatus = ReminderStatus.PENDING,
    val consentVerified: Boolean = false,
    val sentAtMillis: Long? = null,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class ScheduleWithRecipients(
    @Embedded val schedule: ScheduleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "scheduleId"
    )
    val recipients: List<ScheduleRecipientEntity>
)
