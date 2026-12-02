package gt.lectorometro.app.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.*
import gt.lectorometro.app.LectorApp
import gt.lectorometro.app.MainActivity
import gt.lectorometro.app.R
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

class ReminderWorker(private val context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val repo = (context.applicationContext as LectorApp).repository
        val day = LocalDate.now().toEpochDay()
        repo.expandPlans(LocalDate.ofEpochDay(day))
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val allowed = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (prefs.getBoolean("enabled", false) && allowed && prefs.getLong("lastDay", Long.MIN_VALUE) != day) {
            val due = repo.dao.due(day).size
            if (due > 0) {
                val mgr = context.getSystemService(NotificationManager::class.java)
                mgr.createNotificationChannel(NotificationChannel("citas", "Evaluaciones pendientes", NotificationManager.IMPORTANCE_DEFAULT))
                val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).putExtra("screen", "Seguimiento"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val note = NotificationCompat.Builder(context, "citas").setSmallIcon(R.drawable.ic_lector)
                    .setContentTitle("Evaluaciones pendientes").setContentText("Hay $due evaluaciones vencidas o previstas para hoy.")
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build()
                NotificationManagerCompat.from(context).notify(502, note)
                prefs.edit { putLong("lastDay", day) }
            }
        }
        Result.success()
    } catch (e: CancellationException) { throw e } catch (_: Exception) { Result.retry() }

    companion object {
        fun register(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("lector-plan", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS).build())
        }
    }
}
