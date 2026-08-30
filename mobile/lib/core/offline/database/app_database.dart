import 'dart:convert';
import 'dart:io';

import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import 'tables/cached_shift_resources.dart';
import 'tables/cached_shifts.dart';
import 'tables/sync_queue_entries.dart';

part 'app_database.g.dart';

@DriftDatabase(
  tables: [
    CachedShifts,
    CachedShiftResources,
    SyncQueueEntries,
  ],
)
class AppDatabase extends _$AppDatabase {
  AppDatabase() : super(_openConnection());

  @override
  int get schemaVersion => 4;

  @override
  MigrationStrategy get migration => MigrationStrategy(
        onUpgrade: (migrator, from, to) async {
          if (from < 2) {
            await migrator.createTable(cachedShiftResources);
          }
          if (from < 3) {
            await migrator.createTable(syncQueueEntries);
          }

          if (from < 4) {
            /*
             * V1-V3 offline rows were not tied to an authenticated identity.
             * They cannot be assigned safely after the fact, so V4 deliberately
             * discards only these local cache/queue tables and recreates them
             * with account scoping. Server data remains untouched.
             */
            await customStatement(
              'DROP TABLE IF EXISTS sync_queue_entries',
            );
            await customStatement(
              'DROP TABLE IF EXISTS cached_shift_resources',
            );
            await customStatement(
              'DROP TABLE IF EXISTS cached_shifts',
            );

            await migrator.createTable(cachedShifts);
            await migrator.createTable(cachedShiftResources);
            await migrator.createTable(syncQueueEntries);
          }
        },
      );

  Future<void> cacheShifts({
    required String scopeKey,
    required DateTime from,
    required DateTime to,
    required List<Map<String, dynamic>> payloads,
  }) async {
    await transaction(() async {
      await (delete(cachedShifts)
            ..where(
              (row) =>
                  row.scopeKey.equals(scopeKey) &
                  row.endLocalDateTime.isBiggerOrEqualValue(from) &
                  row.startLocalDateTime.isSmallerOrEqualValue(to),
            ))
          .go();

      final cachedAt = DateTime.now();
      for (final payload in payloads) {
        final id = payload['id'];
        final start = payload['startLocalDateTime'];
        final end = payload['endLocalDateTime'];
        if (id is! String || start is! String || end is! String) continue;

        await into(cachedShifts).insertOnConflictUpdate(
          CachedShiftsCompanion.insert(
            scopeKey: scopeKey,
            shiftId: id,
            startLocalDateTime: DateTime.parse(start),
            endLocalDateTime: DateTime.parse(end),
            payloadJson: jsonEncode(payload),
            cachedAt: cachedAt,
          ),
        );
      }
    });
  }

  Future<List<Map<String, dynamic>>> getCachedShifts({
    required String scopeKey,
    required DateTime from,
    required DateTime to,
  }) async {
    final rows = await (select(cachedShifts)
          ..where(
            (row) =>
                row.scopeKey.equals(scopeKey) &
                row.endLocalDateTime.isBiggerOrEqualValue(from) &
                row.startLocalDateTime.isSmallerOrEqualValue(to),
          )
          ..orderBy([(row) => OrderingTerm.asc(row.startLocalDateTime)]))
        .get();

    final result = <Map<String, dynamic>>[];
    for (final row in rows) {
      try {
        final decoded = jsonDecode(row.payloadJson);
        if (decoded is Map<String, dynamic>) result.add(decoded);
      } on FormatException {
        // Ignore a corrupt row. A future successful refresh replaces it.
      }
    }
    return result;
  }

  Future<void> cacheShiftResource({
    required String scopeKey,
    required String shiftId,
    required String resourceType,
    required List<Map<String, dynamic>> payloads,
  }) {
    return into(cachedShiftResources).insertOnConflictUpdate(
      CachedShiftResourcesCompanion.insert(
        scopeKey: scopeKey,
        shiftId: shiftId,
        resourceType: resourceType,
        payloadJson: jsonEncode(payloads),
        cachedAt: DateTime.now(),
      ),
    );
  }

  Future<List<Map<String, dynamic>>?> getCachedShiftResource({
    required String scopeKey,
    required String shiftId,
    required String resourceType,
  }) async {
    final row = await (select(cachedShiftResources)
          ..where(
            (row) =>
                row.scopeKey.equals(scopeKey) &
                row.shiftId.equals(shiftId) &
                row.resourceType.equals(resourceType),
          ))
        .getSingleOrNull();

    if (row == null) return null;

    try {
      final decoded = jsonDecode(row.payloadJson);
      if (decoded is! List<dynamic>) return null;
      return decoded
          .whereType<Map<String, dynamic>>()
          .toList(growable: false);
    } on FormatException {
      return null;
    }
  }

