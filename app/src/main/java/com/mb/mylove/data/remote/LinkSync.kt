package com.mb.mylove.data.remote

import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.db.PersonEntity
import com.mb.mylove.data.db.PersonType
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.domain.AgeRules
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/**
 * Keeps the phone and the account in step.
 *
 * Up: the name (encrypted) and the age band, so the server can apply the 16+ rules. The date of
 * birth itself never leaves the phone.
 *
 * Down: once linked, the partner's name and the couple's start date are written onto the local
 * partner record, so notes, dates and the journal the user already keeps about them carry on.
 */
@Singleton
class LinkSync @Inject constructor(
    private val account: AccountRepository,
    private val prefs: UserPrefs,
    private val personDao: PersonDao,
    private val dateDao: DateDao,
) {
    suspend fun run() {
        combine(account.session, prefs.settings) { session, settings -> session to settings }.collectLatest { (session, settings) ->
            val band = settings.dobEpochDay?.let { AgeRules.band(LocalDate.ofEpochDay(it), LocalDate.now()).name } ?: return@collectLatest
            when (session) {
                is Session.SettingUp -> account.ensureProfile(settings.name, band)
                is Session.SignedIn -> syncProfile(session.me, settings, band)
                is Session.Linked -> {
                    syncProfile(session.me, settings, band)
                    account.syncCouple(session, settings.name)
                    applyPartner(session)
                }
                else -> Unit
            }
        }
    }

    /** Sends the name again only when it changed, since the phone cannot read back what it encrypted. */
    private suspend fun syncProfile(me: RemoteUser, settings: UserSettings, band: String) {
        val marker = "${me.uid}|${settings.name.trim()}|$band"
        val changed = settings.syncedProfile != marker
        if (account.syncProfile(me, settings.name, band, changed) && changed) prefs.setSyncedProfile(marker)
    }

    private suspend fun applyPartner(session: Session.Linked) {
        val partnerName = session.partnerName ?: return
        val existing = personDao.getPartner()
        val personId = when {
            existing == null -> personDao.insert(PersonEntity(type = PersonType.PARTNER, name = partnerName, petName = partnerName))
            existing.name != partnerName -> {
                personDao.update(existing.copy(name = partnerName))
                existing.id
            }
            else -> existing.id
        }
        val start = session.couple?.startEpochDay ?: return
        val dates = dateDao.getAll().filter { it.personId == personId && it.type == DateType.TOGETHER_SINCE }
        if (dates.size == 1 && dates.first().epochDay == start) return
        dates.forEach { dateDao.delete(it) }
        dateDao.insert(DateEntity(personId = personId, type = DateType.TOGETHER_SINCE, epochDay = start, shared = true))
    }
}
