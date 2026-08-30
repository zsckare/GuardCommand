import 'package:drift/drift.dart';

/// Durable FIFO queue for offline-safe API mutations.
///
/// Every row belongs to one authenticated account scope. The sync engine only
/// replays rows for its current scope, preventing cross-account mutation replay.
class SyncQueueEntries extends Table {
  TextColumn get id => text()();
  TextColumn get scopeKey => text()();
  TextColumn get operationType => text()();
  TextColumn get shiftId => text()();
  TextColumn get entityId => text().nullable()();
  TextColumn get method => text()();
  TextColumn get path => text()();
  TextColumn get bodyJson => text().nullable()();
  TextColumn get status => text().withDefault(const Constant('PENDING'))();
  IntColumn get attemptCount => integer().withDefault(const Constant(0))();
  DateTimeColumn get createdAt => dateTime()();
  DateTimeColumn get lastAttemptAt => dateTime().nullable()();
  TextColumn get lastError => text().nullable()();

  @override
  Set<Column<Object>> get primaryKey => {id};
}
