import 'package:flutter/material.dart';

import '../../navigation/presentation/main_shell.dart';
import '../../schedule/state/schedule_controller.dart';
import '../state/auth_controller.dart';
import 'login_page.dart';

/// Chooses the root screen according to authentication state.
class AuthGate extends StatelessWidget {
  const AuthGate({
    required this.authController,
    required this.scheduleController,
    super.key,
  });

  final AuthController authController;
  final ScheduleController scheduleController;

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
            );

          case AuthStatus.unauthenticated:
            return LoginPage(
              authController: authController,
            );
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
      body: Center(
        child: CircularProgressIndicator(),
      ),
    );
  }
}
