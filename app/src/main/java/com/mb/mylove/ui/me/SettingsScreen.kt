package com.mb.mylove.ui.me

import android.widget.Toast
import androidx.compose.material3.Button
import androidx.compose.ui.semantics.Role
import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.mb.mylove.ui.common.Links
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.BuildConfig
import com.mb.mylove.R
import com.mb.mylove.data.prefs.ThemeMode
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.data.remote.Session
import com.mb.mylove.domain.Languages
import com.mb.mylove.domain.PinHasher
import com.mb.mylove.services.Notifier
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.LabeledRow
import com.mb.mylove.ui.common.SectionCard
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPrefs,
    private val notifier: Notifier,
) : ViewModel() {
    val settings: StateFlow<UserSettings> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun notificationsEnabled(): Boolean = notifier.areEnabled()

    fun setCheckinNotifications(value: Boolean) = viewModelScope.launch { prefs.setCheckinNotifications(value) }
    fun setDateReminders(value: Boolean) = viewModelScope.launch { prefs.setDateReminders(value) }
    fun setLiveApart(value: Boolean) = viewModelScope.launch { prefs.setLiveApart(value) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setBiometric(value: Boolean) = viewModelScope.launch { prefs.setBiometricUnlock(value) }
    fun setHideNotificationContent(value: Boolean) = viewModelScope.launch { prefs.setHideNotificationContent(value) }

    fun setCheckinTimes(meetMinutes: Int, loveMinutes: Int) = viewModelScope.launch { prefs.setCheckinTimes(meetMinutes, loveMinutes) }

    fun setPin(pin: String) = viewModelScope.launch {
        val salt = PinHasher.newSalt()
        prefs.setPin(PinHasher.hash(pin, salt), salt)
    }

    fun removePin() = viewModelScope.launch { prefs.setPin(null, null) }
}

private fun openSystemNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun formatMinutes(minutes: Int): String =
    LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

@Composable
fun SettingsScreen(onBack: () -> Unit, onSignIn: () -> Unit, session: Session, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // The phone's notification setting can change while we are away in system settings, so re-read it on return.
    var notificationsOn by remember { mutableStateOf(viewModel.notificationsEnabled()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsOn = viewModel.notificationsEnabled() }
    val uriHandler = LocalUriHandler.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = viewModel.notificationsEnabled()
        // Refused, or refused before so the system no longer asks: the phone's settings are the only way left.
        if (!granted) openSystemNotificationSettings(context)
    }

    var editingTime by remember { mutableStateOf<Boolean?>(null) } // true = meet question, false = love question
    var settingPin by remember { mutableStateOf(false) }
    var pickingLanguage by remember { mutableStateOf(false) }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = stringResource(R.string.notifications)) {
                LabeledRow(stringResource(if (notificationsOn) R.string.notifications_allowed else R.string.notifications_off)) {
                    Switch(
                        checked = notificationsOn,
                        onCheckedChange = {
                            if (!notificationsOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openSystemNotificationSettings(context)
                            }
                        },
                    )
                }
                LabeledRow(stringResource(R.string.daily_checkin)) {
                    Switch(checked = settings.checkinNotifications, onCheckedChange = viewModel::setCheckinNotifications)
                }
                TimeRow(stringResource(R.string.checkin_meet_time), settings.meetCheckinMinutes) { editingTime = true }
                TimeRow(stringResource(R.string.checkin_love_time), settings.loveCheckinMinutes) { editingTime = false }
                LabeledRow(stringResource(R.string.date_reminders)) {
                    Switch(checked = settings.dateReminders, onCheckedChange = viewModel::setDateReminders)
                }
            }

            SectionCard(title = stringResource(R.string.language), onClick = { pickingLanguage = true }) {
                val current = AppCompatDelegate.getApplicationLocales().get(0)?.language
                Text(Languages.supported.firstOrNull { it.first == current }?.second ?: stringResource(R.string.language_phone))
            }

            SectionCard(title = stringResource(R.string.theme)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.theme_system
                                            ThemeMode.LIGHT -> R.string.theme_light
                                            ThemeMode.DARK -> R.string.theme_dark
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
            }

            SectionCard(title = stringResource(R.string.app_lock)) {
                LabeledRow(stringResource(R.string.app_lock_pin)) {
                    Switch(
                        checked = settings.hasAppLock,
                        onCheckedChange = { on -> if (on) settingPin = true else viewModel.removePin() },
                    )
                }
                if (settings.hasAppLock) {
                    LabeledRow(stringResource(R.string.app_lock_biometric)) {
                        Switch(checked = settings.biometricUnlock, onCheckedChange = viewModel::setBiometric)
                    }
                }
                LabeledRow(stringResource(R.string.hide_notification_content)) {
                    Switch(checked = settings.hideNotificationContent, onCheckedChange = viewModel::setHideNotificationContent)
                }
                Text(
                    stringResource(R.string.app_lock_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.partner)) {
                LabeledRow(stringResource(R.string.live_apart)) {
                    Switch(checked = settings.liveApart, onCheckedChange = viewModel::setLiveApart)
                }
                Text(
                    stringResource(R.string.live_apart_explain),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.account_and_backup), onClick = onSignIn) {
                Text(
                    if (session.isSignedIn) accountStatus(session) else stringResource(R.string.account_and_backup_body),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.about)) {
                Text(stringResource(R.string.version_value, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
                LinkRow(stringResource(R.string.privacy_policy)) { uriHandler.openUri(Links.PRIVACY) }
                LinkRow(stringResource(R.string.terms_of_use)) { uriHandler.openUri(Links.TERMS) }
                LinkRow(stringResource(R.string.contact_us)) { uriHandler.openUri(Links.CONTACT) }
                val subject = stringResource(R.string.email_subject, BuildConfig.VERSION_NAME)
                val noEmailApp = stringResource(R.string.no_email_app, Links.SUPPORT_EMAIL)
                Button(
                    onClick = {
                        if (!Links.emailSupport(context, subject)) Toast.makeText(context, noEmailApp, Toast.LENGTH_LONG).show()
                    },
                ) { Text(stringResource(R.string.email_us)) }
            }
        }
    }

    editingTime?.let { meet ->
        TimeDialog(
            initialMinutes = if (meet) settings.meetCheckinMinutes else settings.loveCheckinMinutes,
            onDismiss = { editingTime = null },
            onPicked = { minutes ->
                if (meet) viewModel.setCheckinTimes(minutes, settings.loveCheckinMinutes) else viewModel.setCheckinTimes(settings.meetCheckinMinutes, minutes)
                editingTime = null
            },
        )
    }

    if (settingPin) {
        PinDialog(onDismiss = { settingPin = false }, onPin = {
            viewModel.setPin(it)
            settingPin = false
        })
    }

    if (pickingLanguage) {
        AlertDialog(
            onDismissRequest = { pickingLanguage = false },
            title = { Text(stringResource(R.string.language)) },
            text = {
                Column {
                    Languages.supported.forEach { (tag, name) ->
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pickingLanguage = false
                                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                                }
                                .padding(vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickingLanguage = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun TimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    LabeledRow(label, Modifier.clickable(onClick = onClick).padding(vertical = 6.dp)) {
        Text(formatMinutes(minutes), color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initialMinutes: Int, onDismiss: () -> Unit, onPicked: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = initialMinutes / 60, initialMinute = initialMinutes % 60)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onPicked(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Asks for a new PIN twice and reports it only when both entries are valid and equal. */
@Composable
private fun PinDialog(onDismiss: () -> Unit, onPin: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val valid = PinHasher.isValidPin(first) && first == second
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.set_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinField(stringResource(R.string.pin_new), first) { first = it }
                PinField(stringResource(R.string.pin_repeat), second) { second = it }
                Text(stringResource(R.string.pin_rule, PinHasher.MIN_LENGTH, PinHasher.MAX_LENGTH), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onPin(first) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun PinField(label: String, value: String, modifier: Modifier = Modifier, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValue(input.filter(Char::isDigit).take(PinHasher.MAX_LENGTH)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = modifier.fillMaxWidth(),
    )
}

/** A full-width row that opens a web page. */
@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}
