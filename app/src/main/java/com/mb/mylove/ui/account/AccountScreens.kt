package com.mb.mylove.ui.account

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.mb.mylove.ui.common.Links
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.mb.mylove.R
import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.remote.AccountRepository
import com.mb.mylove.data.remote.LinkRequest
import com.mb.mylove.data.remote.PhoneStep
import com.mb.mylove.data.remote.SendResult
import com.mb.mylove.data.remote.Session
import com.mb.mylove.domain.AgeRules
import com.mb.mylove.domain.LoveId
import com.mb.mylove.services.Analytics
import com.mb.mylove.services.Events
import com.mb.mylove.ui.common.BackTopBar
import com.mb.mylove.ui.common.SectionCard
import com.mb.mylove.ui.common.formatMedium
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the sign-in and account screens show besides the session itself. */
data class AccountUiState(
    val busy: Boolean = false,
    /** A string resource to show as an error, or null. */
    val error: Int? = null,
    /** Set once the SMS has been sent; the screen then asks for the code. */
    val verificationId: String? = null,
    val phoneNumber: String = "",
    /** A request waiting for the user to choose between two start dates. */
    val choosingDateFor: LinkRequest? = null,
    val myStartEpochDay: Long? = null,
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val account: AccountRepository,
    private val prefs: UserPrefs,
    private val personDao: PersonDao,
    private val dateDao: DateDao,
    private val analytics: Analytics,
) : ViewModel() {

    val session: StateFlow<Session> = account.session

    private val _ui = MutableStateFlow(AccountUiState())
    val ui: StateFlow<AccountUiState> = _ui.asStateFlow()

    fun clearError() = _ui.update { it.copy(error = null) }

    // ---- Sign-in ----

    fun signInWithGoogle(activity: Activity) = viewModelScope.launch {
        _ui.update { it.copy(busy = true, error = null) }
        val result = runCatching { account.signInWithGoogle(activity) }
        val cancelled = result.exceptionOrNull() is GetCredentialCancellationException
        if (result.isSuccess) afterSignIn("google")
        _ui.update { it.copy(busy = false, error = if (result.isSuccess || cancelled) null else R.string.sign_in_failed) }
    }

    fun sendPhoneCode(activity: Activity, rawNumber: String) {
        val number = "+" + rawNumber.filter { it.isDigit() }
        if (!rawNumber.trim().startsWith("+") || number.length !in 9..16) {
            _ui.update { it.copy(error = R.string.phone_invalid) }
            return
        }
        _ui.update { it.copy(busy = true, error = null, phoneNumber = number) }
        account.startPhoneSignIn(activity, number) { step ->
            when (step) {
                is PhoneStep.CodeSent -> _ui.update { it.copy(busy = false, verificationId = step.verificationId) }
                PhoneStep.SignedIn -> viewModelScope.launch {
                    afterSignIn("phone")
                    _ui.update { it.copy(busy = false, verificationId = null) }
                }
                is PhoneStep.Failed -> _ui.update { it.copy(busy = false, error = R.string.sign_in_failed) }
            }
        }
    }

    fun confirmPhoneCode(code: String) = viewModelScope.launch {
        val verificationId = _ui.value.verificationId ?: return@launch
        _ui.update { it.copy(busy = true, error = null) }
        val ok = runCatching { account.confirmPhoneCode(verificationId, code.trim()) }.isSuccess
        if (ok) afterSignIn("phone")
        _ui.update { it.copy(busy = false, error = if (ok) null else R.string.code_wrong, verificationId = if (ok) null else verificationId) }
    }

    fun changeNumber() = _ui.update { it.copy(verificationId = null, error = null) }

    private suspend fun afterSignIn(method: String) {
        analytics.log(Events.SIGNED_IN, mapOf("method" to method))
        setUpProfile()
    }

    /** Creates the server record and Love ID. Also the "Try again" action when that failed. */
    fun retrySetUp() = viewModelScope.launch {
        _ui.update { it.copy(busy = true, error = null) }
        setUpProfile()
        _ui.update { it.copy(busy = false) }
    }

    private suspend fun setUpProfile() {
        val settings = prefs.current()
        val band = settings.dobEpochDay?.let { AgeRules.band(LocalDate.ofEpochDay(it), LocalDate.now()).name }
        val ok = band != null && account.ensureProfile(settings.name, band)
        if (!ok) _ui.update { it.copy(error = R.string.setting_up_failed) }
    }

    // ---- Linking ----

    private suspend fun myStartEpochDay(): Long? {
        val partner = personDao.getPartner() ?: return null
        return dateDao.getAll().firstOrNull { it.personId == partner.id && it.type == DateType.TOGETHER_SINCE }?.epochDay
    }

    fun sendRequest(code: String, onSent: () -> Unit) = viewModelScope.launch {
        _ui.update { it.copy(busy = true, error = null) }
        val result = account.sendRequest(code, prefs.current().name, myStartEpochDay())
        _ui.update {
            it.copy(
                busy = false,
                error = when (result) {
                    SendResult.SENT -> null
                    SendResult.INVALID_CODE -> R.string.link_invalid_code
                    SendResult.NOT_FOUND -> R.string.link_not_found
                    SendResult.OWN_CODE -> R.string.link_own_code
                    SendResult.FAILED -> R.string.link_failed
                },
            )
        }
        if (result == SendResult.SENT) onSent()
    }

    fun removeRequest(request: LinkRequest) = viewModelScope.launch {
        if (!account.removeRequest(request)) _ui.update { it.copy(error = R.string.link_failed) }
    }

    /** Accepts, first asking which start date to keep when the two differ. */
    fun accept(request: LinkRequest) = viewModelScope.launch {
        val mine = myStartEpochDay()
        val theirs = request.startEpochDay
        if (mine != null && theirs != null && mine != theirs) {
            _ui.update { it.copy(choosingDateFor = request, myStartEpochDay = mine) }
        } else {
            finishAccept(request, mine ?: theirs)
        }
    }

    fun acceptWithDate(startEpochDay: Long) = viewModelScope.launch {
        val request = _ui.value.choosingDateFor ?: return@launch
        _ui.update { it.copy(choosingDateFor = null) }
        finishAccept(request, startEpochDay)
    }

    fun cancelDateChoice() = _ui.update { it.copy(choosingDateFor = null) }

    private suspend fun finishAccept(request: LinkRequest, startEpochDay: Long?) {
        _ui.update { it.copy(busy = true, error = null) }
        val ok = account.accept(request, prefs.current().name, startEpochDay)
        if (ok) analytics.log(Events.COUPLE_LINKED)
        _ui.update { it.copy(busy = false, error = if (ok) null else R.string.accept_failed) }
    }

    fun unlink() = viewModelScope.launch {
        val linked = session.value as? Session.Linked ?: return@launch
        _ui.update { it.copy(busy = true, error = null) }
        val ok = account.unlink(linked)
        if (ok) analytics.log(Events.COUPLE_UNLINKED)
        _ui.update { it.copy(busy = false, error = if (ok) null else R.string.unlink_failed) }
    }

    fun signOut(activity: Activity?) = viewModelScope.launch { account.signOut(activity) }

    fun deleteAccount() = viewModelScope.launch {
        if (!account.canDeleteAccountNow()) {
            _ui.update { it.copy(error = R.string.delete_account_recent) }
            return@launch
        }
        _ui.update { it.copy(busy = true, error = null) }
        val ok = account.deleteAccount(session.value)
        _ui.update { it.copy(busy = false, error = if (ok) null else R.string.delete_account_failed) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * The one way into everything about the account. It shows sign-in to someone with no account,
 * and the Love ID, link requests and account actions to someone signed in.
 */
@Composable
fun AccountScreen(onBack: () -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val title = if (session is Session.Local) R.string.sign_in else R.string.account

    Scaffold(topBar = { BackTopBar(stringResource(title), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val current = session) {
                Session.Loading -> CircularProgressIndicator()
                Session.Local -> SignInContent(ui, viewModel)
                Session.SettingUp -> SettingUpContent(ui, viewModel)
                is Session.SignedIn -> SignedInContent(current, ui, viewModel)
                is Session.Linked -> LinkedContent(current, ui, viewModel)
            }
            ui.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            if (ui.busy) CircularProgressIndicator(Modifier.size(28.dp))
        }
    }

    ui.choosingDateFor?.let { request ->
        val mine = ui.myStartEpochDay
        val theirs = request.startEpochDay
        if (mine != null && theirs != null) {
            AlertDialog(
                onDismissRequest = viewModel::cancelDateChoice,
                title = { Text(stringResource(R.string.pick_start_date_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.pick_start_date_body))
                        OutlinedButton(onClick = { viewModel.acceptWithDate(mine) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.start_date_mine, LocalDate.ofEpochDay(mine).formatMedium()))
                        }
                        OutlinedButton(onClick = { viewModel.acceptWithDate(theirs) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.start_date_theirs, LocalDate.ofEpochDay(theirs).formatMedium()))
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = viewModel::cancelDateChoice) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

@Composable
private fun SignInContent(ui: AccountUiState, viewModel: AccountViewModel) {
    val activity = LocalContext.current.findActivity()
    val uriHandler = LocalUriHandler.current
    var phoneMode by rememberSaveable { mutableStateOf(false) }
    var number by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }

    Text(stringResource(R.string.sign_in_intro))
    Text(
        stringResource(R.string.sign_in_what_is_sent),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        stringResource(R.string.sign_in_agreement),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row {
        TextButton(onClick = { uriHandler.openUri(Links.TERMS) }) { Text(stringResource(R.string.terms_of_use)) }
        TextButton(onClick = { uriHandler.openUri(Links.PRIVACY) }) { Text(stringResource(R.string.privacy_policy)) }
    }

    when {
        ui.verificationId != null -> {
            Text(stringResource(R.string.sms_code_sent, ui.phoneNumber))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(6) },
                label = { Text(stringResource(R.string.sms_code)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { viewModel.confirmPhoneCode(code) },
                enabled = code.length == 6 && !ui.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.verify)) }
            TextButton(onClick = { code = ""; viewModel.changeNumber() }) { Text(stringResource(R.string.change_number)) }
        }
        phoneMode -> {
            OutlinedTextField(
                value = number,
                onValueChange = { number = it.take(20) },
                label = { Text(stringResource(R.string.phone_number)) },
                supportingText = { Text(stringResource(R.string.phone_number_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { activity?.let { viewModel.sendPhoneCode(it, number) } },
                enabled = number.isNotBlank() && !ui.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.send_code)) }
            TextButton(onClick = { phoneMode = false; viewModel.clearError() }) { Text(stringResource(R.string.back)) }
        }
        else -> {
            Button(
                onClick = { activity?.let(viewModel::signInWithGoogle) },
                enabled = !ui.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.continue_with_google)) }
            OutlinedButton(
                onClick = { phoneMode = true; viewModel.clearError() },
                enabled = !ui.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.continue_with_phone)) }
        }
    }
}

@Composable
private fun SettingUpContent(ui: AccountUiState, viewModel: AccountViewModel) {
    val activity = LocalContext.current.findActivity()
    Text(stringResource(R.string.setting_up_account))
    if (ui.error != null && !ui.busy) {
        Button(onClick = viewModel::retrySetUp) { Text(stringResource(R.string.try_again)) }
    }
    TextButton(onClick = { viewModel.signOut(activity) }) { Text(stringResource(R.string.sign_out)) }
}

@Composable
private fun SignedInContent(session: Session.SignedIn, ui: AccountUiState, viewModel: AccountViewModel) {
    val context = LocalContext.current
    var code by rememberSaveable { mutableStateOf("") }

    session.incoming.forEach { request ->
        SectionCard(title = stringResource(R.string.wants_to_link, request.fromName.ifBlank { stringResource(R.string.someone) })) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { viewModel.accept(request) }, enabled = !ui.busy) { Text(stringResource(R.string.accept)) }
                OutlinedButton(onClick = { viewModel.removeRequest(request) }, enabled = !ui.busy) { Text(stringResource(R.string.decline)) }
            }
        }
    }

    LoveIdCard(session.me.loveId)

    val outgoing = session.outgoing
    if (outgoing != null) {
        SectionCard {
            Text(stringResource(R.string.waiting_for_code, outgoing.toLoveId), style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { viewModel.removeRequest(outgoing) }) { Text(stringResource(R.string.cancel_request)) }
        }
    } else {
        SectionCard(title = stringResource(R.string.enter_partner_id)) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = LoveId.normalize(it).take(LoveId.LENGTH) },
                label = { Text(stringResource(R.string.partner_love_id)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { viewModel.sendRequest(code) { code = "" } },
                    enabled = code.length == LoveId.LENGTH && !ui.busy,
                ) { Text(stringResource(R.string.send_request)) }
                OutlinedButton(
                    onClick = {
                        GmsBarcodeScanning.getClient(context).startScan()
                            .addOnSuccessListener { barcode -> code = LoveId.normalize(barcode.rawValue.orEmpty()).take(LoveId.LENGTH) }
                    },
                ) { Text(stringResource(R.string.scan)) }
            }
        }
    }

    AccountActions(linkedWith = null, ui = ui, viewModel = viewModel)
}

