# findmetester

Automatic daily check-in for [FindMeTester](https://findmetester.com) closed tests on Android. Your testers connect their phone once and don't have to check in by hand.

## Install

```yaml
# pubspec.yaml
dependencies:
  findmetester:
    git:
      url: https://github.com/talhahasim/findmetester-flutter.git
      ref: 2.0.0
```

Then run `flutter pub get`.

## Use

Get your key on the [Add app](https://findmetester.com/apps/new) page and start the SDK once, when your app starts.

```dart
import 'package:findmetester/findmetester.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  FindMeTester.init('fmt_your_sdk_key');
  runApp(const MyApp());
}
```

It does nothing on other platforms.

Run a debug build once. The app then shows up on FindMeTester with its name, package and icon.

## What it does

- **Debug builds** report the app's name, package, version and icon each time they start.
- **Release builds** send, schedule and show nothing until a tester opens the connect link on FindMeTester and agrees in the dialog.
- After that the app checks in once a day while it is installed and online, and stops when the test ends.
- It sends the SDK key, the package name, the tester's token and the app details above. No device identifiers and no usage data. Mention it in your Data safety form.

## Requirements

Flutter 3.10 or higher.

## License

MIT
