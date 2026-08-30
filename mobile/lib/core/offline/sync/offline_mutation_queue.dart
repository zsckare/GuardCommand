import 'dart:convert';
import 'dart:math';

import '../database/app_database.dart';
import '../scope/offline_scope_provider.dart';
import 'sync_operation.dart';
import 'sync_status_controller.dart';

/// Writes replayable mutations to SQLite.
///
/// This service does not decide whether an action is allowed offline. The
/// feature repository/controller makes that decision and calls enqueue only
/// after a real transport failure.
class OfflineMutationQueue {
  OfflineMutationQueue({
    required AppDatabase database,
    required OfflineScopeProvider scopeProvider,
    required SyncStatusController statusController,
  })  : _database = database,
        _scopeProvider = scopeProvider,
        _statusController = statusController;

  final AppDatabase _database;
  final OfflineScopeProvider _scopeProvider;
  final SyncStatusController _statusController;
  final Random _random = Random.secure();

  Future<String> enqueue({
    required SyncOperationType type,
    required String shiftId,
    String? entityId,
    required String method,
    required String path,
    Map<String, dynamic>? body,
  }) async {
    final scopeKey = _scopeProvider.currentScopeKey;
    if (scopeKey == null) {
      throw StateError(
        'Cannot queue an offline mutation without an authenticated scope.',
      );
    }

    final id = _newId();

    await _database.enqueueSyncOperation(
      id: id,
      scopeKey: scopeKey,
      operationType: type.storageValue,
      shiftId: shiftId,
      entityId: entityId,
      method: method,
      path: path,
      bodyJson: body == null ? null : jsonEncode(body),
    );

    await _statusController.refresh();
    return id;
  }

  /// Queues a multipart upload using a GuardCommand-owned durable file.
  ///
  /// Multipart metadata is encoded in bodyJson so the existing scoped queue
  /// schema can replay uploads without a Drift migration.
  Future<String> enqueueAttachmentUpload({
    required SyncOperationType type,
    required String shiftId,
    required String entityId,
    required String path,
    required String attachmentId,
    required String filePath,
    required String fileName,
    required String mimeType,
  }) {
    return enqueue(
      type: type,
      shiftId: shiftId,
      entityId: entityId,
      method: 'MULTIPART_POST',
      path: path,
      body: {
        'clientGeneratedId': attachmentId,
        'filePath': filePath,
        'fileName': fileName,
        'mimeType': mimeType,
      },
    );
  }

  String _newId() {
    final time = DateTime.now().microsecondsSinceEpoch.toRadixString(36);
    final random = List.generate(
      4,
      (_) => _random.nextInt(1 << 32).toRadixString(36),
    ).join();
    return '$time-$random';
  }
}
