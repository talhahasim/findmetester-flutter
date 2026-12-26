package dev.findmetester.sdk

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle

/**
 * Opened by findmetester://<package>/link?token=... from the FindMeTester site.
 * Any page can open such a link, so the person holding the phone has to agree first.
 */
class LinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = intent?.data?.takeIf { it.isHierarchical }?.getQueryParameter("token")
        if (token == null || !FindMeTester.isToken(token)) return finish()
        AlertDialog.Builder(this)
            .setTitle(R.string.findmetester_title)
            .setMessage(getString(R.string.findmetester_message, applicationInfo.loadLabel(packageManager)))
            .setPositiveButton(R.string.findmetester_connect) { _, _ ->
                FindMeTester.setTesterToken(this, token)
                // Opens the app, so that init() runs even where it is called from JavaScript or Dart.
                packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
            }
            .setNegativeButton(R.string.findmetester_cancel, null)
            .setOnDismissListener { finish() }
            .show()
    }
}
