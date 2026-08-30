import 'dart:async';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter/foundation.dart';

/// Observable network-link state used only for offline UX.
/// ApiClient remains authoritative for actual backend reachability.
class ConnectivityController extends ChangeNotifier {
  ConnectivityController({Connectivity? connectivity})
      : _connectivity = connectivity ?? Connectivity();

  final Connectivity _connectivity;
  StreamSubscription<List<ConnectivityResult>>? _subscription;
  bool _isOffline = false;
  bool _initialized = false;

  bool get isOffline => _isOffline;
  bool get initialized => _initialized;

  Future<void> initialize() async {
    if (_initialized) return;
    _setResults(await _connectivity.checkConnectivity());
    _initialized = true;
    _subscription = _connectivity.onConnectivityChanged.listen(_setResults);
  }

  void _setResults(List<ConnectivityResult> results) {
    final offline = results.isEmpty ||
        results.every((result) => result == ConnectivityResult.none);
    if (_isOffline == offline) return;
    _isOffline = offline;
    notifyListeners();
  }

  @override
  void dispose() {
    _subscription?.cancel();
    super.dispose();
  }
}
