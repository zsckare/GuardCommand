import 'package:flutter/foundation.dart';

import '../../../core/api/api_exception.dart';
import '../data/auth_repository.dart';

/// High-level authentication states the UI understands.
enum AuthStatus {
  checking,
  authenticated,
  unauthenticated,
}

/// Holds and publishes authentication state.
///
/// ChangeNotifier is a lightweight observable object:
/// - Kotlin analogy: a simple ViewModel exposing observable state.
/// - Swift analogy: ObservableObject.
///
/// Widgets using ListenableBuilder rebuild when notifyListeners() is called.
class AuthController extends ChangeNotifier {
  AuthController({
    required AuthRepository authRepository,
  }) : _authRepository = authRepository;

  final AuthRepository _authRepository;

  AuthStatus _status = AuthStatus.checking;
  bool _isSubmitting = false;
  String? _errorMessage;

  String? _rememberedTenantCode;
  String? _rememberedEmployeeNumber;

  AuthStatus get status => _status;
  bool get isSubmitting => _isSubmitting;
  String? get errorMessage => _errorMessage;

  String? get rememberedTenantCode =>
      _rememberedTenantCode;

  String? get rememberedEmployeeNumber =>
      _rememberedEmployeeNumber;

  /// Restores the authentication state when the application launches.
  Future<void> initialize() async {
    final results = await Future.wait([
      _authRepository.hasSession(),
      _authRepository.getRememberedLogin(),
    ]);

    final hasSession = results[0] as bool;
    final remembered = results[1] as ({
      String? tenantCode,
      String? employeeNumber,
    });

    _rememberedTenantCode =
        remembered.tenantCode;
    _rememberedEmployeeNumber =
        remembered.employeeNumber;

    _status = hasSession
        ? AuthStatus.authenticated
        : AuthStatus.unauthenticated;

    notifyListeners();
  }

  /// Runs the login flow and updates observable UI state.
  Future<bool> login({
    required String tenantCode,
    required String employeeNumber,
    required String password,
  }) async {
    _isSubmitting = true;
    _errorMessage = null;
    notifyListeners();

    try {
      await _authRepository.login(
        tenantCode: tenantCode,
        employeeNumber: employeeNumber,
        password: password,
      );

      // Keep the controller in sync with the values AuthRepository just
      // persisted after a successful login.
      _rememberedTenantCode =
          tenantCode.trim().toUpperCase();
      _rememberedEmployeeNumber =
          employeeNumber.trim();

      _status = AuthStatus.authenticated;
      return true;
    } on ApiException catch (error) {
      _errorMessage = error.message;
      return false;
    } catch (_) {
      _errorMessage =
          'An unexpected error occurred. Please try again.';
      return false;
    } finally {
      _isSubmitting = false;
      notifyListeners();
    }
  }

  /// Clears the local session and returns the UI to Login.
  Future<void> logout() async {
    await _authRepository.logout();

    _status = AuthStatus.unauthenticated;
    _errorMessage = null;

    notifyListeners();
  }


  /// Called globally by ApiClient when an access token cannot be refreshed.
  /// The remembered Tenant Code / Employee ID remain stored for the next login.
  Future<void> handleSessionExpired() async {
    await _authRepository.logout();

    _status = AuthStatus.unauthenticated;
    _errorMessage =
        'Session Expired. Please sign in again.';

    notifyListeners();
  }

  /// Removes the previous login error as soon as the user edits the form.
  void clearError() {
    if (_errorMessage == null) return;

    _errorMessage = null;
    notifyListeners();
  }
}
