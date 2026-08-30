import 'dart:convert';
import 'dart:io';

import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import 'tables/cached_shift_resources.dart';
import 'tables/cached_shifts.dart';

part 'app_database.g.dart';

/// GuardCommand local SQLite database.
///
/// Comparable to RoomDatabase on Android. Up to schema V2 this database is a
/// read cache only: it does not represent pending server mutations.
@DriftDatabase(
  tables: [
    CachedShifts,
    CachedShiftResources,
  ],
)
class AppDatabase extends _$AppDatabase {
  AppDatabase() : super(_openConnection());

  @override
  int get schemaVersion => 2;

  /// Adds the operational resource cache table to existing V1 installations.
  @override
  MigrationStrategy get migration => MigrationStrategy(
        onUpgrade: (migrator, from, to) async {
          if (from < 2) {
            await migrator.createTable(cachedShiftResources);
          }
        },
      );

  Future<void> cacheShifts({
    required DateTime from,
    required DateTime to,
    required List<Map<String, dynamic>> payloads,
  }) async {
    await transaction(() async {
      await (delete(cachedShifts)
            ..where(
              (row) =>
                  row.endLocalDateTime.isBiggerOrEqualValue(from) &
                  row.startLocalDateTime.isSmallerOrEqualValue(to),
            ))
          .go();

      final cachedAt = DateTime.now();
      for (final payload in payloads) {
        final id = payload['id'];
        final start = payload['startLocalDateTime'];
        final end = payload['endLocalDateTime'];
        if (id is! String || start is! String || end is! String) {
          continue;
        }

        await into(cachedShifts).insertOnConflictUpdate(
          CachedShiftsCompanion.insert(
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
    required DateTime from,
    required DateTime to,
  }) async {
    final rows = await (select(cachedShifts)
          ..where(
            (row) =>
                row.endLocalDateTime.isBiggerOrEqualValue(from) &
                row.startLocalDateTime.isSmallerOrEqualValue(to),
          )
          ..orderBy([
            (row) => OrderingTerm.asc(row.startLocalDateTime),
          ]))
        .get();

    final result = <Map<String, dynamic>>[];
    for (final row in rows) {
      try {
        final decoded = jsonDecode(row.payloadJson);
        if (decoded is Map<String, dynamic>) {
          result.add(decoded);
        }
      } on FormatException {
        // Ignore one corrupt cache row; a future successful refresh replaces it.
      }
    }
    return result;
  }

  /// Saves the complete last-known response for one Shift resource.
  ///
  /// An empty list is intentionally cached too. That distinction matters:
  /// "server returned no tasks" is different from "this Shift was never cached".
  Future<void> cacheShiftResource({
    required String shiftId,
    required String resourceType,
    required List<Map<String, dynamic>> payloads,
  }) {
    return into(cachedShiftResources).insertOnConflictUpdate(
      CachedShiftResourcesCompanion.insert(
        shiftId: shiftId,
        resourceType: resourceType,
        payloadJson: jsonEncode(payloads),
        cachedAt: DateTime.now(),
      ),
    );
  }

  /// Returns null when this resource has never been cached.
  /// Returns an empty list when the last successful server response was empty.
  Future<List<Map<String, dynamic>>?> getCachedShiftResource({
    required String shiftId,
    required String resourceType,
  }) async {
    final row = await (select(cachedShiftResources)
          ..where(
            (row) =>
                row.shiftId.equals(shiftId) &
                row.resourceType.equals(resourceType),
          ))
        .getSingleOrNull();

    if (row == null) {
      return null;
    }

    try {
      final decoded = jsonDecode(row.payloadJson);
      if (decoded is! List<dynamic>) {
        return null;
      }

      return decoded
          .whereType<Map<String, dynamic>>()
          .toList(growable: false);
    } on FormatException {
      return null;
    }
  }

  Future<void> clearCachedShifts() => delete(cachedShifts).go();

  Future<void> clearCachedShiftResources() =>
      delete(cachedShiftResources).go();
}

LazyDatabase _openConnection() {
  return LazyDatabase(() async {
    final directory = await getApplicationSupportDirectory();
    final file = File(p.join(directory.path, 'guardcommand.sqlite'));
    return NativeDatabase.createInBackground(file);
  });
}
