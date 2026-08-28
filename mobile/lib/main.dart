import 'package:flutter/material.dart';

import 'app/app.dart';
import 'core/api/api_client.dart';
import 'core/storage/secure_storage.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/state/auth_controller.dart';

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

  await authController.initialize();

  runApp(
    GuardCommandApp(
      authController: authController,
    ),
  );
}
