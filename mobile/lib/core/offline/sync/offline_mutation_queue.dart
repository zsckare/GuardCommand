import 'dart:convert';
import 'dart:math';

import '../database/app_database.dart';
import 'sync_operation.dart';

/// Writes replayable mutations to SQLite.
///
/// This service does not decide whether an action is allowed offline. The
/// feature repository/controller makes that decision and calls enqueue only
/// after a real transport failure.
class OfflineMutationQueue {
  OfflineMutationQueue({required AppDatabase database}) : _database = database;

  final AppDatabase _database;
  final Random _random = Random.secure();

  Future<String> enqueue({
    required SyncOperationType type,
    required String shiftId,
    String? entityId,
    required String method,
    required String path,
    Map<String, dynamic>? body,
  }) async {
    final id = _newId();

    await _database.enqueueSyncOperation(
      id: id,
      operationType: type.storageValue,
      shiftId: shiftId,
      entityId: entityId,
      method: method,
      path: path,
      bodyJson: body == null ? null : jsonEncode(body),
    );

    return id;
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
