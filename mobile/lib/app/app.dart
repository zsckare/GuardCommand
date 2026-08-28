import 'package:flutter/material.dart';

import '../features/auth/presentation/auth_gate.dart';
import '../features/auth/state/auth_controller.dart';
import '../features/schedule/state/schedule_controller.dart';
import 'theme/app_theme.dart';

/// Root widget for GuardCommand Mobile.
class GuardCommandApp extends StatelessWidget {
  const GuardCommandApp({
    required this.authController,
    required this.scheduleController,
    super.key,
  });

  final AuthController authController;
  final ScheduleController scheduleController;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'GuardCommand',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      home: AuthGate(
        authController: authController,
        scheduleController: scheduleController,
      ),
    );
  }
}
