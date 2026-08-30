import 'package:drift/drift.dart';

/// Cached operational list snapshots for one authenticated account + Shift.
class CachedShiftResources extends Table {
  TextColumn get scopeKey => text()();
  TextColumn get shiftId => text()();
  TextColumn get resourceType => text()();
  TextColumn get payloadJson => text()();
  DateTimeColumn get cachedAt => dateTime()();

  @override
  Set<Column<Object>> get primaryKey => {
        scopeKey,
        shiftId,
        resourceType,
      };
}
