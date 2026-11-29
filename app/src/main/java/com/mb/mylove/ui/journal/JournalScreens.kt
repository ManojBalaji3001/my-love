package com.mb.mylove.ui.journal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.mb.mylove.R
import com.mb.mylove.data.db.JournalDao
import com.mb.mylove.data.db.JournalEntryEntity
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.db.PersonEntity
import com.mb.mylove.data.photos.PhotoStore
import com.mb.mylove.services.Analytics
import com.mb.mylove.services.Events
import com.mb.mylove.ui.common.Avatar
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.MonthCalendar
import com.mb.mylove.ui.common.SectionCard
import com.mb.mylove.ui.common.formatMedium
import com.mb.mylove.ui.common.label
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** How many photos one journal entry can hold. */
const val MAX_ENTRY_PHOTOS = 2

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val personDao: PersonDao,
    private val journalDao: JournalDao,
    private val photos: PhotoStore,
    private val analytics: Analytics,
) : ViewModel() {

    val people: StateFlow<List<PersonEntity>> =
        personDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun person(id: Long): Flow<PersonEntity?> = personDao.observe(id)

    fun entries(personId: Long): Flow<List<JournalEntryEntity>> = journalDao.observeForPerson(personId)

    suspend fun entry(personId: Long, epochDay: Long): JournalEntryEntity? = journalDao.get(personId, epochDay)

    suspend fun importPhoto(uri: android.net.Uri): String? = photos.import(uri)

    /**
     * Saves the entry for that person and day, replacing any earlier one. Photos that were on the
     * earlier entry but are no longer used are deleted from disk. An entry left with no text and
     * no photos is removed instead of saved.
     */
    fun save(personId: Long, epochDay: Long, text: String, photoPaths: List<String>, onDone: () -> Unit) =
        viewModelScope.launch {
            val existing = journalDao.get(personId, epochDay)
            listOfNotNull(existing?.photo1, existing?.photo2).filterNot { it in photoPaths }.forEach { photos.delete(it) }
            if (text.isBlank() && photoPaths.isEmpty()) {
                existing?.let { journalDao.delete(it) }
            } else {
                journalDao.upsert(
                    JournalEntryEntity(
                        id = existing?.id ?: 0,
                        personId = personId,
                        epochDay = epochDay,
                        text = text.trim(),
                        photo1 = photoPaths.getOrNull(0),
                        photo2 = photoPaths.getOrNull(1),
                        visibleToPartner = existing?.visibleToPartner ?: false,
                    ),
                )
                analytics.log(Events.JOURNAL_ENTRY_SAVED, mapOf("photos" to photoPaths.size.toString()))
            }
            onDone()
        }

    fun delete(personId: Long, epochDay: Long, onDone: () -> Unit) = viewModelScope.launch {
        journalDao.get(personId, epochDay)?.let { entry ->
            photos.delete(entry.photo1)
            photos.delete(entry.photo2)
            journalDao.delete(entry)
        }
        onDone()
    }

    /** Removes a photo that was picked in the editor but never saved with an entry. */
    fun discardUnsavedPhoto(path: String) = viewModelScope.launch { photos.delete(path) }
}