  /// Persists one mutation before returning control to the UI.
  Future<void> enqueueSyncOperation({
    required String id,
    required String scopeKey,
    required String operationType,
    required String shiftId,
    String? entityId,
    required String method,
    required String path,
    String? bodyJson,
  }) {
    return into(syncQueueEntries).insert(
      SyncQueueEntriesCompanion.insert(
        id: id,
        scopeKey: scopeKey,
        operationType: operationType,
        shiftId: shiftId,
        entityId: Value(entityId),
        method: method,
        path: path,
        bodyJson: Value(bodyJson),
        createdAt: DateTime.now(),
      ),
    );
  }

  Future<List<SyncQueueEntry>> getPendingSyncOperations({
    required String scopeKey,
  }) {
    return (select(syncQueueEntries)
          ..where(
            (row) =>
                row.scopeKey.equals(scopeKey) &
                row.status.equals('PENDING'),
          )
          ..orderBy([(row) => OrderingTerm.asc(row.createdAt)]))
        .get();
  }

  Future<int> pendingSyncOperationCount({
    required String scopeKey,
  }) async {
    final count = syncQueueEntries.id.count();
    final query = selectOnly(syncQueueEntries)
      ..addColumns([count])
      ..where(
        syncQueueEntries.scopeKey.equals(scopeKey) &
            syncQueueEntries.status.equals('PENDING'),
      );
    final row = await query.getSingle();
    return row.read(count) ?? 0;
  }

  /// Returns failed mutations for the current employee, newest failure first.
  Future<List<SyncQueueEntry>> getFailedSyncOperations({
    required String scopeKey,
  }) {
    return (select(syncQueueEntries)
          ..where(
            (row) =>
                row.scopeKey.equals(scopeKey) &
                row.status.equals('FAILED'),
          )
          ..orderBy([(row) => OrderingTerm.desc(row.createdAt)]))
        .get();
  }

  Future<int> failedSyncOperationCount({
    required String scopeKey,
  }) async {
    final count = syncQueueEntries.id.count();
    final query = selectOnly(syncQueueEntries)
      ..addColumns([count])
      ..where(
        syncQueueEntries.scopeKey.equals(scopeKey) &
            syncQueueEntries.status.equals('FAILED'),
      );
    final row = await query.getSingle();
    return row.read(count) ?? 0;
  }

  /// Increments the durable retry counter before an HTTP replay starts.
  Future<void> markSyncOperationAttempt({
    required String id,
    required String scopeKey,
  }) async {
    final row = await (select(syncQueueEntries)
          ..where(
            (entry) =>
                entry.id.equals(id) &
                entry.scopeKey.equals(scopeKey),
          ))
        .getSingleOrNull();
    if (row == null) return;

    await (update(syncQueueEntries)
          ..where(
            (entry) =>
                entry.id.equals(id) &
                entry.scopeKey.equals(scopeKey),
          ))
        .write(
      SyncQueueEntriesCompanion(
        attemptCount: Value(row.attemptCount + 1),
        lastAttemptAt: Value(DateTime.now()),
      ),
    );
  }

  Future<void> recordSyncOperationError({
    required String id,
    required String scopeKey,
    required String message,
  }) async {
    await (update(syncQueueEntries)
          ..where(
            (entry) =>
                entry.id.equals(id) &
                entry.scopeKey.equals(scopeKey),
          ))
        .write(
      SyncQueueEntriesCompanion(
        lastError: Value(message),
      ),
    );
  }

  Future<void> failSyncOperation({
    required String id,
    required String scopeKey,
    required String message,
  }) async {
    await (update(syncQueueEntries)
          ..where(
            (entry) =>
                entry.id.equals(id) &
                entry.scopeKey.equals(scopeKey),
          ))
        .write(
      SyncQueueEntriesCompanion(
        status: const Value('FAILED'),
        lastError: Value(message),
      ),
    );
  }

  /// Moves a reviewed FAILED mutation back to PENDING for another replay.
  Future<void> retrySyncOperation({
    required String id,
    required String scopeKey,
  }) {
    return (update(syncQueueEntries)
          ..where(
            (entry) =>
                entry.id.equals(id) &
                entry.scopeKey.equals(scopeKey) &
                entry.status.equals('FAILED'),
          ))
        .write(
      const SyncQueueEntriesCompanion(
        status: Value('PENDING'),
        lastError: Value(null),
      ),
    );
  }

  Future<void> deleteSyncOperation({
    required String id,
    required String scopeKey,
  }) =>
      (delete(syncQueueEntries)
            ..where(
              (row) =>
                  row.id.equals(id) &
                  row.scopeKey.equals(scopeKey),
            ))
          .go();

  Future<void> clearCachedShifts({
    required String scopeKey,
  }) =>
      (delete(cachedShifts)
            ..where((row) => row.scopeKey.equals(scopeKey)))
          .go();

  Future<void> clearCachedShiftResources({
    required String scopeKey,
  }) =>
      (delete(cachedShiftResources)
            ..where((row) => row.scopeKey.equals(scopeKey)))
          .go();
}

LazyDatabase _openConnection() {
  return LazyDatabase(() async {
    final directory = await getApplicationSupportDirectory();
    final file = File(p.join(directory.path, 'guardcommand.sqlite'));
    return NativeDatabase.createInBackground(file);
  });
}
