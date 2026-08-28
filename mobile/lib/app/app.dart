import 'package:flutter/material.dart';

import '../features/auth/presentation/auth_gate.dart';
import '../features/auth/state/auth_controller.dart';
import 'theme/app_theme.dart';

/// Root widget for GuardCommand Mobile.
///
/// MaterialApp is the top-level Flutter widget that configures things such as:
/// theme, navigation context, application title, and the first screen.
///
/// Comparable ideas:
/// - SwiftUI: App + root View
/// - Android Compose: MaterialTheme + root composable
class GuardCommandApp extends StatelessWidget {
  const GuardCommandApp({
    required this.authController,
    super.key,
  });

  /// Shared authentication state for the whole app.
  final AuthController authController;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'GuardCommand',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,

      // AuthGate decides whether the employee sees Login or the main app.
      home: AuthGate(
        authController: authController,
      ),
    );
  }
}
