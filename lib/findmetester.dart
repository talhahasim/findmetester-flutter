import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

/// Checks testers in on FindMeTester on the days they open the app. Android only; does nothing elsewhere.
abstract final class FindMeTester {
  static const _channel = MethodChannel('dev.findmetester/sdk');

  static bool get _android => !kIsWeb && defaultTargetPlatform == TargetPlatform.android;

  /// Call once at startup, after `WidgetsFlutterBinding.ensureInitialized()`.
  /// A debug build shows up on the site. A release build sends nothing until a tester connects this phone.
  static Future<void> init(String sdkKey) async {
    if (_android) await _channel.invokeMethod<void>('init', sdkKey);
  }

  /// Only needed if you hand over the token yourself. False if the token is malformed.
  static Future<bool> setTesterToken(String token) async =>
      _android && (await _channel.invokeMethod<bool>('setTesterToken', token) ?? false);
}
