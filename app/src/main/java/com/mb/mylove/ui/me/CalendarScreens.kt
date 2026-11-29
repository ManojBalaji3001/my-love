package com.mb.mylove.ui.me

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.R
import com.mb.mylove.services.Ads
import com.mb.mylove.ui.common.BannerAd
import com.mb.mylove.data.DayRepository
import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.JournalDao
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.db.PersonEntity
import com.mb.mylove.data.db.PersonType
import com.mb.mylove.domain.DateMath
import com.mb.mylove.services.dateTitle
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.DateField
import com.mb.mylove.ui.common.LabeledRow
import com.mb.mylove.ui.common.MonthCalendar
import com.mb.mylove.ui.common.SectionCard
import com.mb.mylove.ui.common.formatMedium
import com.mb.mylove.ui.common.label
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalendarState(
    val dates: List<DateEntity> = emptyList(),
    val people: List<PersonEntity> = emptyList(),
    val journalDays: Set<LocalDate> = emptySet(),
    val metDays: Set<LocalDate> = emptySet(),
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val dateDao: DateDao,
    personDao: PersonDao,
    journalDao: JournalDao,
    days: DayRepository,
) : ViewModel() {

    val state: StateFlow<CalendarState> = combine(
        dateDao.observeAll(),
        personDao.observeAll(),
        journalDao.observeAllDays(),
        days.observeAll(),
    ) { dates, people, journalDays, logs ->
        CalendarState(
            dates = dates,
            people = people,
            journalDays = journalDays.map(LocalDate::ofEpochDay).toSet(),
            metDays = logs.filter { it.met == true }.map { LocalDate.ofEpochDay(it.epochDay) }.toSet(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    fun add(date: DateEntity, onDone: () -> Unit) = viewModelScope.launch {
        dateDao.insert(date)
        onDone()
    }

    fun delete(date: DateEntity) = viewModelScope.launch { dateDao.delete(date) }
}

/** Every day in [month] on which one of the saved dates falls. */
internal fun occurrencesIn(month: YearMonth, dates: List<DateEntity>): Set<LocalDate> = dates.mapNotNull { saved ->
    val original = LocalDate.ofEpochDay(saved.epochDay)
    when {
        !saved.repeatsYearly -> original.takeIf { YearMonth.from(it) == month }
        original.month != month.month || original.year > month.year -> null
        else -> month.atDay(minOf(original.dayOfMonth, month.lengthOfMonth()))
    }
}.toSet()

@Composable
fun CalendarScreen(onBack: () -> Unit, onAddDate: () -> Unit, ads: Ads, viewModel: CalendarViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val context = LocalContext.current
    val petNames = remember(state.people) { state.people.associate { it.id to it.petName } }

    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.calendar), onBack) {
                IconButton(onClick = onAddDate) { Icon(Icons.Filled.Add, stringResource(R.string.add_date)) }
            }
        },
        bottomBar = { BannerAd(ads) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                MonthCalendar(
                    month = month,
                    onMonthChange = { month = it },
                    filledDays = occurrencesIn(month, state.dates),
                    dottedDays = state.journalDays + state.metDays,
                    today = today,
                    onDayClick = {},
                )
                Text(
                    stringResource(R.string.calendar_legend),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SectionCard(title = stringResource(R.string.saved_dates)) {
                if (state.dates.isEmpty()) Text(stringResource(R.string.no_dates_yet), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.dates
                    .sortedBy { DateMath.daysUntil(LocalDate.ofEpochDay(it.epochDay), it.repeatsYearly, today) ?: Long.MAX_VALUE }
                    .forEach { date ->
                        val original = LocalDate.ofEpochDay(date.epochDay)
                        val daysAway = DateMath.daysUntil(original, date.repeatsYearly, today)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(dateTitle(context, date, date.personId?.let(petNames::get)))
                                Text(
                                    when (daysAway) {
                                        null -> original.formatMedium()
                                        0L -> "${original.formatMedium()} · ${stringResource(R.string.today)}"
                                        else -> "${original.formatMedium()} · ${pluralStringResource(R.plurals.in_days, daysAway.toInt(), daysAway.toInt())}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.delete(date) }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                        }
                    }
            }
            Button(onClick = onAddDate) { Text(stringResource(R.string.add_date)) }
        }
    }
}

/** Add a date. [presetPersonId] is set when coming from a person's page. */
@Composable
fun AddDateScreen(presetPersonId: Long?, onBack: () -> Unit, viewModel: CalendarViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var typeName by rememberSaveable { mutableStateOf(DateType.THEIR_BIRTHDAY.name) }
    var personId by rememberSaveable { mutableStateOf(presetPersonId) }
    var title by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf<Long?>(null) }
    var yearly by rememberSaveable { mutableStateOf(true) }
    var ours by rememberSaveable { mutableStateOf(false) }
    var remind by rememberSaveable { mutableStateOf(true) }
    val type = DateType.valueOf(typeName)
    val person = state.people.firstOrNull { it.id == personId }
    // "My birthday" belongs to the user alone; every other type can be about a person.
    val needsPerson = type != DateType.MY_BIRTHDAY && type != DateType.CUSTOM
    val valid = day != null && (type != DateType.CUSTOM || title.isNotBlank()) && (!needsPerson || person != null)

    Scaffold(topBar = { BackTopBar(stringResource(R.string.add_date), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.date_kind), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateType.entries.forEach { option ->
                    FilterChip(selected = type == option, onClick = { typeName = option.name }, label = { Text(stringResource(option.label())) })
                }
            }
            if (type == DateType.CUSTOM) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text(stringResource(R.string.date_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (type != DateType.MY_BIRTHDAY) {
                Text(stringResource(R.string.date_person), style = MaterialTheme.typography.titleSmall)
                if (state.people.isEmpty()) {
                    Text(stringResource(R.string.people_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.people.forEach { option ->
                        FilterChip(
                            selected = personId == option.id,
                            onClick = { personId = if (personId == option.id && !needsPerson) null else option.id },
                            label = { Text(option.petName) },
                        )
                    }
                }
            }
            DateField(stringResource(R.string.date), day?.let(LocalDate::ofEpochDay), { day = it.toEpochDay() })
            LabeledRow(stringResource(R.string.repeats_yearly)) { Switch(checked = yearly, onCheckedChange = { yearly = it }) }
            LabeledRow(stringResource(R.string.remind_me)) { Switch(checked = remind, onCheckedChange = { remind = it }) }
            // Only a date about the partner can be "ours"; it is what gets shared once the couple is linked.
            if (person?.type == PersonType.PARTNER) {
                LabeledRow(stringResource(R.string.date_ours)) { Switch(checked = ours, onCheckedChange = { ours = it }) }
            }
            Button(
                onClick = {
                    viewModel.add(
                        DateEntity(
                            personId = if (type == DateType.MY_BIRTHDAY) null else personId,
                            type = type,
                            title = if (type == DateType.CUSTOM) title.trim() else "",
                            epochDay = day!!,
                            repeatsYearly = yearly,
                            shared = ours && person?.type == PersonType.PARTNER,
                            remind = remind,
                        ),
                        onBack,
                    )
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}
