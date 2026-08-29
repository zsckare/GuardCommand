/// Application-level configuration values.
class AppConfig {
  const AppConfig._();

  /// Base URL used by every backend request.
  ///
  /// String.fromEnvironment allows us to change the backend URL without
  /// changing source code:
  ///
  /// flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8080
  ///
  /// 10.0.2.2 is Android Emulator's special address for the host computer.
  static const apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://antonios-mac-mini.tail4c6258.ts.net:8080',
  );
}