@Composable
private fun LinkedContent(session: Session.Linked, ui: AccountUiState, viewModel: AccountViewModel) {
    val partnerName = session.partnerName
    SectionCard {
        Text(stringResource(R.string.linked_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            if (partnerName == null) stringResource(R.string.linked_with_partner) else stringResource(R.string.linked_with, partnerName),
            style = MaterialTheme.typography.titleMedium,
        )
        session.couple?.startEpochDay?.let {
            Text(
                stringResource(R.string.date_together_since) + ": " + LocalDate.ofEpochDay(it).formatMedium(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    AccountActions(linkedWith = partnerName ?: stringResource(R.string.partner), ui = ui, viewModel = viewModel)
}

@Composable
private fun LoveIdCard(loveId: String) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.share_love_id_text, loveId)
    val qr = remember(loveId) { qrBitmap(LoveId.QR_PREFIX + loveId) }
    SectionCard(title = stringResource(R.string.your_love_id)) {
        Text(
            loveId,
            fontFamily = FontFamily.Monospace,
            fontSize = 34.sp,
            letterSpacing = 6.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(R.string.love_id_explain), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Image(
            bitmap = qr.asImageBitmap(),
            contentDescription = stringResource(R.string.love_id_qr),
            modifier = Modifier.size(180.dp).background(Color.White).padding(8.dp).align(Alignment.CenterHorizontally),
        )
        Button(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                context.startActivity(Intent.createChooser(send, null))
            },
        ) { Text(stringResource(R.string.share)) }
    }
}

/** Sign out, unlink and delete account, each behind a confirmation. */
@Composable
private fun AccountActions(linkedWith: String?, ui: AccountUiState, viewModel: AccountViewModel) {
    val activity = LocalContext.current.findActivity()
    var confirming by rememberSaveable { mutableStateOf<String?>(null) }

    if (linkedWith != null) {
        OutlinedButton(onClick = { confirming = "unlink" }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.unlink))
        }
    }
    OutlinedButton(onClick = { confirming = "signout" }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sign_out))
    }
    TextButton(onClick = { confirming = "delete" }, enabled = !ui.busy) {
        Text(stringResource(R.string.delete_account), color = MaterialTheme.colorScheme.error)
    }

    val action = confirming ?: return
    val (title, body, confirmLabel) = when (action) {
        "unlink" -> Triple(
            stringResource(R.string.unlink_confirm_title, linkedWith.orEmpty()),
            stringResource(R.string.unlink_confirm_body),
            stringResource(R.string.unlink),
        )
        "signout" -> Triple(stringResource(R.string.sign_out), stringResource(R.string.sign_out_confirm_body), stringResource(R.string.sign_out))
        else -> Triple(
            stringResource(R.string.delete_account),
            stringResource(R.string.delete_account_confirm_body),
            stringResource(R.string.delete_account),
        )
    }
    AlertDialog(
        onDismissRequest = { confirming = null },
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = {
                    confirming = null
                    when (action) {
                        "unlink" -> viewModel.unlink()
                        "signout" -> viewModel.signOut(activity)
                        else -> viewModel.deleteAccount()
                    }
                },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = { confirming = null }) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun qrBitmap(content: String, size: Int = 480): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val pixels = IntArray(size * size) { i -> if (matrix[i % size, i / size]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}
