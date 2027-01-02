package com.lydicrest.app

import android.app.*
import android.content.*
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.lydicrest.app.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.*

private const val channel = "daily_challenges"
private const val check = "com.lydicrest.app.CHECK_CHALLENGES"
private val lock = Mutex()
private val Context.prefs get() = getSharedPreferences(channel,Context.MODE_PRIVATE)
private val Context.allowed get() = prefs.getBoolean("enabled",true)

private fun Challenge.pending(date:LocalDate):Boolean {
    if (!scheduled(date)) return false
    val stats = stats(date)
    return if(kind == GoalKind.TOTAL) stats.total < amount && stats.on(date)?.done == false
        else stats.on(date)?.done == false
}

// One wake-up for all challenges. Android may defer delivery during idle periods.
internal suspend fun scheduleChallenges(context:Context, delivery:Long? = null, db:AppDatabase=AppDatabase.get(context)) = withContext(Dispatchers.IO) {
    lock.withLock {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val manager = context.getSystemService(NotificationManager::class.java)
        val prefs = context.prefs
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        val intent = Intent(context,ChallengeAlarm::class.java).setAction(check)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val plans = if(context.allowed) db.challenges().all().map { it.read() }
            .filter { it.reminder >= 0 } else emptyList()
        val due = delivery ?: prefs.getLong("next",0L)
        val todayStart = today.atStartOfDay(now.zone).toInstant().toEpochMilli()
        var next = Long.MAX_VALUE
        val changes = prefs.edit()
        for (plan in plans) {
            val time = LocalTime.ofSecondOfDay(plan.reminder*60L)
            val epoch = today.atTime(time).atZone(now.zone).toInstant().toEpochMilli()
            val key = "sent-"+plan.id
            val pending = plan.pending(today)
            if (!pending) manager.cancel(plan.id,1)
            if (pending && epoch <= now.toInstant().toEpochMilli() && due in todayStart..epoch &&
                prefs.getLong(key,-1) != today.toEpochDay() && manager.areNotificationsEnabled()) {
                manager.createNotificationChannel(NotificationChannel(channel,"Challenge reminders",NotificationManager.IMPORTANCE_DEFAULT))
                val open = PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),flags)
                val message = Notification.Builder(context,channel).setSmallIcon(R.drawable.crest)
                    .setContentTitle(plan.name).setContentText("Your challenge is still open today.")
                    .setAutoCancel(true).setContentIntent(open).build()
                try { manager.notify(plan.id,1,message); changes.putLong(key,today.toEpochDay()) }
                catch (_:SecurityException) { /* Permission revoked during delivery. */ }
            }
            if (pending && epoch > now.toInstant().toEpochMilli()) next=minOf(next,epoch)
            else if (plan.end == null || plan.end > today) {
                if(plan.kind==GoalKind.TOTAL && plan.stats(today).total>=plan.amount) continue
                var date=maxOf(today.plusDays(1),plan.start)
                while(plan.end==null || date<=plan.end) {
                    val stop=plan.pauses.firstOrNull { (a,b) -> date>=a && (b==null || date<=b) }
                    if(stop!=null) {
                        date=(stop.second ?: break).plusDays(1)
                    } else if(plan.scheduled(date)) {
                        next=minOf(next,date.atTime(time).atZone(now.zone).toInstant().toEpochMilli())
                        break
                    } else date=date.plusDays(1)
                }
            }
        }
        val ids = plans.map { it.id }.toSet()
        prefs.getStringSet("ids",emptySet()).orEmpty().minus(ids).forEach { manager.cancel(it,1) }
        changes.putStringSet("ids",ids).putLong("next",next).apply()
        val alarm = PendingIntent.getBroadcast(context,0,intent.putExtra("due",next),flags)
        if(next == Long.MAX_VALUE) alarms.cancel(alarm)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm)
    }
}

class ChallengeAlarm:BroadcastReceiver() {
    override fun onReceive(context: Context,intent:Intent) {
        val work=goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { scheduleChallenges(context,if(intent.action==check) intent.getLongExtra("due",0) else 0L) }
            finally { work.finish() }
        }
    }
}

@Composable internal fun reminderPermission():()->Unit {
    val context=LocalContext.current
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        if(Build.VERSION.SDK_INT>=33 && !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled())
            request.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable internal fun NotificationPreferences() {
    val context=LocalContext.current
    val scope=LocalWriteScope.current
    val ask=reminderPermission()
    var enabled by remember { mutableStateOf(context.allowed) }
    Section("Notifications")
    MuscleCheck("Challenge reminders",enabled) {
        enabled=!enabled
        context.prefs.edit().putBoolean("enabled",enabled).apply()
        if(enabled) ask()
        scope.launch { scheduleChallenges(context.applicationContext) }
    }
    Copy("Choose reminder times per challenge. Android may delay alerts in battery saver.")
    Link("Android notification settings") {
        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))
    }
}
