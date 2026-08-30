import 'dart:convert';

import '../../api/api_client.dart';
import '../../api/api_exception.dart';
import '../database/app_database.dart';

/// Replays queued mutations oldest-first.
///
/// Only one flush can run at a time. A transport failure stops the pass because
/// subsequent operations would almost certainly fail too. Permanent 4xx errors
/// are marked FAILED so they do not block newer queue entries forever.
class SyncEngine {
  SyncEngine({
    required AppDatabase database,
    required ApiClient apiClient,
  })  : _database = database,
        _apiClient = apiClient;

  final AppDatabase _database;
  final ApiClient _apiClient;

  Future<void>? _flushInFlight;

  Future<void> flush() {
    return _flushInFlight ??= _performFlush().whenComplete(() {
      _flushInFlight = null;
    });
  }

  Future<void> _performFlush() async {
    final entries = await _database.getPendingSyncOperations();

    for (final entry in entries) {
      await _database.markSyncOperationAttempt(entry.id);

      try {
        final body = _decodeBody(entry.bodyJson);
        await _send(
          method: entry.method,
          path: entry.path,
          body: body,
        );
        await _database.deleteSyncOperation(entry.id);
      } on ApiException catch (error) {
        if (error.statusCode == 0) {
          // Backend is still unreachable. Preserve this and all later entries.
          await _database.recordSyncOperationError(
            entry.id,
            error.message,
          );
          return;
        }

        if (error.statusCode >= 400 && error.statusCode < 500) {
          // The server rejected the operation semantically. Retrying forever
          // will not repair it, so expose it as FAILED for later UI/review.
          await _database.failSyncOperation(
            entry.id,
            error.message,
          );
          continue;
        }

        // 5xx is potentially transient. Keep PENDING and stop this pass.
        await _database.recordSyncOperationError(
          entry.id,
          error.message,
        );
        return;
      } catch (error) {
        await _database.recordSyncOperationError(
          entry.id,
          error.toString(),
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
