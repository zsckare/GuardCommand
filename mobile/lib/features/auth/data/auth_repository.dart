import '../../../core/api/api_client.dart';
import '../../../core/storage/secure_storage.dart';
import '../models/auth_session.dart';

/// Data layer for employee authentication.
///
/// The repository hides API/storage details from AuthController.
/// This is the same Repository pattern commonly used in Kotlin applications.
class AuthRepository {
  const AuthRepository({
    required ApiClient apiClient,
    required SecureStorage secureStorage,
  })  : _apiClient = apiClient,
        _secureStorage = secureStorage;

  final ApiClient _apiClient;
  final SecureStorage _secureStorage;

  /// Returns true when both tokens exist locally.
  ///
  /// For now this is enough to restore a session visually. Later we will add
  /// refresh-token validation so an expired access token can be renewed.
  Future<bool> hasSession() async {
    final accessToken =
        await _secureStorage.getAccessToken();
    final refreshToken =
        await _secureStorage.getRefreshToken();

    return accessToken != null &&
        refreshToken != null;
  }

  /// Authenticates an employee using the mobile-specific login endpoint.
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

  /// Clears the local session.
  Future<void> logout() {
    return _secureStorage.clearTokens();
  }
}
