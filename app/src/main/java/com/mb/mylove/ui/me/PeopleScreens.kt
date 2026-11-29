package com.mb.mylove.ui.me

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.R
import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.JournalDao
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.db.PersonEntity
import com.mb.mylove.data.db.PersonType
import com.mb.mylove.data.photos.PhotoStore
import com.mb.mylove.services.dateTitle
import com.mb.mylove.ui.common.Avatar
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.PetNamePicker
import com.mb.mylove.ui.common.SectionCard
import com.mb.mylove.ui.common.formatMedium
import com.mb.mylove.ui.common.groupLabel
import com.mb.mylove.ui.common.label
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PeopleViewModel @Inject constructor(
    private val personDao: PersonDao,
    private val dateDao: DateDao,
    private val journalDao: JournalDao,
    private val photos: PhotoStore,
) : ViewModel() {

    val people: StateFlow<List<PersonEntity>> =
        personDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun person(id: Long): Flow<PersonEntity?> = personDao.observe(id)

    fun dates(personId: Long): Flow<List<DateEntity>> = dateDao.observeForPerson(personId)

    fun add(type: PersonType, name: String, petName: String, onDone: (Long) -> Unit) = viewModelScope.launch {
        // There is only ever one partner record; a second "Love" is not offered by the UI, and is refused here too.
        if (type == PersonType.PARTNER && personDao.getPartner() != null) return@launch
        onDone(personDao.insert(PersonEntity(type = type, name = name.trim(), petName = petName.trim().ifEmpty { name.trim() })))
    }

    fun update(person: PersonEntity, petName: String, notes: String) = viewModelScope.launch {
        personDao.update(person.copy(petName = petName.trim().ifEmpty { person.name }, notes = notes))
    }

    /** Deletes the person together with their dates, their journal and every photo in it. */
    fun delete(person: PersonEntity, onDone: () -> Unit) = viewModelScope.launch {
        journalDao.getForPerson(person.id).forEach { entry ->
            photos.delete(entry.photo1)
            photos.delete(entry.photo2)
        }
        journalDao.deleteForPerson(person.id)
        dateDao.deleteForPerson(person.id)
        photos.delete(person.photoPath)
        personDao.delete(person)
        onDone()
    }

    /**
     * "We're together now": the crush becomes the partner, keeping their dates and journal.
     * Refused when a partner record already exists.
     */
    fun makePartner(person: PersonEntity, since: LocalDate) = viewModelScope.launch {
        if (person.type != PersonType.CRUSH || personDao.getPartner() != null) return@launch
        personDao.update(person.copy(type = PersonType.PARTNER, petName = if (person.petName == "Crush") "Love" else person.petName))
        dateDao.insert(DateEntity(personId = person.id, type = DateType.TOGETHER_SINCE, epochDay = since.toEpochDay(), shared = true))
    }
}

@Composable
fun PeopleScreen(onBack: () -> Unit, onOpenPerson: (Long) -> Unit, onAddPerson: () -> Unit, viewModel: PeopleViewModel = hiltViewModel()) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    Scaffold(topBar = { BackTopBar(stringResource(R.string.my_people), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PersonType.entries.forEach { type ->
                val group = people.filter { it.type == type }
                if (group.isNotEmpty()) {
                    Text(stringResource(type.groupLabel()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    group.forEach { person ->
                        SectionCard(onClick = { onOpenPerson(person.id) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(person.name, person.photoPath)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(person.petName, style = MaterialTheme.typography.titleMedium)
                                    Text(person.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            if (people.isEmpty()) {
                Text(stringResource(R.string.people_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onAddPerson) { Text(stringResource(R.string.add_person)) }
            Text(
                stringResource(R.string.people_private),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AddPersonScreen(onBack: () -> Unit, onAdded: (Long) -> Unit, viewModel: PeopleViewModel = hiltViewModel()) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    val hasPartner = people.any { it.type == PersonType.PARTNER }
    var typeName by rememberSaveable { mutableStateOf(PersonType.CRUSH.name) }
    var name by rememberSaveable { mutableStateOf("") }
    var petName by rememberSaveable { mutableStateOf("") }
    val type = PersonType.valueOf(typeName)

    Scaffold(topBar = { BackTopBar(stringResource(R.string.add_person), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // A partner can be added here only while there is none; crushes and besties are unlimited.
                PersonType.entries.filter { it != PersonType.PARTNER || !hasPartner }.forEach { option ->
                    FilterChip(
                        selected = type == option,
                        onClick = {
                            typeName = option.name
                            petName = ""
                        },
                        label = { Text(stringResource(option.label())) },
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.their_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PetNamePicker(type, petName, { petName = it })
            Button(
                onClick = { viewModel.add(type, name, petName, onAdded) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

@Composable
fun PersonScreen(
    personId: Long,
    onBack: () -> Unit,
    onOpenJournal: (Long) -> Unit,
    onAddDate: (Long) -> Unit,
    viewModel: PeopleViewModel = hiltViewModel(),
) {
    val person by remember(personId) { viewModel.person(personId) }.collectAsStateWithLifecycle(null)
    val dates by remember(personId) { viewModel.dates(personId) }.collectAsStateWithLifecycle(emptyList())
    val people by viewModel.people.collectAsStateWithLifecycle()
    val current = person ?: return
    val context = LocalContext.current

    var petName by rememberSaveable(current.id) { mutableStateOf(current.petName) }
    var notes by rememberSaveable(current.id) { mutableStateOf(current.notes) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Keep the fields in step when the record changes underneath, for example after "We're together now".
    LaunchedEffect(current.petName) { petName = current.petName }

    Scaffold(
        topBar = {
            BackTopBar(current.name, onBack) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(current.name, current.photoPath, size = 72.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(current.name, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(current.type.label()), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            PetNamePicker(current.type, petName, { petName = it })
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { viewModel.update(current, petName, notes) },
                enabled = petName != current.petName || notes != current.notes,
            ) { Text(stringResource(R.string.save)) }

            OutlinedButton(onClick = { onOpenJournal(current.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.persons_journal, current.petName))
            }

            SectionCard(title = stringResource(R.string.their_dates)) {
                if (dates.isEmpty()) Text(stringResource(R.string.no_dates_yet), color = MaterialTheme.colorScheme.onSurfaceVariant)
                dates.forEach { date ->
                    Row {
                        Text(dateTitle(context, date, null), Modifier.weight(1f))
                        Text(LocalDate.ofEpochDay(date.epochDay).formatMedium(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = { onAddDate(current.id) }) { Text(stringResource(R.string.add_date)) }
            }

            val canBecomePartner = current.type == PersonType.CRUSH && people.none { it.type == PersonType.PARTNER }
            if (canBecomePartner) {
                Button(onClick = { viewModel.makePartner(current, LocalDate.now()) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.together_now))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_person_title, current.name)) },
            text = { Text(stringResource(R.string.delete_person_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(current, onBack)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
