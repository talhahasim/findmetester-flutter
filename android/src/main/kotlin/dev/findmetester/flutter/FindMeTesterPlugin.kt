package dev.findmetester.flutter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.util.Base64
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import java.io.ByteArrayOutputStream

/**
 * Flutter platform plugin to extract app icon as base64.
 *
 * Add to your FlutterApplication or register via plugin registry.
 */
class FindMeTesterPlugin : FlutterPlugin, MethodChannel.MethodCallHandler {
    private lateinit var channel: MethodChannel
    private lateinit var binding: FlutterPlugin.FlutterPluginBinding

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        this.binding = binding
        channel = MethodChannel(binding.binaryMessenger, "dev.findmetester/icon")
        channel.setMethodCallHandler(this)
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel.setMethodCallHandler(null)
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        if (call.method == "getAppIconBase64") {
            try {
                val context = binding.applicationContext
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(context.packageName, 0)
                val drawable = pm.getApplicationIcon(appInfo)

                val bitmap = if (drawable is BitmapDrawable) {
                    drawable.bitmap
                } else {
                    val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, 128, 128)
                    drawable.draw(canvas)
                    bmp
                }

                val scaled = if (bitmap.width > 128 || bitmap.height > 128) {
                    Bitmap.createScaledBitmap(bitmap, 128, 128, true)
                } else {
                    bitmap
                }

                val stream = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.PNG, 90, stream)
                val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

                result.success(base64)
            } catch (e: Exception) {
                result.error("ICON_ERROR", e.message, null)
            }
        } else {
            result.notImplemented()
        }
    }
}
