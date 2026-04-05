# FindMeTester Flutter SDK

Integrate your Flutter Android app with the [FindMeTester](https://findmetester.com) testing platform.

## Features

- Auto-registers app metadata on first init
- Sends daily heartbeat via Workmanager
- Platform plugin for app icon extraction
- No extra permissions required

## Installation

```yaml
dependencies:
  findmetester: ^1.0.0
```

### Dependencies

```yaml
dependencies:
  http: ^1.0.0
  package_info_plus: ^8.0.0
  shared_preferences: ^2.0.0
  workmanager: ^0.5.0
```

## Usage

```dart
import 'package:findmetester/findmetester.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await FindMeTester.init('fmt_your_sdk_key');
  runApp(MyApp());
}
```

## Native Plugin (Optional)

Add `FindMeTesterPlugin.kt` to your Android module and register it for app icon extraction support.

## Get Your SDK Key

1. Go to [findmetester.com](https://findmetester.com)
2. Add your app in the dashboard
3. Copy the SDK key from the app settings

## Requirements

- Flutter 3.0+
- Android only (iOS is no-op)

## License

MIT
