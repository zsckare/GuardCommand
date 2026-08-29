import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Wrapper around flutter_secure_storage.
///
/// We keep secure-storage access behind this class so the rest of the app
/// does not need to know how or where tokens are physically stored.
///
/// Similar responsibility to a Keychain wrapper on iOS or encrypted storage
/// abstraction on Android.
class SecureStorage {
  const SecureStorage();

  static const _accessTokenKey = 'access_token';
  static const _refreshTokenKey = 'refresh_token';

  // These values are not credentials. We keep them only to make the next
  // login faster after an employee explicitly signs out.
  static const _rememberedTenantCodeKey =
      'remembered_tenant_code';
  static const _rememberedEmployeeNumberKey =
      'remembered_employee_number';

  /// Platform-backed encrypted key/value storage.
  FlutterSecureStorage get _storage =>
      const FlutterSecureStorage(
        aOptions: AndroidOptions(
          encryptedSharedPreferences: true,
        ),
      );

  Future<String?> getAccessToken() {
    return _storage.read(key: _accessTokenKey);
  }

  Future<String?> getRefreshToken() {
    return _storage.read(key: _refreshTokenKey);
  }

  Future<String?> getRememberedTenantCode() {
    return _storage.read(
      key: _rememberedTenantCodeKey,
    );
  }

  Future<String?> getRememberedEmployeeNumber() {
    return _storage.read(
      key: _rememberedEmployeeNumberKey,
    );
  }

  /// Saves the non-secret identifiers from a successful employee login.
  ///
  /// We intentionally do NOT save the password.
  Future<void> setRememberedLogin({
    required String tenantCode,
    required String employeeNumber,
  }) async {
    await Future.wait([
      _storage.write(
        key: _rememberedTenantCodeKey,
        value: tenantCode,
      ),
      _storage.write(
        key: _rememberedEmployeeNumberKey,
        value: employeeNumber,
      ),
    ]);
  }

  /// Saves both authentication tokens after a successful login.
  Future<void> setTokens({
    required String accessToken,
    required String refreshToken,
  }) async {
    await Future.wait([
      _storage.write(
        key: _accessTokenKey,
        value: accessToken,
      ),
      _storage.write(
        key: _refreshTokenKey,
        value: refreshToken,
      ),
    ]);
  }

  /// Removes only the authentication tokens.
  ///
  /// The remembered tenant/employee identifiers intentionally remain so the
  /// next login can prefill those fields after an explicit logout.
  Future<void> clearTokens() async {
    await Future.wait([
      _storage.delete(key: _accessTokenKey),
      _storage.delete(key: _refreshTokenKey),
    ]);
  }
}