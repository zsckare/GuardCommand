import 'package:flutter/foundation.dart';

/// Application-level configuration values.
class AppConfig {
  const AppConfig._();

  /// Optional backend URL supplied at build/run time.
  ///
  /// Native example:
  /// flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8080
  ///
  /// For the Web demo this can be omitted. The browser then uses its own
  /// origin, allowing Nginx to proxy `/api/*` to Ktor without hardcoding the
  /// Oracle server IP into the Flutter build.
  static const _configuredApiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: '',
  );

  static String get apiBaseUrl {
    if (_configuredApiBaseUrl.isNotEmpty) {
      return _configuredApiBaseUrl;
    }

    if (kIsWeb) {
      return Uri.base.origin;
    }

    return 'http://antonios-mac-mini.tail4c6258.ts.net:8080';
  }
}
