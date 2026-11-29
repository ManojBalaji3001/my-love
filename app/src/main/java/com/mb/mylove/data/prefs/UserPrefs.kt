package com.mb.mylove.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Everything the app remembers about the user that is not a database record. All of it stays on the phone. */
data class UserSettings(
    val onboardingDone: Boolean = false,
    val name: String = "",
    val nickname: String = "",
    val bio: String = "",
    val gender: String = "",
    val phone: String = "",
    val photoPath: String? = null,
    /** Date of birth as an epoch day; null until the age gate has been passed. */
    val dobEpochDay: Long? = null,
    val liveApart: Boolean = false,
    /** Minutes after midnight for the two daily check-in notifications. */
    val meetCheckinMinutes: Int = 20 * 60,
    val loveCheckinMinutes: Int = 21 * 60,
    val checkinNotifications: Boolean = true,
    val dateReminders: Boolean = true,
    val journalReminder: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val biometricUnlock: Boolean = false,
    val hideNotificationContent: Boolean = false,
    val firstUseEpochDay: Long? = null,
    val backupPromptShown: Boolean = false,
    val unsupportedLanguageReported: Boolean = false,
    /** Which account, name and age band were last sent to the server; see LinkSync. */
    val syncedProfile: String? = null,
) {
    val hasAppLock: Boolean get() = pinHash != null
}

@Singleton
class UserPrefs @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val name = stringPreferencesKey("name")
        val nickname = stringPreferencesKey("nickname")
        val bio = stringPreferencesKey("bio")
        val gender = stringPreferencesKey("gender")
        val phone = stringPreferencesKey("phone")
        val photoPath = stringPreferencesKey("photo_path")
        val dob = longPreferencesKey("dob_epoch_day")
        val liveApart = booleanPreferencesKey("live_apart")
        val meetMinutes = intPreferencesKey("meet_checkin_minutes")
        val loveMinutes = intPreferencesKey("love_checkin_minutes")
        val checkinNotifications = booleanPreferencesKey("checkin_notifications")
        val dateReminders = booleanPreferencesKey("date_reminders")
        val journalReminder = booleanPreferencesKey("journal_reminder")
        val themeMode = stringPreferencesKey("theme_mode")
        val pinHash = stringPreferencesKey("pin_hash")
        val pinSalt = stringPreferencesKey("pin_salt")
        val biometric = booleanPreferencesKey("biometric_unlock")
        val hideNotificationContent = booleanPreferencesKey("hide_notification_content")
        val firstUse = longPreferencesKey("first_use_epoch_day")
        val backupPromptShown = booleanPreferencesKey("backup_prompt_shown")
        val unsupportedLanguageReported = booleanPreferencesKey("unsupported_language_reported")
        val syncedProfile = stringPreferencesKey("synced_profile")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            onboardingDone = p[Keys.onboardingDone] ?: false,
            name = p[Keys.name] ?: "",
            nickname = p[Keys.nickname] ?: "",
            bio = p[Keys.bio] ?: "",
            gender = p[Keys.gender] ?: "",
            phone = p[Keys.phone] ?: "",
            photoPath = p[Keys.photoPath],
            dobEpochDay = p[Keys.dob],
            liveApart = p[Keys.liveApart] ?: false,
            meetCheckinMinutes = p[Keys.meetMinutes] ?: (20 * 60),
            loveCheckinMinutes = p[Keys.loveMinutes] ?: (21 * 60),
            checkinNotifications = p[Keys.checkinNotifications] ?: true,
            dateReminders = p[Keys.dateReminders] ?: true,
            journalReminder = p[Keys.journalReminder] ?: false,
            themeMode = p[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            pinHash = p[Keys.pinHash],
            pinSalt = p[Keys.pinSalt],
            biometricUnlock = p[Keys.biometric] ?: false,
            hideNotificationContent = p[Keys.hideNotificationContent] ?: false,
            firstUseEpochDay = p[Keys.firstUse],
            backupPromptShown = p[Keys.backupPromptShown] ?: false,
            unsupportedLanguageReported = p[Keys.unsupportedLanguageReported] ?: false,
            syncedProfile = p[Keys.syncedProfile],
        )
    }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setDob(epochDay: Long) = context.dataStore.edit { it[Keys.dob] = epochDay }

    suspend fun setProfile(name: String, nickname: String, bio: String, gender: String, phone: String) =
        context.dataStore.edit {
            it[Keys.name] = name
            it[Keys.nickname] = nickname
            it[Keys.bio] = bio
            it[Keys.gender] = gender
            it[Keys.phone] = phone
        }

    suspend fun setName(name: String) = context.dataStore.edit { it[Keys.name] = name }

    suspend fun setPhoto(path: String?) = context.dataStore.edit {
        if (path == null) it.remove(Keys.photoPath) else it[Keys.photoPath] = path
    }

    suspend fun completeOnboarding(todayEpochDay: Long) = context.dataStore.edit {
        it[Keys.onboardingDone] = true
        if (it[Keys.firstUse] == null) it[Keys.firstUse] = todayEpochDay
    }

    suspend fun setLiveApart(value: Boolean) = context.dataStore.edit { it[Keys.liveApart] = value }

    suspend fun setCheckinTimes(meetMinutes: Int, loveMinutes: Int) = context.dataStore.edit {
        it[Keys.meetMinutes] = meetMinutes
        it[Keys.loveMinutes] = loveMinutes
    }

    suspend fun setCheckinNotifications(value: Boolean) = context.dataStore.edit { it[Keys.checkinNotifications] = value }

    suspend fun setDateReminders(value: Boolean) = context.dataStore.edit { it[Keys.dateReminders] = value }

    suspend fun setJournalReminder(value: Boolean) = context.dataStore.edit { it[Keys.journalReminder] = value }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.themeMode] = mode.name }

    suspend fun setPin(hash: String?, salt: String?) = context.dataStore.edit {
        if (hash == null || salt == null) {
            it.remove(Keys.pinHash)
            it.remove(Keys.pinSalt)
            it[Keys.biometric] = false
        } else {
            it[Keys.pinHash] = hash
            it[Keys.pinSalt] = salt
        }
    }

    suspend fun setBiometricUnlock(value: Boolean) = context.dataStore.edit { it[Keys.biometric] = value }

    suspend fun setHideNotificationContent(value: Boolean) =
        context.dataStore.edit { it[Keys.hideNotificationContent] = value }

    suspend fun markBackupPromptShown() = context.dataStore.edit { it[Keys.backupPromptShown] = true }

    suspend fun markUnsupportedLanguageReported() =
        context.dataStore.edit { it[Keys.unsupportedLanguageReported] = true }

    suspend fun setSyncedProfile(marker: String) = context.dataStore.edit { it[Keys.syncedProfile] = marker }
}