/** The Journal tab: one journal per person. */
@Composable
fun JournalsScreen(onOpenJournal: (Long) -> Unit, onAddPerson: () -> Unit, viewModel: JournalViewModel = hiltViewModel()) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.tab_journal), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (people.isEmpty()) {
            Text(stringResource(R.string.journal_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        people.forEach { person ->
            SectionCard(onClick = { onOpenJournal(person.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(person.name, person.photoPath)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            stringResource(R.string.persons_journal, person.petName),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${person.name} · ${stringResource(person.type.label())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        OutlinedButton(onClick = onAddPerson) { Text(stringResource(R.string.add_person)) }
        Text(
            stringResource(R.string.journal_local_only),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One person's journal: a month to pick a day from, "On this day", and the recent entries. */
@Composable
fun JournalScreen(personId: Long, onBack: () -> Unit, onOpenEntry: (Long) -> Unit, viewModel: JournalViewModel = hiltViewModel()) {
    val person by remember(personId) { viewModel.person(personId) }.collectAsStateWithLifecycle(null)
    val entries by remember(personId) { viewModel.entries(personId) }.collectAsStateWithLifecycle(emptyList())
    val today = remember { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val entryDays = remember(entries) { entries.map { LocalDate.ofEpochDay(it.epochDay) }.toSet() }
    val onThisDay = remember(entries) {
        entries.filter {
            val day = LocalDate.ofEpochDay(it.epochDay)
            day.year < today.year && day.month == today.month && day.dayOfMonth == today.dayOfMonth
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.persons_journal, person?.petName.orEmpty()), onBack) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { onOpenEntry(today.toEpochDay()) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (today in entryDays) R.string.edit_today else R.string.write_today))
            }
            SectionCard {
                MonthCalendar(
                    month = month,
                    onMonthChange = { month = it },
                    filledDays = entryDays,
                    dottedDays = emptySet(),
                    today = today,
                    onDayClick = { onOpenEntry(it.toEpochDay()) },
                    // Nobody can write about a day that has not happened yet.
                    isEnabled = { !it.isAfter(today) },
                )
            }
            if (onThisDay.isNotEmpty()) {
                SectionCard(title = stringResource(R.string.on_this_day)) {
                    onThisDay.forEach { EntryPreview(it) { onOpenEntry(it.epochDay) } }
                }
            }
            if (entries.isNotEmpty()) {
                SectionCard(title = stringResource(R.string.recent_entries)) {
                    entries.take(10).forEach { EntryPreview(it) { onOpenEntry(it.epochDay) } }
                }
            }
        }
    }
}

@Composable
private fun EntryPreview(entry: JournalEntryEntity, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp)) {
        Text(
            LocalDate.ofEpochDay(entry.epochDay).formatMedium(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (entry.text.isNotBlank()) {
            Text(entry.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Write or change the entry for one day: text and up to two photos. */
@Composable
fun EntryEditorScreen(personId: Long, epochDay: Long, onBack: () -> Unit, viewModel: JournalViewModel = hiltViewModel()) {
    var loaded by rememberSaveable { mutableStateOf(false) }
    var existed by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }
    var photoPaths by rememberSaveable { mutableStateOf(listOf<String>()) }
    // Paths that were already saved with the entry; anything else picked here is discarded on back.
    var savedPaths by rememberSaveable { mutableStateOf(listOf<String>()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(personId, epochDay) {
        if (!loaded) {
            viewModel.entry(personId, epochDay)?.let { entry ->
                existed = true
                text = entry.text
                photoPaths = listOfNotNull(entry.photo1, entry.photo2)
                savedPaths = photoPaths
            }
            loaded = true
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && photoPaths.size < MAX_ENTRY_PHOTOS) {
            scope.launch { viewModel.importPhoto(uri)?.let { photoPaths = photoPaths + it } }
        }
    }

    fun leaveWithoutSaving() {
        photoPaths.filterNot { it in savedPaths }.forEach(viewModel::discardUnsavedPhoto)
        onBack()
    }

    Scaffold(
        topBar = {
            BackTopBar(LocalDate.ofEpochDay(epochDay).formatMedium(), ::leaveWithoutSaving) {
                if (existed) {
                    IconButton(onClick = { viewModel.delete(personId, epochDay, onBack) }) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.entry_hint)) },
                minLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                photoPaths.forEach { path ->
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = stringResource(R.string.entry_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                        )
                        FilledTonalIconButton(
                            onClick = {
                                // A photo picked in this session and removed again was never saved; drop its file.
                                if (path !in savedPaths) viewModel.discardUnsavedPhoto(path)
                                photoPaths = photoPaths - path
                            },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Icon(Icons.Filled.Close, stringResource(R.string.remove_photo))
                        }
                    }
                }
                repeat(MAX_ENTRY_PHOTOS - photoPaths.size) { Spacer(Modifier.weight(1f)) }
            }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = photoPaths.size < MAX_ENTRY_PHOTOS,
            ) { Text(stringResource(R.string.add_photo, photoPaths.size, MAX_ENTRY_PHOTOS)) }
            Button(
                onClick = { viewModel.save(personId, epochDay, text, photoPaths, onBack) },
                enabled = loaded,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}
