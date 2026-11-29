package com.mb.mylove.ui.vibe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.R
import com.mb.mylove.data.DayRepository
import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.DayLogEntity
import com.mb.mylove.data.db.JournalDao
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.db.PersonEntity
import com.mb.mylove.data.remote.Session
import com.mb.mylove.data.db.PersonType
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.domain.DateMath
import com.mb.mylove.domain.QuestionPicker
import com.mb.mylove.services.dateTitle
import com.mb.mylove.ui.common.Avatar
import com.mb.mylove.ui.common.Moods
import com.mb.mylove.ui.common.SectionCard
import com.mb.mylove.ui.common.formatMedium
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpcomingDate(val date: DateEntity, val petName: String?, val next: LocalDate, val daysAway: Long)

data class VibeState(
    val loading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val today: LocalDate = LocalDate.now(),
    /** The partner if there is one, otherwise the first person added. */
    val person: PersonEntity? = null,
    val daysTogether: Long? = null,
    val log: DayLogEntity? = null,
    val journaledToday: Boolean = false,
    val upcoming: List<UpcomingDate> = emptyList(),
)

@HiltViewModel
class VibeViewModel @Inject constructor(
    prefs: UserPrefs,
    personDao: PersonDao,
    dateDao: DateDao,
    journalDao: JournalDao,
    private val days: DayRepository,
) : ViewModel() {
    private val today: LocalDate = LocalDate.now()

    val state: StateFlow<VibeState> = combine(
        prefs.settings,
        personDao.observeAll(),
        dateDao.observeAll(),
        days.observe(today.toEpochDay()),
        journalDao.observeCountOn(today.toEpochDay()),
    ) { settings, people, dates, log, journalCount ->
        val person = people.firstOrNull { it.type == PersonType.PARTNER } ?: people.firstOrNull()
        val since = person?.takeIf { it.type == PersonType.PARTNER }?.let { partner ->
            dates.firstOrNull { it.personId == partner.id && it.type == DateType.TOGETHER_SINCE }
        }
        val petNames = people.associate { it.id to it.petName }
        val upcoming = dates.mapNotNull { date ->
            val next = DateMath.nextOccurrence(LocalDate.ofEpochDay(date.epochDay), date.repeatsYearly, today) ?: return@mapNotNull null
            UpcomingDate(date, date.personId?.let(petNames::get), next, DateMath.daysUntil(LocalDate.ofEpochDay(date.epochDay), date.repeatsYearly, today) ?: 0)
        }.sortedBy { it.daysAway }.take(3)
        VibeState(
            loading = false,
            settings = settings,
            today = today,
            person = person,
            daysTogether = since?.let { DateMath.daysTogether(LocalDate.ofEpochDay(it.epochDay), today) },
            log = log,
            journaledToday = journalCount > 0,
            upcoming = upcoming,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VibeState())

    fun setMood(mood: String) = viewModelScope.launch { days.setMood(today.toEpochDay(), mood) }

    fun setAnswer(answer: String) = viewModelScope.launch { days.setAnswer(today.toEpochDay(), answer) }
}

/** The first tab: how things are, what today asks of you, and what is coming up. */
@Composable
fun VibeScreen(
    onOpenMe: () -> Unit,
    onOpenCheckin: () -> Unit,
    onOpenJournal: () -> Unit,
    onAddDate: () -> Unit,
    onOpenCalendar: () -> Unit,
    onSignIn: () -> Unit,
    session: Session,
    viewModel: VibeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    var answering by remember { mutableStateOf(false) }
    val questions = stringArrayResource(R.array.questions)
    val question = questions[QuestionPicker.indexFor(state.today, questions.size)]

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top bar: your photo opens the Me tab.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(state.settings.name, state.settings.photoPath, modifier = Modifier.clickable(onClick = onOpenMe))
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        CoupleCard(state)

        InviteCard(session, onOpen = onSignIn)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onOpenJournal, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.tab_journal)) }
            OutlinedButton(onClick = onAddDate, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.add_date)) }
        }

        SectionCard(title = stringResource(R.string.today)) {
            val checkinDone = state.log?.met != null && state.log?.feltLoved != null
            TodayRow(stringResource(R.string.daily_checkin), checkinDone, onClick = onOpenCheckin)
            TodayRow(
                stringResource(R.string.question_of_the_day),
                state.log?.answer != null,
                supporting = question,
                onClick = { answering = true },
            )
            TodayRow(stringResource(R.string.vibe_check), state.log?.mood != null, supporting = state.log?.mood)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Moods.forEach { mood ->
                    Text(
                        mood,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.clickable { viewModel.setMood(mood) }.padding(4.dp),
                    )
                }
            }
            TodayRow(stringResource(R.string.journal_today), state.journaledToday, onClick = onOpenJournal)
        }

        if (state.upcoming.isNotEmpty()) {
            val context = LocalContext.current
            SectionCard(title = stringResource(R.string.coming_up), onClick = onOpenCalendar) {
                state.upcoming.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dateTitle(context, item.date, item.petName), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                item.next.formatMedium(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            if (item.daysAway == 0L) {
                                stringResource(R.string.today)
                            } else {
                                pluralStringResource(R.plurals.in_days, item.daysAway.toInt(), item.daysAway.toInt())
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (answering) {
        var text by remember { mutableStateOf(state.log?.answer.orEmpty()) }
        AlertDialog(
            onDismissRequest = { answering = false },
            title = { Text(question) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(500) },
                    label = { Text(stringResource(R.string.your_answer)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setAnswer(text)
                    answering = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { answering = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun CoupleCard(state: VibeState) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(state.settings.name, state.settings.photoPath, size = 56.dp)
            val person = state.person
            if (person != null) {
                Spacer(Modifier.width(8.dp))
                Avatar(person.name, person.photoPath, size = 56.dp)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    if (person != null) {
                        stringResource(R.string.you_and_person, state.settings.name, person.petName)
                    } else {
                        state.settings.name
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                val days = state.daysTogether
                if (days != null) {
                    Text(stringResource(R.string.day_n_together, days), color = MaterialTheme.colorScheme.primary)
                } else if (person == null) {
                    Text(stringResource(R.string.add_your_person_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TodayRow(label: String, done: Boolean, supporting: String? = null, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            contentDescription = stringResource(if (done) R.string.done else R.string.not_done),
            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The invite card: sign in, then your Love ID or who you are waiting for. Hidden once linked. */
@Composable
private fun InviteCard(session: Session, onOpen: () -> Unit) {
    when (session) {
        Session.Loading, is Session.Linked -> Unit
        Session.Local -> SectionCard(title = stringResource(R.string.invite_title)) {
            Text(stringResource(R.string.invite_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onOpen) { Text(stringResource(R.string.sign_in)) }
        }
        Session.SettingUp -> SectionCard(title = stringResource(R.string.invite_title), onClick = onOpen) {
            Text(stringResource(R.string.setting_up_account), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        is Session.SignedIn -> SectionCard(title = stringResource(R.string.invite_title), onClick = onOpen) {
            val incoming = session.incoming.firstOrNull()
            val outgoing = session.outgoing
            when {
                incoming != null -> Text(stringResource(R.string.wants_to_link, incoming.fromName.ifBlank { stringResource(R.string.someone) }), fontWeight = FontWeight.SemiBold)
                outgoing != null -> Text(stringResource(R.string.waiting_for_code, outgoing.toLoveId))
                else -> Text(stringResource(R.string.your_love_id) + ": " + session.me.loveId, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onClick = onOpen) { Text(stringResource(R.string.open_account)) }
        }
    }
}
