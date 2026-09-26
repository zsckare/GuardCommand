class SecureStorage {
  const SecureStorage();

  Future<String?> getAccessToken() async => null;
  Future<String?> getRefreshToken() async => null;
  Future<String?> getRememberedTenantCode() async => null;
  Future<String?> getRememberedEmployeeNumber() async => null;

  Future<void> setRememberedLogin({
    required String tenantCode,
    required String employeeNumber,
  }) async {}

  Future<void> setTokens({
    required String accessToken,
    required String refreshToken,
  }) async {}

  Future<void> clearTokens() async {}
}
