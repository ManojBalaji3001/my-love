package com.mb.mylove.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mb.mylove.R
import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.db.PersonEntity
import com.mb.mylove.data.db.PersonType
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.domain.AgeRules
import com.mb.mylove.services.Analytics
import com.mb.mylove.services.Events
import com.mb.mylove.ui.common.DateField
import com.mb.mylove.ui.common.PetNamePicker
import com.mb.mylove.ui.common.label
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: UserPrefs,
    private val personDao: PersonDao,
    private val dateDao: DateDao,
    private val analytics: Analytics,
) : ViewModel() {

    /** Saves everything gathered during first launch. The person step may have been skipped. */
    fun finish(
        dateOfBirth: LocalDate,
        name: String,
        personType: PersonType?,
        personName: String,
        petName: String,
        since: LocalDate?,
    ) = viewModelScope.launch {
        prefs.setDob(dateOfBirth.toEpochDay())
        prefs.setName(name.trim())
        dateDao.insert(DateEntity(type = DateType.MY_BIRTHDAY, epochDay = dateOfBirth.toEpochDay()))
        if (personType != null && personName.isNotBlank()) {
            val personId = personDao.insert(
                PersonEntity(type = personType, name = personName.trim(), petName = petName.trim().ifEmpty { personName.trim() }),
            )
            if (since != null) {
                val isPartner = personType == PersonType.PARTNER
                dateDao.insert(
                    DateEntity(
                        personId = personId,
                        type = if (isPartner) DateType.TOGETHER_SINCE else DateType.FIRST_MET,
                        epochDay = since.toEpochDay(),
                        shared = isPartner,
                    ),
                )
            }
        }
        analytics.log(Events.ONBOARDING_COMPLETED, mapOf("person" to (personType?.name ?: "skipped")))
        prefs.completeOnboarding(LocalDate.now().toEpochDay())
    }
}

/** First launch: welcome, date of birth, about you, your person. */
@Composable
fun OnboardingFlow(viewModel: OnboardingViewModel = hiltViewModel()) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var dobDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var typeName by rememberSaveable { mutableStateOf(PersonType.PARTNER.name) }
    var personName by rememberSaveable { mutableStateOf("") }
    var petName by rememberSaveable { mutableStateOf("") }
    var sinceDay by rememberSaveable { mutableStateOf<Long?>(null) }

    BackHandler(enabled = step > 0) { step -= 1 }

    val today = LocalDate.now()
    val dob = dobDay?.let(LocalDate::ofEpochDay)
    val type = PersonType.valueOf(typeName)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (step) {
            0 -> {
                Spacer(Modifier.height(32.dp))
                Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.welcome_point_respect), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.welcome_point_wishes), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.welcome_point_story), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.welcome_private),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.get_started)) }
            }

            1 -> {
                Text(stringResource(R.string.dob_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.dob_explain), color = MaterialTheme.colorScheme.onSurfaceVariant)
                DateField(
                    stringResource(R.string.date_of_birth),
                    dob,
                    { dobDay = it.toEpochDay() },
                    maxDate = today,
                    openAt = today.minusYears(18),
                )
                val tooYoung = dob != null && !AgeRules.canUseApp(dob, today)
                if (tooYoung) {
                    Text(stringResource(R.string.dob_too_young), color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = { step = 2 },
                    enabled = dob != null && !tooYoung,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.next)) }
            }

            2 -> {
                Text(stringResource(R.string.about_you_title), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.your_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { step = 3 }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.next))
                }
            }

            else -> {
                Text(stringResource(R.string.your_person_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.your_person_explain), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersonType.entries.forEach { option ->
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
                    value = personName,
                    onValueChange = { personName = it.take(40) },
                    label = { Text(stringResource(R.string.their_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PetNamePicker(type, petName, { petName = it })
                DateField(
                    stringResource(if (type == PersonType.PARTNER) R.string.date_together_since else R.string.date_first_met),
                    sinceDay?.let(LocalDate::ofEpochDay),
                    { sinceDay = it.toEpochDay() },
                    maxDate = today,
                )
                Button(
                    onClick = { viewModel.finish(dob!!, name, type, personName, petName, sinceDay?.let(LocalDate::ofEpochDay)) },
                    enabled = personName.isNotBlank() && dob != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.done)) }
                TextButton(
                    onClick = { dob?.let { viewModel.finish(it, name, null, "", "", null) } },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.skip_for_now)) }
            }
        }
    }
}
