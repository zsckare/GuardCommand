import 'package:flutter/material.dart';

import '../../../core/offline/connectivity/connectivity_controller.dart';
import '../../../core/offline/sync/sync_status_controller.dart';
import '../../../core/offline/sync/sync_engine.dart';
import '../../navigation/presentation/main_shell.dart';
import '../../schedule/state/schedule_controller.dart';
import '../../time_off/state/time_off_controller.dart';
import '../../notifications/state/notifications_controller.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../state/auth_controller.dart';
import 'login_page.dart';

/// Chooses the root screen according to authentication state.
class AuthGate extends StatelessWidget {
  const AuthGate({
    required this.authController,
    required this.scheduleController,
    required this.connectivityController,
    required this.syncStatusController,
    required this.syncEngine,
    required this.timeOffController,
    required this.notificationsController,
    required this.mobileSelfServiceRepository,
    super.key,
  });

  final AuthController authController;
  final ScheduleController scheduleController;
  final ConnectivityController connectivityController;
  final SyncStatusController syncStatusController;
  final SyncEngine syncEngine;
  final TimeOffController timeOffController;
  final NotificationsController notificationsController;
  final MobileSelfServiceRepository mobileSelfServiceRepository;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: authController,
      builder: (context, _) {
        switch (authController.status) {
          case AuthStatus.checking:
            return const _LoadingScreen();
          case AuthStatus.authenticated:
            return MainShell(
              authController: authController,
              scheduleController: scheduleController,
              connectivityController: connectivityController,
              syncStatusController: syncStatusController,
              syncEngine: syncEngine,
              timeOffController: timeOffController,
              notificationsController: notificationsController,
              mobileSelfServiceRepository: mobileSelfServiceRepository,
            );
          case AuthStatus.unauthenticated:
            return LoginPage(authController: authController);
        }
      },
    );
  }
}

class _LoadingScreen extends StatelessWidget {
  const _LoadingScreen();

  @override
  Widget build(BuildContext context) {
    return const Scaffold(
      body: Center(child: CircularProgressIndicator()),
    );
  }
}
