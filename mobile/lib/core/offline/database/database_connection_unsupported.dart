import 'package:drift/drift.dart';

/// Fallback for platforms GuardCommand does not currently support.
QueryExecutor openDatabaseConnection() {
  throw UnsupportedError('GuardCommand database is not supported here.');
}
