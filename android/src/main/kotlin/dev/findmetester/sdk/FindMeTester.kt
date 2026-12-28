package dev.findmetester.sdk

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Checks testers in on FindMeTester on the days they open the app.
 *
 * Call [init] at startup. A debug build then reports its name, package and icon, so that the
 * app shows up on the site for its developer. A release build sends and schedules nothing
 * until a tester connects the phone from the site (see [LinkActivity]).
 */
object FindMeTester {
    private const val WORK = "findmetester"
    private const val HALF_HOUR = 30 * 60_000L
    /** The app owner's own link: reports that the SDK works, without checking anyone in. */
    internal const val SETUP = "setup"
    private val tokenFormat = Regex("^(fmtt_[0-9a-f]{32}|$SETUP)$")
    private var watching = false

    @JvmStatic
    fun init(context: Context, sdkKey: String) {
        if (sdkKey.isBlank()) return
        prefs(context).edit().putString("key", sdkKey.trim()).apply()
        watch(context)
        if (isDebug(context)) enqueue(context)
        // JavaScript and Dart call init when the first screen is already open, too late for watch().
        if (inForeground()) opened(context)
    }

    /** Only needed if you hand over the token yourself instead of using the link. */
    @JvmStatic
    fun setTesterToken(context: Context, token: String): Boolean {
        if (!tokenFormat.matches(token)) return false
        prefs(context).edit().putString("token", token).remove("sent").apply()
        if (inForeground()) opened(context)
        return true
    }

    internal fun isToken(token: String?) = token != null && tokenFormat.matches(token)

    internal fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences("findmetester", Context.MODE_PRIVATE)

    internal fun isDebug(context: Context) =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    /** The UTC day, which is also the day on the site. */
    internal fun today() = System.currentTimeMillis() / 86_400_000L

    internal fun disconnect(context: Context) = prefs(context).edit().remove("token").remove("sent").apply()

    /** Someone has the app on screen. Only this leads to a check-in; background starts never do. */
    private fun opened(context: Context) {
        val p = prefs(context)
        if (p.getString("token", null) == null) return
        // Sent again after a while: the owner may have started the test in the meantime.
        if (p.getLong("opened", -1) == today() && System.currentTimeMillis() - p.getLong("sent", 0) < HALF_HOUR) return
        p.edit().putLong("opened", today()).apply()
        if (p.getString("key", null) != null) enqueue(context)
    }

    private fun enqueue(context: Context) {
        val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "$WORK-now", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<CheckInWorker>().setConstraints(online).build(),
        )
    }

    private fun inForeground(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    private fun watch(context: Context) {
        val app = context.applicationContext as? Application ?: return
        if (watching) return
        watching = true
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                if (activity !is LinkActivity) opened(activity)
            }
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
