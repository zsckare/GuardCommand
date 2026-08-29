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

  /// Loads the last successfully used non-secret login identifiers.
  Future<({
    String? tenantCode,
    String? employeeNumber,
  })> getRememberedLogin() async {
    final results = await Future.wait([
      _secureStorage.getRememberedTenantCode(),
      _secureStorage.getRememberedEmployeeNumber(),
    ]);

    return (
      tenantCode: results[0],
      employeeNumber: results[1],
    );
  }

  /// Authenticates an employee using the mobile-specific login endpoint.
  Future<void> login({
    required String tenantCode,
    required String employeeNumber,
    required String password,
  }) async {
    final normalizedTenantCode =
        tenantCode.trim().toUpperCase();
    final normalizedEmployeeNumber =
        employeeNumber.trim();
  print('AuthRepository: login with tenantCode: $normalizedTenantCode, employeeNumber: $normalizedEmployeeNumber');
    final response = await _apiClient.post(
      '/api/v1/auth/employee/login',
      authenticated: false,
      body: {
        'tenantCode': normalizedTenantCode,
        'employeeNumber': normalizedEmployeeNumber,
        'password': password,
      },
    );
    print('AuthRepository: login response: $response');

    final session =
        AuthSession.fromJson(response);

    /*
     * We save the identifiers only AFTER authentication succeeds.
     * A mistyped tenant/employee number will therefore never replace the
     * previously remembered values.
     */
    await Future.wait([
      _secureStorage.setTokens(
        accessToken: session.accessToken,
        refreshToken: session.refreshToken,
      ),
      _secureStorage.setRememberedLogin(
        tenantCode: normalizedTenantCode,
        employeeNumber: normalizedEmployeeNumber,
      ),
    ]);
  }

  /// Clears the authentication tokens.
  ///
  /// Remembered tenant/employee values intentionally survive logout.
  Future<void> logout() {
    return _secureStorage.clearTokens();
  }
}