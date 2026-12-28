package com.focus.app
import android.app.usage.*
import android.content.*
import android.net.Uri
import java.io.File
import java.time.*

fun Context.prefs() = getSharedPreferences("focus", Context.MODE_PRIVATE)
fun Context.limits(): Map<String, Int> = prefs().all.filterKeys { it.startsWith("limit_") }
    .map { it.key.removePrefix("limit_") to it.value as Int }.toMap()
fun Context.video(pkg: String) = File(filesDir, "$pkg.video")
/** Private copy: survives restarts, even if the gallery original is deleted. */
fun Context.saveVideo(pkg: String, uri: Uri): Boolean = runCatching {
    val tmp = File(filesDir, "$pkg.tmp")
    contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { i.copyTo(it) } }
    check(tmp.renameTo(video(pkg)))
}.isSuccess
fun Context.label(pkg: String) = runCatching {
    packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
}.getOrDefault(pkg)

/** Foreground milliseconds per package for one day, from usage events. */
fun Context.usage(day: LocalDate = LocalDate.now()): Map<String, Long> {
    val zone = ZoneId.systemDefault()
    val from = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val to = minOf(day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), System.currentTimeMillis())
    val events = getSystemService(UsageStatsManager::class.java).queryEvents(from - 10_800_000, to)
    val open = HashMap<String, MutableSet<String>>()
    val start = HashMap<String, Long>()
    val total = HashMap<String, Long>()
    fun close(p: String, t: Long) {
        val s = start.remove(p) ?: return
        total[p] = (total[p] ?: 0) + maxOf(0, t - maxOf(s, from))
    }
    val e = UsageEvents.Event()
    while (events.getNextEvent(e)) {
        val p = e.packageName
        when (e.eventType) {
            1 -> { open.getOrPut(p) { mutableSetOf() }.add(e.className ?: ""); start.putIfAbsent(p, e.timeStamp) }
            2, 23 -> { open[p]?.remove(e.className ?: ""); if (open[p].isNullOrEmpty()) close(p, e.timeStamp) }
            26 -> { start.keys.toList().forEach { close(it, e.timeStamp) }; open.clear() } // shutdown
        }
    }
    start.keys.toList().forEach { close(it, to) }
    return total
}
/** Android prunes old events, so keep the highest total seen for each day. */
fun Context.history(day: LocalDate): Long {
    val live = usage(day).filterKeys { it in limits() }.values.sum()
    val best = maxOf(live, prefs().getLong("day_$day", 0))
    prefs().edit().putLong("day_$day", best).apply()
    return best
}
