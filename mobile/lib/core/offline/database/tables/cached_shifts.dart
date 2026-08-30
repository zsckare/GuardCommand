import 'package:drift/drift.dart';

/// Local read-only cache of Shift payloads returned by the mobile API.
///
/// scopeKey prevents one employee account from seeing another account's cached
/// operational schedule on a shared device.
class CachedShifts extends Table {
  TextColumn get scopeKey => text()();
  TextColumn get shiftId => text()();
  DateTimeColumn get startLocalDateTime => dateTime()();
  DateTimeColumn get endLocalDateTime => dateTime()();
  TextColumn get payloadJson => text()();
  DateTimeColumn get cachedAt => dateTime()();

  @override
  Set<Column<Object>> get primaryKey => {scopeKey, shiftId};
}
