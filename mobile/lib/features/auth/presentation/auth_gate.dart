import 'package:flutter/material.dart';

import '../../navigation/presentation/main_shell.dart';
import '../state/auth_controller.dart';
import 'login_page.dart';

/// Chooses the root screen according to authentication state.
///
/// Instead of manually pushing Login/Home routes, this widget reacts to the
/// AuthController. When authentication state changes, the correct root view
/// is rendered automatically.
class AuthGate extends StatelessWidget {
  const AuthGate({
    required this.authController,
    super.key,
  });

  final AuthController authController;

  @override
  Widget build(BuildContext context) {
    // ListenableBuilder subscribes to ChangeNotifier updates.
    return ListenableBuilder(
      listenable: authController,
      builder: (context, _) {
        switch (authController.status) {
          case AuthStatus.checking:
            return const _LoadingScreen();

          case AuthStatus.authenticated:
            return MainShell(
              authController: authController,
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
