import 'dart:io';

import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

/// Opens the persistent SQLite database used by the real mobile applications.
///
/// iOS/Android keep the exact durable offline behavior they had before Web
/// support was introduced.
QueryExecutor openDatabaseConnection() {
  return LazyDatabase(() async {
    final directory = await getApplicationSupportDirectory();
    final file = File(p.join(directory.path, 'guardcommand.sqlite'));
    return NativeDatabase.createInBackground(file);
  });
}
