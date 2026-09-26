import 'package:flutter/material.dart';

import '../core/offline/connectivity/connectivity_controller.dart';
import '../core/offline/sync/sync_status_controller.dart';
import '../core/offline/sync/sync_engine.dart';
import '../features/auth/presentation/auth_gate.dart';
import '../features/auth/state/auth_controller.dart';
import '../features/schedule/state/schedule_controller.dart';
import '../features/time_off/state/time_off_controller.dart';
import '../features/notifications/state/notifications_controller.dart';
import '../features/self_service/data/mobile_self_service_repository.dart';
import 'theme/app_theme.dart';
import 'widgets/web_demo_frame.dart';

/// Root widget for GuardCommand Mobile.
class GuardCommandApp extends StatelessWidget {
  const GuardCommandApp({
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
    return MaterialApp(
      title: 'GuardCommand',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      home: WebDemoFrame(
        child: AuthGate(
        authController: authController,
        scheduleController: scheduleController,
        connectivityController: connectivityController,
        syncStatusController: syncStatusController,
        syncEngine: syncEngine,
        timeOffController: timeOffController,
        notificationsController: notificationsController,
          mobileSelfServiceRepository: mobileSelfServiceRepository,
        ),
      ),
    );
  }
}
