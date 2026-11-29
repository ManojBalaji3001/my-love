package com.mb.mylove.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** The kinds of people a user can keep records for. Shown in the app as Love, Crush and Bestie. */
enum class PersonType { PARTNER, CRUSH, BESTIE }

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: PersonType,
    val name: String,
    val petName: String,
    val photoPath: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

enum class DateType { MY_BIRTHDAY, THEIR_BIRTHDAY, FIRST_MET, FIRST_DATE, TOGETHER_SINCE, PROPOSAL, ANNIVERSARY, WEDDING, CUSTOM }

@Entity(tableName = "dates", indices = [Index("personId")])
data class DateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Null for dates that belong to the user alone, such as their own birthday. */
    val personId: Long? = null,
    val type: DateType,
    /** Only used when [type] is CUSTOM. */
    val title: String = "",
    val epochDay: Long,
    val repeatsYearly: Boolean = true,
    /** "Ours": shared with a linked partner once linking exists. Everything else stays private. */
    val shared: Boolean = false,
    val remind: Boolean = true,
)

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["personId", "epochDay"], unique = true)],
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val epochDay: Long,
    val text: String,
    val photo1: String? = null,
    val photo2: String? = null,
    /** Only meaningful in the partner journal, and only once the couple is linked. */
    val visibleToPartner: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** Everything a user records about one day: the two check-in answers, the Vibe Check and the daily answer. */
@Entity(tableName = "day_logs")
data class DayLogEntity(
    @PrimaryKey val epochDay: Long,
    val met: Boolean? = null,
    val feltLoved: Boolean? = null,
    val mood: String? = null,
    val answer: String? = null,
)
