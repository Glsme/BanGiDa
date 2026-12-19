package com.hsj.bangida.data.notification

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.hsj.bangida.data.local.PreferencesStore
import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.repository.NotificationRepository

/** AlarmManager로 로컬 알람을 예약한다. 반복 알람은 울릴 때마다 다음 시각을 다시 예약한다. */
class AlarmScheduler(
    private val context: Context,
    private val store: PreferencesStore,
) : NotificationRepository {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun isAuthorized(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(identifier: String, title: String, body: String, dateMillis: Long, repeatRule: AlarmRepeat) {
        val trigger = AlarmTimeCalculator.nextTrigger(dateMillis, repeatRule, System.currentTimeMillis()) ?: return
        val intent = alarmIntent(identifier)
            .putExtra(AlarmReceiver.EXTRA_TITLE, title)
            .putExtra(AlarmReceiver.EXTRA_BODY, body)
            .putExtra(AlarmReceiver.EXTRA_BASE_DATE, dateMillis)
            .putExtra(AlarmReceiver.EXTRA_REPEAT, repeatRule.raw)
        val pending = PendingIntent.getBroadcast(
            context,
            identifier.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
        store.setScheduledAlarmIds(store.scheduledAlarmIds() + identifier)
    }

    override fun remove(identifier: String) {
        val pending = PendingIntent.getBroadcast(
            context,
            identifier.hashCode(),
            alarmIntent(identifier),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
        store.setScheduledAlarmIds(store.scheduledAlarmIds() - identifier)
    }

    override fun removeAllPending() {
        store.scheduledAlarmIds().forEach(::remove)
        store.setScheduledAlarmIds(emptySet())
    }

    override fun removeAllDelivered() {
        context.getSystemService(NotificationManager::class.java).cancelAll()
    }

    private fun alarmIntent(identifier: String) = Intent(context, AlarmReceiver::class.java)
        .setData(Uri.parse("bangida://alarm/$identifier"))
        .putExtra(AlarmReceiver.EXTRA_ID, identifier)
}
