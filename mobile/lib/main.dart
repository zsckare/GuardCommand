import 'package:flutter/material.dart';

import 'app/app.dart';
import 'core/api/api_client.dart';
import 'core/storage/secure_storage.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/state/auth_controller.dart';

/// Application entry point.
///
/// In Kotlin/Android this is conceptually similar to bootstrapping the
/// application before showing the first Activity/Compose screen.
/// In SwiftUI it is similar to preparing dependencies before the root View.
///
/// We initialize the authentication dependencies manually for now.
/// Later, if the app grows, we could introduce a dependency-injection package.
Future<void> main() async {
  // Required because we use platform plugins (secure storage) before runApp().
  WidgetsFlutterBinding.ensureInitialized();

  // Stores access/refresh tokens using the device's secure storage.
  const secureStorage = SecureStorage();

  // Shared HTTP client used by repositories to communicate with the backend.
  final apiClient = ApiClient(
    secureStorage: secureStorage,
  );

  // Repository responsible for authentication-related data operations.
  final authRepository = AuthRepository(
    apiClient: apiClient,
    secureStorage: secureStorage,
  );

  // Controller keeps the authentication state used by the UI.
  final authController = AuthController(
    authRepository: authRepository,
  );

  // Before showing the app, check whether we already have a saved session.
  await authController.initialize();

  runApp(
    GuardCommandApp(
      authController: authController,
    ),
  );
}
