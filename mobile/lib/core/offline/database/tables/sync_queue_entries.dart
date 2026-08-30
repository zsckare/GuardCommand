import 'package:drift/drift.dart';

/// Durable FIFO queue for offline-safe API mutations.
///
/// The queue stores the HTTP intent, not a Dart model, so it survives app
/// restarts and can be replayed independently from the UI.
class SyncQueueEntries extends Table {
  TextColumn get id => text()();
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
