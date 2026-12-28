package dev.findmetester.sdk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal class CheckInWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = FindMeTester.prefs(applicationContext)
        val key = prefs.getString("key", null) ?: return Result.success()
        val token = prefs.getString("token", null)
        val debug = FindMeTester.isDebug(applicationContext)
        // Opened offline and online again only after midnight: that day is over, today needs its own opening.
        val opened = prefs.getLong("opened", -1) == FindMeTester.today()

        return try {
            // A debug build reports itself on every start, so the developer sees it on the site at once.
            if (debug || (token != null && prefs.getString("registered", null) != key)) {
                val info = body(key).put("appName", name()).put("versionName", version()).put("appIcon", icon())
                if (post("register", info).first == 200) prefs.edit().putString("registered", key).apply()
            }
            if (token == null || !opened) return Result.success()
            val setup = token == FindMeTester.SETUP
            val (code, reply) = post("heartbeat", body(key).put("opened", true).apply { if (!setup) put("testerToken", token) })
            when {
                // The key, the package or the test is no longer valid: stop instead of asking forever.
                code == 404 || (code == 200 && (setup || reply.optString("result") == "unknown_tester")) -> {
                    FindMeTester.disconnect(applicationContext)
                    Result.success()
                }
                code == 200 -> {
                    prefs.edit().putLong("sent", System.currentTimeMillis()).apply()
                    Result.success()
                }
                code >= 500 -> Result.retry()
                else -> Result.failure()
            }
        } catch (e: IOException) {
            Result.retry()
        }
    }

    private fun body(key: String) = JSONObject().put("sdkKey", key).put("packageName", applicationContext.packageName)

    private fun name() = applicationContext.applicationInfo.loadLabel(applicationContext.packageManager).toString()

    private fun version(): String? =
        applicationContext.packageManager.getPackageInfo(applicationContext.packageName, 0).versionName

    private fun icon(): String? = try {
        val drawable = applicationContext.packageManager.getApplicationIcon(applicationContext.packageName)
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, 128, 128)
        drawable.draw(Canvas(bitmap))
        val png = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Base64.encodeToString(png.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        null // The site shows the app's first letter instead.
    }

    private fun post(path: String, json: JSONObject): Pair<Int, JSONObject> {
        val http = URL("https://findmetester.com/api/sdk/$path").openConnection() as HttpURLConnection
        try {
            http.requestMethod = "POST"
            http.setRequestProperty("Content-Type", "application/json")
            http.connectTimeout = 15_000
            http.readTimeout = 15_000
            http.doOutput = true
            http.outputStream.use { it.write(json.toString().toByteArray()) }
            val code = http.responseCode
            val text = if (code == 200) http.inputStream.bufferedReader().use { it.readText() } else "{}"
            val reply = try { JSONObject(text) } catch (e: org.json.JSONException) { JSONObject() }
            return code to reply
        } finally {
            http.disconnect()
        }
    }
}
