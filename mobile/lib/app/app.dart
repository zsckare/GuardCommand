import 'package:flutter/material.dart';

import '../features/auth/presentation/auth_gate.dart';
import '../features/auth/state/auth_controller.dart';
import 'theme/app_theme.dart';

class GuardCommandApp extends StatelessWidget {
  const GuardCommandApp({
    required this.authController,
    super.key,
  });

  final AuthController authController;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'GuardCommand',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      home: AuthGate(
        authController: authController,
      ),
    );
  }
}
