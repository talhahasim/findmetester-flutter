# findmetester

Automatic check-in for [FindMeTester](https://findmetester.com) closed tests on Android. Your testers connect their phone once. From then on, opening the app is their check-in for the day.

## Install

```yaml
# pubspec.yaml
dependencies:
  findmetester:
    git:
      url: https://github.com/talhahasim/findmetester-flutter.git
      ref: 2.1.0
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
- After that the app checks in on each day the tester opens it, and stops when the test ends. Nothing runs in the background to keep a tester active.
- It sends the SDK key, the package name, the tester's token and the app details above. No device identifiers. The only thing it says about use is that the app was opened that day. Mention it in your Data safety form.

## Requirements

Flutter 3.10 or higher.

## License

MIT
