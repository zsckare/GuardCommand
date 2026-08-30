import '../../../features/auth/state/auth_controller.dart';
import '../../../features/schedule/state/schedule_controller.dart';
import '../connectivity/connectivity_controller.dart';
import 'sync_engine.dart';
import 'sync_status_controller.dart';

/// Connects connectivity/auth changes with the durable sync engine.
class SyncCoordinator {
  SyncCoordinator({
    required ConnectivityController connectivityController,
    required AuthController authController,
    required ScheduleController scheduleController,
    required SyncEngine syncEngine,
    required SyncStatusController statusController,
  })  : _connectivityController = connectivityController,
        _authController = authController,
        _scheduleController = scheduleController,
        _syncEngine = syncEngine,
        _statusController = statusController;

  final ConnectivityController _connectivityController;
  final AuthController _authController;
  final ScheduleController _scheduleController;
  final SyncEngine _syncEngine;
  final SyncStatusController _statusController;

  bool _started = false;
  bool _wasOffline = false;
  AuthStatus? _lastAuthStatus;

  void start() {
    if (_started) return;

    _started = true;
    _wasOffline = _connectivityController.isOffline;
    _lastAuthStatus = _authController.status;

    _connectivityController.addListener(_handleStateChanged);
    _authController.addListener(_handleStateChanged);

    _statusController.refresh();
    _tryFlush();
  }

  void _handleStateChanged() {
    final isOffline = _connectivityController.isOffline;
    final authStatus = _authController.status;

    final cameOnline = _wasOffline && !isOffline;
    final becameAuthenticated =
        _lastAuthStatus != AuthStatus.authenticated &&
        authStatus == AuthStatus.authenticated;

    _wasOffline = isOffline;
    _lastAuthStatus = authStatus;

    // Also clears the visible counts immediately after logout/account changes.
    _statusController.refresh();

    if (cameOnline || becameAuthenticated) {
      _tryFlush();
    }
  }

  Future<void> _tryFlush() async {
    if (_connectivityController.isOffline ||
        _authController.status != AuthStatus.authenticated) {
      return;
    }

    await _syncEngine.flush();
    await _scheduleController.refreshLoadedOperationalData();
  }

  void dispose() {
    if (!_started) return;
    _connectivityController.removeListener(_handleStateChanged);
    _authController.removeListener(_handleStateChanged);
    _started = false;
  }
}
