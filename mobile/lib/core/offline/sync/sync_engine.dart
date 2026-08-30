import 'dart:convert';

import '../../api/api_client.dart';
import '../attachments/offline_attachment_store.dart';
import '../../api/api_exception.dart';
import '../database/app_database.dart';
import '../scope/offline_scope_provider.dart';
import 'sync_status_controller.dart';

/// Replays queued mutations oldest-first.
///
/// Only one flush can run at a time. A transport failure stops the pass because
/// subsequent operations would almost certainly fail too. Permanent 4xx errors
/// are marked FAILED so they do not block newer queue entries forever.
class SyncEngine {
  SyncEngine({
    required AppDatabase database,
    required ApiClient apiClient,
    required OfflineScopeProvider scopeProvider,
    required SyncStatusController statusController,
    required OfflineAttachmentStore attachmentStore,
  })  : _database = database,
        _apiClient = apiClient,
        _scopeProvider = scopeProvider,
        _statusController = statusController,
        _attachmentStore = attachmentStore;

  final AppDatabase _database;
  final ApiClient _apiClient;
  final OfflineScopeProvider _scopeProvider;
  final SyncStatusController _statusController;
  final OfflineAttachmentStore _attachmentStore;

  Future<void>? _flushInFlight;

  Future<void> refreshStatus() => _statusController.refresh();

  /// Returns only failures belonging to the authenticated employee scope.
  Future<List<SyncQueueEntry>> getFailedOperations() async {
    final scopeKey = _scopeProvider.currentScopeKey;
    if (scopeKey == null) return const [];

    return _database.getFailedSyncOperations(scopeKey: scopeKey);
  }

  /// Explicitly retries a failure the employee has reviewed.
  ///
  /// We first move it back to PENDING, then use the normal FIFO sync path.
  Future<void> retryFailedOperation(String id) async {
    final scopeKey = _scopeProvider.currentScopeKey;
    if (scopeKey == null) return;

    await _database.retrySyncOperation(
      id: id,
      scopeKey: scopeKey,
    );
    await _statusController.refresh();
    await flush();
  }

  Future<void> flush() {
    return _flushInFlight ??= _performFlush().whenComplete(() {
      _flushInFlight = null;
    });
  }

  Future<void> _performFlush() async {
    final scopeKey = _scopeProvider.currentScopeKey;

    if (scopeKey == null) {
      await _statusController.refresh();
      return;
    }

    _statusController.setSyncing(true);
    await _statusController.refresh();

    try {
      final entries = await _database.getPendingSyncOperations(
        scopeKey: scopeKey,
      );

      for (final entry in entries) {
        // Authentication may change while a long sync pass is running.
        if (_scopeProvider.currentScopeKey != scopeKey) {
          return;
        }

        await _database.markSyncOperationAttempt(
          id: entry.id,
          scopeKey: scopeKey,
        );

        try {
          final body = _decodeBody(entry.bodyJson);

          await _send(
            method: entry.method,
            path: entry.path,
            body: body,
          );

          await _database.deleteSyncOperation(
            id: entry.id,
            scopeKey: scopeKey,
          );

          // Only delete queue-owned evidence after both the server upload and
          // queue deletion succeeded. A failed replay keeps the bytes for retry.
          if (entry.method.toUpperCase() == 'MULTIPART_POST') {
            final filePath = body?['filePath'] as String?;
            if (filePath != null && filePath.isNotEmpty) {
              await _attachmentStore.deleteIfExists(filePath);
            }
          }
        } on ApiException catch (error) {
          if (error.statusCode == 0) {
            await _database.recordSyncOperationError(
              id: entry.id,
              scopeKey: scopeKey,
              message: error.message,
            );
            return;
          }

          if (error.statusCode >= 400 && error.statusCode < 500) {
            await _database.failSyncOperation(
              id: entry.id,
              scopeKey: scopeKey,
              message: error.message,
            );
            continue;
          }

          await _database.recordSyncOperationError(
            id: entry.id,
            scopeKey: scopeKey,
            message: error.message,
          );
          return;
        } catch (error) {
          await _database.recordSyncOperationError(
            id: entry.id,
            scopeKey: scopeKey,
            message: error.toString(),
          );
          return;
        }
      }
    } finally {
      _statusController.setSyncing(false);
      await _statusController.refresh();
    }
  }

  Map<String, dynamic>? _decodeBody(String? value) {
    if (value == null || value.isEmpty) return null;

    final decoded = jsonDecode(value);
    return decoded is Map<String, dynamic> ? decoded : null;
  }

  Future<void> _send({
    required String method,
    required String path,
    required Map<String, dynamic>? body,
  }) async {
    switch (method.toUpperCase()) {
      case 'POST':
        await _apiClient.post(path, body: body);
        return;
      case 'PUT':
        await _apiClient.put(path, body: body);
        return;
      case 'DELETE':
        await _apiClient.delete(path);
        return;
      case 'MULTIPART_POST':
        if (body == null) {
          throw StateError('Queued multipart upload is missing metadata.');
        }

        final attachmentId = body['clientGeneratedId'] as String?;
        final filePath = body['filePath'] as String?;
        final fileName = body['fileName'] as String?;
        final mimeType = body['mimeType'] as String?;

        if (attachmentId == null ||
            filePath == null ||
            fileName == null ||
            mimeType == null) {
          throw StateError('Queued multipart upload metadata is incomplete.');
        }

        await _apiClient.uploadFile(
          path,
          filePath: filePath,
          fileName: fileName,
          mimeType: mimeType,
          fields: {
            'clientGeneratedId': attachmentId,
          },
        );
        return;
      default:
        throw StateError('Unsupported queued HTTP method: $method');
    }
  }
}
