package com.mb.mylove.ui.me

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.R
import com.mb.mylove.data.photos.PhotoStore
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.data.remote.Session
import com.mb.mylove.ui.common.Avatar
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.SectionCard
import com.mb.mylove.ui.common.formatMedium
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val prefs: UserPrefs,
    private val photos: PhotoStore,
) : ViewModel() {
    val settings: StateFlow<UserSettings> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun save(name: String, nickname: String, bio: String, gender: String, phone: String, onDone: () -> Unit) =
        viewModelScope.launch {
            prefs.setProfile(name.trim(), nickname.trim(), bio.trim(), gender.trim(), phone.trim())
            onDone()
        }

    fun setPhoto(uri: android.net.Uri) = viewModelScope.launch {
        val saved = photos.import(uri) ?: return@launch
        photos.delete(prefs.current().photoPath)
        prefs.setPhoto(saved)
    }
}

/** The Me tab: who you are, and the way into People, Calendar and Settings. */
@Composable
fun MeScreen(
    onEditProfile: () -> Unit,
    onPeople: () -> Unit,
    onCalendar: () -> Unit,
    onSettings: () -> Unit,
    onAccount: () -> Unit,
    session: Session,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(onClick = onEditProfile)) {
            Avatar(settings.name, settings.photoPath, size = 72.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(settings.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (settings.nickname.isNotBlank()) Text(settings.nickname, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (settings.bio.isNotBlank()) Text(settings.bio, style = MaterialTheme.typography.bodyMedium)
            }
        }
        OutlinedButton(onClick = onEditProfile) { Text(stringResource(R.string.edit_profile)) }
        SectionCard(onClick = onPeople) { Text(stringResource(R.string.my_people), style = MaterialTheme.typography.titleMedium) }
        SectionCard(onClick = onCalendar) { Text(stringResource(R.string.calendar), style = MaterialTheme.typography.titleMedium) }
        SectionCard(onClick = onSettings) { Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleMedium) }
        SectionCard(onClick = onAccount) {
            Text(stringResource(R.string.account), style = MaterialTheme.typography.titleMedium)
            Text(accountStatus(session), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit, viewModel: ProfileViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var loaded by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var nickname by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    // The first value from storage is the placeholder; wait for the real one before filling the form.
    LaunchedEffect(settings.onboardingDone) {
        if (!loaded && settings.onboardingDone) {
            name = settings.name
            nickname = settings.nickname
            bio = settings.bio
            gender = settings.gender
            phone = settings.phone
            loaded = true
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(uri)
    }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.edit_profile), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(settings.name, settings.photoPath, size = 72.dp)
                Spacer(Modifier.width(16.dp))
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                ) { Text(stringResource(R.string.change_photo)) }
            }
            ProfileField(R.string.your_name, name, 40) { name = it }
            ProfileField(R.string.nickname, nickname, 30) { nickname = it }
            ProfileField(R.string.bio, bio, 150, singleLine = false) { bio = it }
            ProfileField(R.string.gender_optional, gender, 30) { gender = it }
            ProfileField(R.string.phone_optional, phone, 20) { phone = it }
            settings.dobEpochDay?.let { dob ->
                Text(
                    stringResource(R.string.birthday_value, LocalDate.ofEpochDay(dob).formatMedium()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { viewModel.save(name, nickname, bio, gender, phone, onBack) },
                enabled = loaded && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

@Composable
private fun ProfileField(label: Int, value: String, maxLength: Int, singleLine: Boolean = true, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValue(it.take(maxLength)) },
        label = { Text(stringResource(label)) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One line saying which of the three states the app is in. */
@Composable
fun accountStatus(session: Session): String = when (session) {
    is Session.Linked -> session.partnerName?.let { stringResource(R.string.linked_with, it) } ?: stringResource(R.string.linked_with_partner)
    is Session.SignedIn -> stringResource(R.string.signed_in_status, session.me.loveId)
    Session.SettingUp -> stringResource(R.string.setting_up_account)
    Session.Local, Session.Loading -> stringResource(R.string.not_signed_in)
}
