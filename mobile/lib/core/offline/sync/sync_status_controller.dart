import 'package:flutter/foundation.dart';

import '../database/app_database.dart';
import '../scope/offline_scope_provider.dart';

/// UI-facing snapshot of the durable offline mutation queue.
///
/// This controller does not perform HTTP work. SyncEngine/SyncCoordinator own
/// replay; this class only exposes queue state in a ChangeNotifier-friendly form.
class SyncStatusController extends ChangeNotifier {
  SyncStatusController({
    required AppDatabase database,
    required OfflineScopeProvider scopeProvider,
  })  : _database = database,
        _scopeProvider = scopeProvider;

  final AppDatabase _database;
  final OfflineScopeProvider _scopeProvider;

  int _pendingCount = 0;
  int _failedCount = 0;
  bool _isSyncing = false;

  int get pendingCount => _pendingCount;
  int get failedCount => _failedCount;
  bool get isSyncing => _isSyncing;

  bool get hasPending => _pendingCount > 0;
  bool get hasFailures => _failedCount > 0;

  /// Reloads counts for the currently authenticated offline scope.
  Future<void> refresh() async {
    final scopeKey = _scopeProvider.currentScopeKey;

    if (scopeKey == null) {
      _setCounts(pending: 0, failed: 0);
      return;
    }

    final results = await Future.wait<int>([
      _database.pendingSyncOperationCount(scopeKey: scopeKey),
      _database.failedSyncOperationCount(scopeKey: scopeKey),
    ]);

    // Ignore a stale database read if the account changed while awaiting it.
    if (_scopeProvider.currentScopeKey != scopeKey) return;

    _setCounts(
      pending: results[0],
      failed: results[1],
    );
  }

  void setSyncing(bool value) {
    if (_isSyncing == value) return;
    _isSyncing = value;
    notifyListeners();
  }

  void _setCounts({
    required int pending,
    required int failed,
  }) {
    if (_pendingCount == pending && _failedCount == failed) return;
    _pendingCount = pending;
    _failedCount = failed;
    notifyListeners();
  }
}
