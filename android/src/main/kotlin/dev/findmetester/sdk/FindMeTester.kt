package dev.findmetester.sdk

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Checks testers in on FindMeTester once a day.
 *
 * Call [init] at startup. A debug build then reports its name, package and icon, so that the
 * app shows up on the site for its developer. A release build sends and schedules nothing
 * until a tester connects the phone from the site (see [LinkActivity]).
 */
object FindMeTester {
    private const val WORK = "findmetester"
    /** The app owner's own link: reports that the SDK works, without checking anyone in. */
    internal const val SETUP = "setup"
    private val tokenFormat = Regex("^(fmtt_[0-9a-f]{32}|$SETUP)$")

    @JvmStatic
    fun init(context: Context, sdkKey: String) {
        if (sdkKey.isBlank()) return
        prefs(context).edit().putString("key", sdkKey.trim()).apply()
        connect(context)
    }

    /** Only needed if you hand over the token yourself instead of using the link. */
    @JvmStatic
    fun setTesterToken(context: Context, token: String): Boolean {
        if (!tokenFormat.matches(token)) return false
        prefs(context).edit().putString("token", token).remove("day").apply()
        connect(context)
        return true
    }

    internal fun isToken(token: String?) = token != null && tokenFormat.matches(token)

    internal fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences("findmetester", Context.MODE_PRIVATE)

    internal fun isDebug(context: Context) =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    /** Starts the work once both the key and a token are known, in whichever order they came. */
    private fun connect(context: Context) {
        val p = prefs(context)
        if (p.getString("key", null) == null) return
        val hasToken = p.getString("token", null) != null
        if (!hasToken && !isDebug(context)) return
        val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val work = WorkManager.getInstance(context.applicationContext)
        work.enqueueUniqueWork(
            "$WORK-now", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<CheckInWorker>().setConstraints(online).build(),
        )
        if (!hasToken) return
        // Every 8 hours, so that a late run still falls on every UTC day. The worker sends once a day.
        work.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CheckInWorker>(8, TimeUnit.HOURS).setConstraints(online).build(),
        )
    }

    internal fun disconnect(context: Context) {
        prefs(context).edit().remove("token").remove("day").apply()
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK)
    }
}
