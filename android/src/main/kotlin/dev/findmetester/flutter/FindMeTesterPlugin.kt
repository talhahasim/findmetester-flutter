package dev.findmetester.flutter

import android.content.Context
import dev.findmetester.sdk.FindMeTester
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class FindMeTesterPlugin : FlutterPlugin, MethodChannel.MethodCallHandler {
    private lateinit var context: Context
    private lateinit var channel: MethodChannel

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        context = binding.applicationContext
        channel = MethodChannel(binding.binaryMessenger, "dev.findmetester/sdk").also { it.setMethodCallHandler(this) }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) = channel.setMethodCallHandler(null)

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        val value = call.arguments as? String ?: return result.error("bad_argument", "Expected a string", null)
        when (call.method) {
            "init" -> { FindMeTester.init(context, value); result.success(null) }
            "setTesterToken" -> result.success(FindMeTester.setTesterToken(context, value))
            else -> result.notImplemented()
        }
    }
}
