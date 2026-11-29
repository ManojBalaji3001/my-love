package com.mb.mylove.ui.checkin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.R
import com.mb.mylove.data.DayRepository
import com.mb.mylove.data.db.DayLogEntity
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.services.Analytics
import com.mb.mylove.services.CheckinQuestion
import com.mb.mylove.services.Events
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.SectionCard
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CheckinState(val liveApart: Boolean = false, val log: DayLogEntity? = null)

@HiltViewModel
class CheckinViewModel @Inject constructor(
    prefs: UserPrefs,
    private val days: DayRepository,
    private val analytics: Analytics,
) : ViewModel() {
    private val today = LocalDate.now().toEpochDay()

    val state: StateFlow<CheckinState> = combine(prefs.settings, days.observe(today)) { settings, log ->
        CheckinState(settings.liveApart, log)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckinState())

    fun answer(question: CheckinQuestion, yes: Boolean) = viewModelScope.launch {
        when (question) {
            CheckinQuestion.MET -> days.setMet(today, yes)
            CheckinQuestion.FELT_LOVED -> days.setFeltLoved(today, yes)
        }
        // The answer itself never leaves the phone; analytics learns only that a question was answered.
        analytics.log(Events.CHECKIN_ANSWERED, mapOf("question" to question.name))
    }
}

/**
 * The two daily questions. Both answers are private. Until the couple can link, a Yes to
 * "felt loved" is kept as a private mark; once Respect exists it will lead there instead.
 */
@Composable
fun CheckinScreen(onBack: () -> Unit, viewModel: CheckinViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { BackTopBar(stringResource(R.string.daily_checkin), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            QuestionCard(
                question = stringResource(if (state.liveApart) R.string.checkin_talk_question else R.string.checkin_meet_question),
                answer = state.log?.met,
                onAnswer = { viewModel.answer(CheckinQuestion.MET, it) },
            )
            QuestionCard(
                question = stringResource(R.string.checkin_love_question),
                answer = state.log?.feltLoved,
                onAnswer = { viewModel.answer(CheckinQuestion.FELT_LOVED, it) },
                noteWhenYes = stringResource(R.string.checkin_love_saved),
            )
            Text(
                stringResource(R.string.checkin_private),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuestionCard(question: String, answer: Boolean?, onAnswer: (Boolean) -> Unit, noteWhenYes: String? = null) {
    SectionCard(title = question) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnswerButton(stringResource(R.string.yes), selected = answer == true, modifier = Modifier.weight(1f)) { onAnswer(true) }
            AnswerButton(stringResource(R.string.no), selected = answer == false, modifier = Modifier.weight(1f)) { onAnswer(false) }
        }
        if (answer == true && noteWhenYes != null) {
            Text(noteWhenYes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AnswerButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(label) }
    }
}
