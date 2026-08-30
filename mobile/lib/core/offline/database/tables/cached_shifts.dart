import 'package:drift/drift.dart';

/// Local read-only cache of Shift payloads returned by the mobile API.
class CachedShifts extends Table {
  TextColumn get shiftId => text()();
  DateTimeColumn get startLocalDateTime => dateTime()();
  DateTimeColumn get endLocalDateTime => dateTime()();
  TextColumn get payloadJson => text()();
  DateTimeColumn get cachedAt => dateTime()();

  @override
  Set<Column<Object>> get primaryKey => {shiftId};
}
