package com.mb.mylove.services

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mb.mylove.MainActivity
import com.mb.mylove.R
import com.mb.mylove.data.db.DateDao
import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import com.mb.mylove.data.db.DayLogDao
import com.mb.mylove.data.db.PersonDao
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.domain.DateMath
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The two daily check-in questions. */
enum class CheckinQuestion { MET, FELT_LOVED }

object Routes {
    /** Intent extra on [MainActivity] naming the screen a notification should open. */
    const val EXTRA_ROUTE = "route"
    const val CHECKIN = "checkin"
    const val CALENDAR = "calendar"
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun prefs(): UserPrefs
    fun dayLogDao(): DayLogDao
    fun dateDao(): DateDao
    fun personDao(): PersonDao
    fun notifier(): Notifier
    fun scheduler(): ReminderScheduler
}

private fun entryPoint(context: Context): ReminderEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, ReminderEntryPoint::class.java)

@Singleton
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_CHECKIN, context.getString(R.string.channel_checkin), NotificationManager.IMPORTANCE_DEFAULT),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DATES, context.getString(R.string.channel_dates), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** True when the phone will actually show our notifications. */
    fun areEnabled(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showCheckin(question: CheckinQuestion, liveApart: Boolean, hideContent: Boolean) {
        val text = when (question) {
            CheckinQuestion.MET -> if (liveApart) R.string.checkin_talk_question else R.string.checkin_meet_question
            CheckinQuestion.FELT_LOVED -> R.string.checkin_love_question
        }
        show(
            id = if (question == CheckinQuestion.MET) ID_CHECKIN_MET else ID_CHECKIN_LOVE,
            channel = CHANNEL_CHECKIN,
            title = context.getString(R.string.app_name),
            text = context.getString(text),
            route = "${Routes.CHECKIN}/${question.name}",
            hideContent = hideContent,
        )
    }

    fun showDateReminder(dateId: Long, title: String, text: String, hideContent: Boolean) {
        show(ID_DATE_BASE + (dateId % 10_000).toInt(), CHANNEL_DATES, title, text, Routes.CALENDAR, hideContent)
    }

    private fun show(id: Int, channel: String, title: String, text: String, route: String, hideContent: Boolean) {
        if (!areEnabled()) return
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(Routes.EXTRA_ROUTE, route)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pending)
        if (hideContent) {
            // On a locked phone, show only that My Love has something, not what it says.
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setPublicVersion(
                NotificationCompat.Builder(context, channel)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(context.getString(R.string.notification_hidden))
                    .build(),
            )
        }
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission was revoked between the check above and now; nothing to show.
        }
    }

    private companion object {
        const val CHANNEL_CHECKIN = "checkin"
        const val CHANNEL_DATES = "dates"
        const val ID_CHECKIN_MET = 1
        const val ID_CHECKIN_LOVE = 2
        const val ID_DATE_BASE = 10_000
    }
}

@Singleton
class ReminderScheduler @Inject constructor(@ApplicationContext private val context: Context) {

    /** Call whenever the related settings change, at app start, and after a reboot. */
    fun apply(settings: UserSettings) {
        scheduleCheckin(CheckinQuestion.MET, settings.meetCheckinMinutes, settings.checkinNotifications && settings.onboardingDone)
        scheduleCheckin(CheckinQuestion.FELT_LOVED, settings.loveCheckinMinutes, settings.checkinNotifications && settings.onboardingDone)
        val work = WorkManager.getInstance(context)
        if (settings.dateReminders && settings.onboardingDone) {
            val request = PeriodicWorkRequestBuilder<DateReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(LocalTime.of(9, 0)).toMinutes(), TimeUnit.MINUTES)
                .build()
            work.enqueueUniquePeriodicWork(WORK_DATES, ExistingPeriodicWorkPolicy.UPDATE, request)
        } else {
            work.cancelUniqueWork(WORK_DATES)
        }
    }

    private fun scheduleCheckin(question: CheckinQuestion, minutesOfDay: Int, enabled: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, CheckinReceiver::class.java).putExtra(CheckinReceiver.EXTRA_QUESTION, question.name)
        val pending = PendingIntent.getBroadcast(
            context, question.ordinal, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(pending)
        if (!enabled) return
        val time = LocalTime.of(minutesOfDay / 60, minutesOfDay % 60)
        val first = System.currentTimeMillis() + delayUntil(time).toMillis()
        // A one-off alarm with a short window: a reminder a few minutes late is fine and needs no
        // special permission. A repeating inexact alarm is not used because the system may then
        // deliver it many hours late. The receiver sets the next day's alarm each time it fires.
        alarms.setWindow(AlarmManager.RTC_WAKEUP, first, CHECKIN_WINDOW_MILLIS, pending)
    }

    private fun delayUntil(time: LocalTime): Duration {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now.atZone(ZoneId.systemDefault()), next.atZone(ZoneId.systemDefault()))
    }

    private companion object {
        const val WORK_DATES = "date_reminders"
        const val CHECKIN_WINDOW_MILLIS = 15 * 60 * 1000L
    }
}

