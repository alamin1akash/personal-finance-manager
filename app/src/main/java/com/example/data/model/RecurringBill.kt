package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Calendar

enum class BillFrequency(val labelEn: String, val labelBn: String) {
    WEEKLY("Weekly", "সাপ্তাহিক"),
    MONTHLY("Monthly", "মাসিক"),
    YEARLY("Yearly", "বার্ষিক");

    companion object {
        fun fromString(raw: String): BillFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

@Entity(
    tableName = "recurring_bills",
    indices = [Index("nextDueDateMillis")]
)
data class RecurringBill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val titleBn: String = "",
    val amount: Double,
    val accountId: Long,
    val categoryId: Long? = null,
    val frequency: BillFrequency = BillFrequency.MONTHLY,
    val nextDueDateMillis: Long,
    val reminderDaysBefore: Int = 1,
    val isActive: Boolean = true,
    val lastPaidAt: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun displayTitle(isBn: Boolean): String = if (isBn && titleBn.isNotBlank()) titleBn else title

    /**
     * Advances [nextDueDateMillis] cleanly by one billing cycle (preserving day-of-month where possible).
     */
    fun computeNextDueDate(fromMillis: Long = nextDueDateMillis): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
        when (frequency) {
            BillFrequency.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            BillFrequency.MONTHLY -> cal.add(Calendar.MONTH, 1)
            BillFrequency.YEARLY -> cal.add(Calendar.YEAR, 1)
        }
        return cal.timeInMillis
    }

    /**
     * Returns calendar days until due date (negative = overdue, 0 = today).
     */
    fun daysUntilDue(nowMillis: Long = System.currentTimeMillis()): Int {
        val startNow = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startDue = Calendar.getInstance().apply {
            timeInMillis = nextDueDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return ((startDue - startNow) / (24L * 60L * 60L * 1000L)).toInt()
    }
}
