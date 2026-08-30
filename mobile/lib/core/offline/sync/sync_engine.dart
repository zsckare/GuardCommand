import 'dart:convert';

import '../../api/api_client.dart';
import '../../api/api_exception.dart';
import '../database/app_database.dart';
import '../scope/offline_scope_provider.dart';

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
  })  : _database = database,
        _apiClient = apiClient,
        _scopeProvider = scopeProvider;

  final AppDatabase _database;
  final ApiClient _apiClient;
  final OfflineScopeProvider _scopeProvider;

  Future<void>? _flushInFlight;

  Future<void> flush() {
    return _flushInFlight ??= _performFlush().whenComplete(() {
      _flushInFlight = null;
    });
  }

  Future<void> _performFlush() async {
    final scopeKey = _scopeProvider.currentScopeKey;
    if (scopeKey == null) return;

    final entries = await _database.getPendingSyncOperations(
      scopeKey: scopeKey,
    );

    for (final entry in entries) {
      // Authentication may change while a long sync pass is running.
      if (_scopeProvider.currentScopeKey != scopeKey) return;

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
      } on ApiException catch (error) {
        if (error.statusCode == 0) {
          // Backend is still unreachable. Preserve this and all later entries.
          await _database.recordSyncOperationError(
            id: entry.id,
            scopeKey: scopeKey,
            message: error.message,
          );
          return;
        }

        if (error.statusCode >= 400 && error.statusCode < 500) {
          // The server rejected the operation semantically. Retrying forever
          // will not repair it, so expose it as FAILED for later UI/review.
          await _database.failSyncOperation(
            id: entry.id,
            scopeKey: scopeKey,
            message: error.message,
          );
          continue;
        }

        // 5xx is potentially transient. Keep PENDING and stop this pass.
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
      default:
        throw StateError('Unsupported queued HTTP method: $method');
    }
  }
}
