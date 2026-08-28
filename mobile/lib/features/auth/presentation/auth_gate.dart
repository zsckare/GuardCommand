import 'package:flutter/material.dart';

import '../../home/presentation/home_page.dart';
import '../state/auth_controller.dart';
import 'login_page.dart';

class AuthGate extends StatelessWidget {
  const AuthGate({
    required this.authController,
    super.key,
  });

  final AuthController authController;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: authController,
      builder: (context, _) {
        switch (authController.status) {
          case AuthStatus.checking:
            return const _LoadingScreen();

          case AuthStatus.authenticated:
            return HomePage(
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
