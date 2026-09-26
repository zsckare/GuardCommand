// ignore_for_file: deprecated_member_use

import 'dart:html' as html;

/// Browser-only storage used by the temporary GuardCommand Web demo.
///
/// This intentionally uses sessionStorage instead of pretending to provide the
/// same security guarantees as iOS Keychain / Android encrypted storage. Tokens
/// disappear when the browser session ends, which is appropriate for demos.
class SecureStorage {
  const SecureStorage();

  static const _accessTokenKey = 'access_token';
  static const _refreshTokenKey = 'refresh_token';
  static const _rememberedTenantCodeKey = 'remembered_tenant_code';
  static const _rememberedEmployeeNumberKey = 'remembered_employee_number';

  Future<String?> getAccessToken() async =>
      html.window.sessionStorage[_accessTokenKey];

  Future<String?> getRefreshToken() async =>
      html.window.sessionStorage[_refreshTokenKey];

  Future<String?> getRememberedTenantCode() async =>
      html.window.localStorage[_rememberedTenantCodeKey];

  Future<String?> getRememberedEmployeeNumber() async =>
      html.window.localStorage[_rememberedEmployeeNumberKey];

  Future<void> setRememberedLogin({
    required String tenantCode,
    required String employeeNumber,
  }) async {
    html.window.localStorage[_rememberedTenantCodeKey] = tenantCode;
    html.window.localStorage[_rememberedEmployeeNumberKey] = employeeNumber;
  }

  Future<void> setTokens({
    required String accessToken,
    required String refreshToken,
  }) async {
    html.window.sessionStorage[_accessTokenKey] = accessToken;
    html.window.sessionStorage[_refreshTokenKey] = refreshToken;
  }

  Future<void> clearTokens() async {
    html.window.sessionStorage.remove(_accessTokenKey);
    html.window.sessionStorage.remove(_refreshTokenKey);
  }
}
