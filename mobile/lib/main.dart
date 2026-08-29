import 'package:flutter/material.dart';

import 'app/app.dart';
import 'core/api/api_client.dart';
import 'core/storage/secure_storage.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/state/auth_controller.dart';
import 'features/schedule/data/schedule_repository.dart';
import 'features/schedule/state/schedule_controller.dart';

/// Application entry point and current lightweight dependency container.
///
/// We keep dependency wiring explicit while GuardCommand Mobile is still small.
/// This makes the flow easy to understand without introducing Provider/Riverpod
/// before we actually need a larger dependency graph.
Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  const secureStorage = SecureStorage();

  final apiClient = ApiClient(
    secureStorage: secureStorage,
  );

  final authRepository = AuthRepository(
    apiClient: apiClient,
    secureStorage: secureStorage,
  );

  final authController = AuthController(
    authRepository: authRepository,
  );

  // ApiClient is shared by every repository. When refresh is no longer possible,
  // propagate that event to AuthController so AuthGate returns to Login.
  apiClient.onSessionExpired = authController.handleSessionExpired;

  final scheduleRepository = ScheduleRepository(
    apiClient: apiClient,
  );

  final scheduleController = ScheduleController(
    scheduleRepository: scheduleRepository,
  );

  await authController.initialize();

  runApp(
    GuardCommandApp(
      authController: authController,
      scheduleController: scheduleController,
    ),
  );
}
