package com.mb.mylove.ui.common

import androidx.annotation.StringRes
import com.mb.mylove.R
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.PersonType

/** What each kind of person is called in the app: Love, Crush, Bestie. */
@StringRes
fun PersonType.label(): Int = when (this) {
    PersonType.PARTNER -> R.string.type_love
    PersonType.CRUSH -> R.string.type_crush
    PersonType.BESTIE -> R.string.type_bestie
}

@StringRes
fun PersonType.groupLabel(): Int = when (this) {
    PersonType.PARTNER -> R.string.type_love
    PersonType.CRUSH -> R.string.group_crushes
    PersonType.BESTIE -> R.string.group_besties
}

/** Pet names offered for each kind of person. They are kept in English in every language. */
fun PersonType.petNames(): List<String> = when (this) {
    PersonType.PARTNER -> listOf("Love", "Pookie", "Bae", "Babe", "Boo", "Baby", "Honey")
    PersonType.CRUSH -> listOf("Crush", "Cutie", "The One", "Secret")
    PersonType.BESTIE -> listOf("Bestie", "BFF", "Bro", "Sis", "Buddy")
}

@StringRes
fun DateType.label(): Int = when (this) {
    DateType.MY_BIRTHDAY -> R.string.date_my_birthday
    DateType.THEIR_BIRTHDAY -> R.string.date_their_birthday
    DateType.FIRST_MET -> R.string.date_first_met
    DateType.FIRST_DATE -> R.string.date_first_date
    DateType.TOGETHER_SINCE -> R.string.date_together_since
    DateType.PROPOSAL -> R.string.date_proposal
    DateType.ANNIVERSARY -> R.string.date_anniversary
    DateType.WEDDING -> R.string.date_wedding
    DateType.CUSTOM -> R.string.date_custom
}

/** The moods offered by the Vibe Check. Stored as the emoji itself. */
val Moods: List<String> = listOf("😍", "😊", "😌", "😐", "🥱", "😔", "😢", "😠")
