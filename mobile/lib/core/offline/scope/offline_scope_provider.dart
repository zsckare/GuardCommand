import '../../../features/auth/state/auth_controller.dart';

/// Resolves the authenticated identity used to partition all offline data.
///
/// Tenant + employee number are already normalized and remembered by
/// AuthController after successful login. We intentionally return no scope while
/// unauthenticated so cached operational data and queued mutations can never be
/// read/replayed under a different session.
class OfflineScopeProvider {
  const OfflineScopeProvider({
    required AuthController authController,
  }) : _authController = authController;

  final AuthController _authController;

  String? get currentScopeKey {
    if (_authController.status != AuthStatus.authenticated) {
      return null;
    }

    final tenant =
        _authController.rememberedTenantCode?.trim().toUpperCase();
    final employee =
        _authController.rememberedEmployeeNumber?.trim();

    if (tenant == null ||
        tenant.isEmpty ||
        employee == null ||
        employee.isEmpty) {
      return null;
    }

    return '$tenant::$employee';
  }
}
