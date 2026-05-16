package com.mindmatrix.reshmenamma.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mindmatrix.reshmenamma.MainActivity
import com.mindmatrix.reshmenamma.R
import com.mindmatrix.reshmenamma.data.local.database.SericultureDatabase
import com.mindmatrix.reshmenamma.data.local.entities.Batch
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.Harvest
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

object DateUtils {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    fun dayNumber(startDate: Long): Int = (((System.currentTimeMillis() - startDate) / DAY_MS).toInt() + 1).coerceAtLeast(1)
    fun progress(startDate: Long): Float = (dayNumber(startDate) / 25f).coerceIn(0f, 1f)
    fun shortDate(time: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(time))
    fun time(time: Long): String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(time))
}

object ImageCompressor {
    fun compressFromUri(context: Context, uri: Uri, folder: String): String {
        val dir = File(context.filesDir, folder).apply { mkdirs() }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest / sample > 1280) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Could not read selected image.")
        val file = File(dir, "${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 78, it) }
        bitmap.recycle()
        return file.absolutePath
    }

    fun compressFromFile(context: Context, sourceFile: File, folder: String): String {
        val outputDir = File(context.filesDir, folder).apply { mkdirs() }
        val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
            ?: error("Could not read camera image.")
        val file = File(outputDir, "${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 78, it) }
        bitmap.recycle()
        return file.absolutePath
    }

    fun delete(path: String?) {
        if (!path.isNullOrBlank()) runCatching { File(path).delete() }
    }
}

object NotificationHelper {
    const val CLIMATE_CHANNEL = "climate_reminders"
    const val CRITICAL_CHANNEL = "critical_alerts"
    const val BATCH_CHANNEL = "batch_updates"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val channels = listOf(
            NotificationChannel(CLIMATE_CHANNEL, "Climate Reminders", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CRITICAL_CHANNEL, "Critical Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                enableLights(true)
            },
            NotificationChannel(BATCH_CHANNEL, "Batch Updates", NotificationManager.IMPORTANCE_DEFAULT)
        )
        channels.forEach(manager::createNotificationChannel)
    }

    fun scheduleClimateReminder(context: Context, intervalHours: Long) {
        val work = PeriodicWorkRequestBuilder<ClimateReminderWorker>(intervalHours, TimeUnit.HOURS)
            .setInitialDelay(intervalHours, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("climate_reminder", ExistingPeriodicWorkPolicy.UPDATE, work)
    }

    fun showReminder(context: Context, batch: Batch) {
        val intent = Intent(context, MainActivity::class.java).apply { data = "reshme://climate_entry?batchId=${batch.id}".toUri() }
        val pending = PendingIntent.getActivity(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CLIMATE_CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Time to Log Climate")
            .setContentText("Record temperature and humidity for ${batch.batchName}")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_launcher_foreground, "Enter Now", pending)
            .build()
        if (canPostNotifications(context)) runCatching { NotificationManagerCompat.from(context).notify(1001, notification) }
    }

    fun showCritical(context: Context, batch: Batch) {
        val intent = Intent(context, MainActivity::class.java).apply { data = "reshme://batch?batchId=${batch.id}".toUri() }
        val pending = PendingIntent.getActivity(context, 1002, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CRITICAL_CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Reshme-Namma - URGENT")
            .setContentText("Danger conditions detected for ${batch.batchName}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        if (canPostNotifications(context)) runCatching { NotificationManagerCompat.from(context).notify(1002, notification) }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}

class ClimateReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val db = SericultureDatabase.getDatabase(applicationContext)
        val batch = db.batchDao().getActiveBatch() ?: return Result.success()
        val last = db.climateEntryDao().getLastEntry(batch.id)
        val hours = last?.let { (System.currentTimeMillis() - it.timestamp) / (1000L * 60L * 60L) } ?: 24L
        if (hours >= 8L) NotificationHelper.showReminder(applicationContext, batch)
        return Result.success()
    }
}

object ExportHelper {
    fun exportToCsv(context: Context, batch: Batch, entries: List<ClimateEntry>): File {
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "reshme_namma_${batch.batchName}_${System.currentTimeMillis()}.csv")
        file.bufferedWriter().use { writer ->
            writer.write("Date,Time,Entry Time,Temperature C,Humidity %,Status,Day,Stage,Notes\n")
            entries.forEach {
                writer.write("${DateUtils.shortDate(it.timestamp)},${DateUtils.time(it.timestamp)},${it.entryTime},${it.temperature},${it.humidity},${it.climateStatus},${it.dayNumber},${it.stage},\"${it.notes.replace("\"", "'")}\"\n")
            }
        }
        return file
    }

    fun exportToPdf(context: Context, batch: Batch, entries: List<ClimateEntry>, harvest: Harvest?): File {
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "reshme_namma_${batch.batchName}_report_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = 24f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("Reshme-Namma Batch Report", 50f, 55f, paint)
        paint.textSize = 14f
        paint.typeface = Typeface.DEFAULT
        val avgTemp = entries.map { it.temperature }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgHum = entries.map { it.humidity }.average().takeIf { !it.isNaN() } ?: 0.0
        val lines = mutableListOf(
            "Batch: ${batch.batchName}",
            "Breed: ${batch.breed}",
            "Duration: ${DateUtils.shortDate(batch.startDate)} to ${batch.endDate?.let(DateUtils::shortDate) ?: "Ongoing"}",
            "Entries logged: ${entries.size}",
            "Average Temperature: ${"%.1f".format(avgTemp)} C",
            "Average Humidity: ${"%.1f".format(avgHum)}%",
            "Safe entries: ${entries.count { it.climateStatus == "SAFE" }}/${entries.size}"
        )
        harvest?.let { lines += listOf("Harvest cocoons: ${it.cocoonsCount}", "Weight: ${it.weight} kg", "Quality: ${it.quality}") }
        var y = 105f
        lines.forEach { canvas.drawText(it, 50f, y, paint); y += 24f }
        doc.finishPage(page)
        doc.writeTo(FileOutputStream(file))
        doc.close()
        return file
    }
}