/** Fires at each check-in time and shows the question unless it was already answered today. */
class CheckinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val question = runCatching { CheckinQuestion.valueOf(intent.getStringExtra(EXTRA_QUESTION) ?: "") }.getOrNull() ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val deps = entryPoint(context)
                val settings = deps.prefs().current()
                // Each alarm fires once, so set tomorrow's before doing anything else.
                deps.scheduler().apply(settings)
                if (!settings.checkinNotifications || !settings.onboardingDone) return@launch
                val log = deps.dayLogDao().get(LocalDate.now().toEpochDay())
                val answered = when (question) {
                    CheckinQuestion.MET -> log?.met != null
                    CheckinQuestion.FELT_LOVED -> log?.feltLoved != null
                }
                if (!answered) deps.notifier().showCheckin(question, settings.liveApart, settings.hideNotificationContent)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_QUESTION = "question"
    }
}

/** Alarms do not survive a reboot, so they are set again when the phone starts. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val deps = entryPoint(context)
                deps.scheduler().apply(deps.prefs().current())
            } finally {
                pending.finish()
            }
        }
    }
}

/** Runs once a day and reminds about dates that are 7 days away, 1 day away, or today. */
class DateReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val deps = entryPoint(applicationContext)
        val settings = deps.prefs().current()
        if (!settings.dateReminders) return Result.success()
        val today = LocalDate.now()
        deps.dateDao().getAll().filter { it.remind }.forEach { date ->
            val daysAway = DateMath.daysUntil(LocalDate.ofEpochDay(date.epochDay), date.repeatsYearly, today) ?: return@forEach
            if (daysAway !in REMINDER_DAYS) return@forEach
            val person = date.personId?.let { deps.personDao().get(it) }
            val title = dateTitle(applicationContext, date, person?.petName)
            val text = when (daysAway) {
                0L -> applicationContext.getString(R.string.reminder_today)
                1L -> applicationContext.getString(R.string.reminder_tomorrow)
                else -> applicationContext.getString(R.string.reminder_in_days, daysAway.toInt())
            }
            deps.notifier().showDateReminder(date.id, title, text, settings.hideNotificationContent)
        }
        return Result.success()
    }

    private companion object {
        val REMINDER_DAYS = setOf(0L, 1L, 7L)
    }
}

/** The name shown for a saved date, for example "Pookie's birthday" or the user's own custom title. */
fun dateTitle(context: Context, date: DateEntity, petName: String?): String {
    val who = petName?.takeIf { it.isNotBlank() }
    return when (date.type) {
        DateType.CUSTOM -> date.title.ifBlank { context.getString(R.string.date_custom) }
        DateType.MY_BIRTHDAY -> context.getString(R.string.date_my_birthday)
        DateType.THEIR_BIRTHDAY ->
            if (who != null) context.getString(R.string.date_their_birthday_named, who) else context.getString(R.string.date_their_birthday)
        DateType.FIRST_MET -> withName(context, R.string.date_first_met, who)
        DateType.FIRST_DATE -> withName(context, R.string.date_first_date, who)
        DateType.TOGETHER_SINCE -> withName(context, R.string.date_together_since, who)
        DateType.PROPOSAL -> withName(context, R.string.date_proposal, who)
        DateType.ANNIVERSARY -> withName(context, R.string.date_anniversary, who)
        DateType.WEDDING -> withName(context, R.string.date_wedding, who)
    }
}

private fun withName(context: Context, label: Int, who: String?): String =
    if (who != null) context.getString(R.string.date_with_person, context.getString(label), who) else context.getString(label)
