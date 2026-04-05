/// FindMeTester SDK for Flutter
///
/// - Auto-registers app metadata on first init
/// - Sends daily heartbeat via workmanager
/// - No extra permissions required
///
/// Usage:
///   await FindMeTester.init('fmt_your_sdk_key');
library findmetester;

import 'dart:convert';
import 'dart:io';

import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:package_info_plus/package_info_plus.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:workmanager/workmanager.dart';

const _baseUrl = 'https://findmetester.dev/api';
const _storageVersion = 'fmt_registered_version';
const _storageSdkKey = 'fmt_sdk_key';
const _storageLastHeartbeat = 'fmt_last_heartbeat';
const _heartbeatTask = 'dev.findmetester.heartbeat';
const _heartbeatIntervalMs = 24 * 60 * 60 * 1000;

/// Top-level callback for Workmanager (must be top-level or static)
@pragma('vm:entry-point')
void callbackDispatcher() {
  Workmanager().executeTask((task, inputData) async {
    if (task == _heartbeatTask) {
      final prefs = await SharedPreferences.getInstance();
      final sdkKey = prefs.getString(_storageSdkKey);
      if (sdkKey != null) {
        final info = await PackageInfo.fromPlatform();
        await _postHeartbeat(sdkKey, info.packageName);
      }
    }
    return true;
  });
}

Future<void> _postHeartbeat(String sdkKey, String packageName) async {
  try {
    final res = await http.post(
      Uri.parse('$_baseUrl/sdk/heartbeat'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({
        'sdkKey': sdkKey,
        'packageName': packageName,
        'timestamp': DateTime.now().millisecondsSinceEpoch,
      }),
    );
    if (res.statusCode == 200) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setInt(_storageLastHeartbeat, DateTime.now().millisecondsSinceEpoch);
    }
  } catch (_) {}
}

class FindMeTester {
  static const _channel = MethodChannel('dev.findmetester/icon');

  static Future<void> init(String sdkKey) async {
    if (sdkKey.isEmpty || !Platform.isAndroid) return;

    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_storageSdkKey, sdkKey);

    try {
      await _registerIfNeeded(sdkKey, prefs);
    } catch (e) {
      print('[FindMeTester] Registration failed: $e');
    }

    // Schedule daily heartbeat
    await Workmanager().initialize(callbackDispatcher);
    await Workmanager().registerPeriodicTask(
      _heartbeatTask,
      _heartbeatTask,
      frequency: const Duration(hours: 24),
      constraints: Constraints(networkType: NetworkType.connected),
      existingWorkPolicy: ExistingWorkPolicy.keep,
    );
  }

  static Future<void> _registerIfNeeded(String sdkKey, SharedPreferences prefs) async {
    final info = await PackageInfo.fromPlatform();
    final registered = prefs.getString(_storageVersion);
    if (registered == info.version) return;

    String? appIcon;
    try {
      appIcon = await _channel.invokeMethod<String>('getAppIconBase64');
    } on MissingPluginException {
      // optional
    }

    final res = await http.post(
      Uri.parse('$_baseUrl/sdk/register'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({
        'sdkKey': sdkKey,
        'packageName': info.packageName,
        'appName': info.appName,
        'versionName': info.version,
        if (appIcon != null) 'appIcon': appIcon,
      }),
    );

    if (res.statusCode == 200) {
      await prefs.setString(_storageVersion, info.version);
    }
  }
}
