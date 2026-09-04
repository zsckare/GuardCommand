import 'package:flutter/material.dart';

import 'app/app.dart';
import 'core/api/api_client.dart';
import 'core/offline/connectivity/connectivity_controller.dart';
import 'core/offline/attachments/offline_attachment_store.dart';
import 'core/offline/database/app_database.dart';
import 'core/offline/scope/offline_scope_provider.dart';
import 'core/offline/sync/offline_mutation_queue.dart';
import 'core/offline/sync/sync_coordinator.dart';
import 'core/offline/sync/sync_engine.dart';
import 'core/offline/sync/sync_status_controller.dart';
import 'core/storage/secure_storage.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/state/auth_controller.dart';
import 'features/schedule/data/schedule_repository.dart';
import 'features/schedule/state/schedule_controller.dart';
import 'features/time_off/data/time_off_repository.dart';
import 'features/notifications/data/notifications_repository.dart';
import 'features/notifications/data/notification_realtime_client.dart';
import 'features/notifications/state/notifications_controller.dart';
import 'features/time_off/state/time_off_controller.dart';
import 'features/self_service/data/mobile_self_service_repository.dart';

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

  final offlineScopeProvider = OfflineScopeProvider(
    authController: authController,
  );

  final offlineAttachmentStore = OfflineAttachmentStore(
    scopeProvider: offlineScopeProvider,
  );

  final syncStatusController = SyncStatusController(
    database: database,
    scopeProvider: offlineScopeProvider,
  );

  final mutationQueue = OfflineMutationQueue(
    database: database,
    scopeProvider: offlineScopeProvider,
    statusController: syncStatusController,
  );

  final syncEngine = SyncEngine(
    database: database,
    apiClient: apiClient,
    scopeProvider: offlineScopeProvider,
    statusController: syncStatusController,
    attachmentStore: offlineAttachmentStore,
  );

  final scheduleRepository = ScheduleRepository(
    apiClient: apiClient,
    database: database,
    connectivityController: connectivityController,
    mutationQueue: mutationQueue,
    scopeProvider: offlineScopeProvider,
    attachmentStore: offlineAttachmentStore,
  );
  final scheduleController = ScheduleController(
    scheduleRepository: scheduleRepository,
  );

  final timeOffRepository = TimeOffRepository(
    apiClient: apiClient,
  );
  final timeOffController = TimeOffController(
    repository: timeOffRepository,
  );

  final notificationsRepository = NotificationsRepository(
    apiClient: apiClient,
  );
  final notificationRealtimeClient = NotificationRealtimeClient(
    secureStorage: secureStorage,
  );
  final notificationsController = NotificationsController(
    repository: notificationsRepository,
    realtimeClient: notificationRealtimeClient,
  );

  final mobileSelfServiceRepository = MobileSelfServiceRepository(
    apiClient: apiClient,
  );

  // Connectivity is initialized before the first authenticated screen so the
  // offline banner does not briefly report the wrong state at startup.
  await Future.wait([
    authController.initialize(),
    connectivityController.initialize(),
  ]);

  final syncCoordinator = SyncCoordinator(
    connectivityController: connectivityController,
    authController: authController,
    scheduleController: scheduleController,
    syncEngine: syncEngine,
    statusController: syncStatusController,
  );
  syncCoordinator.start();

  runApp(
    GuardCommandApp(
      authController: authController,
      scheduleController: scheduleController,
      connectivityController: connectivityController,
      syncStatusController: syncStatusController,
      syncEngine: syncEngine,
      timeOffController: timeOffController,
      notificationsController: notificationsController,
      mobileSelfServiceRepository: mobileSelfServiceRepository,
    ),
  );
}
