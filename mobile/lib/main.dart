import 'package:flutter/material.dart';

import 'app/app.dart';
import 'core/api/api_client.dart';
import 'core/offline/connectivity/connectivity_controller.dart';
import 'core/offline/database/app_database.dart';
import 'core/storage/secure_storage.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/state/auth_controller.dart';
import 'features/schedule/data/schedule_repository.dart';
import 'features/schedule/state/schedule_controller.dart';

/// Application entry point and lightweight dependency container.
Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  const secureStorage = SecureStorage();
  final database = AppDatabase();
  final connectivityController = ConnectivityController();

  final apiClient = ApiClient(secureStorage: secureStorage);
  final authRepository = AuthRepository(
    apiClient: apiClient,
    secureStorage: secureStorage,
  );
  final authController = AuthController(authRepository: authRepository);

  apiClient.onSessionExpired = authController.handleSessionExpired;

  final scheduleRepository = ScheduleRepository(
    apiClient: apiClient,
    database: database,
  );
  final scheduleController = ScheduleController(
    scheduleRepository: scheduleRepository,
  );

  // Connectivity is initialized before the first authenticated screen so the
  // offline banner does not briefly report the wrong state at startup.
  await Future.wait([
    authController.initialize(),
    connectivityController.initialize(),
  ]);

  runApp(
    GuardCommandApp(
      authController: authController,
      scheduleController: scheduleController,
      connectivityController: connectivityController,
    ),
  );
}
