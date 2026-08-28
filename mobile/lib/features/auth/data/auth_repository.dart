import '../../../core/api/api_client.dart';
import '../../../core/storage/secure_storage.dart';
import '../models/auth_session.dart';

class AuthRepository {
  const AuthRepository({
    required ApiClient apiClient,
    required SecureStorage secureStorage,
  })  : _apiClient = apiClient,
        _secureStorage = secureStorage;

  final ApiClient _apiClient;
  final SecureStorage _secureStorage;

  Future<bool> hasSession() async {
    final accessToken =
        await _secureStorage.getAccessToken();
    final refreshToken =
        await _secureStorage.getRefreshToken();

    return accessToken != null &&
        refreshToken != null;
  }

  Future<void> login({
    required String tenantCode,
    required String employeeNumber,
    required String password,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/auth/employee/login',
      authenticated: false,
      body: {
        'tenantCode': tenantCode.trim().toUpperCase(),
        'employeeNumber': employeeNumber.trim(),
        'password': password,
      },
    );

    final session =
        AuthSession.fromJson(response);

    await _secureStorage.setTokens(
      accessToken: session.accessToken,
      refreshToken: session.refreshToken,
    );
  }

  Future<void> logout() {
    return _secureStorage.clearTokens();
  }
}
