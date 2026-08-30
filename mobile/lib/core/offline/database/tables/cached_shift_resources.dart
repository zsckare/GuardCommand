import 'package:drift/drift.dart';

/// Cached read-only operational data for one Shift.
///
/// Each row stores the last successful JSON list returned by one mobile GET
/// endpoint (Post Orders, Tasks, Patrols, DAR, or Incident Reports).
/// Keeping a list snapshot avoids duplicating every backend DTO into SQLite.
class CachedShiftResources extends Table {
  TextColumn get shiftId => text()();
  TextColumn get resourceType => text()();
  TextColumn get payloadJson => text()();
  DateTimeColumn get cachedAt => dateTime()();

  @override
  Set<Column<Object>> get primaryKey => {shiftId, resourceType};
}
