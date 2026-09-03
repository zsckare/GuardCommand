import 'dart:async';

import 'package:flutter/foundation.dart';

import '../../../core/api/api_exception.dart';
import '../data/notification_realtime_client.dart';
import '../data/notifications_repository.dart';
import '../models/notification_item.dart';

/// Observable state for the employee notification inbox.
/// Estado observable para el inbox de notificaciones del empleado.
class NotificationsController extends ChangeNotifier {
  NotificationsController({
    required NotificationsRepository repository,
    required NotificationRealtimeClient realtimeClient,
  })  : _repository = repository,
        _realtimeClient = realtimeClient;

  final NotificationsRepository _repository;
  final NotificationRealtimeClient _realtimeClient;

  List<NotificationItem> _items = const [];
  int _unreadCount = 0;
  bool _isLoading = false;
  String? _errorMessage;
  StreamSubscription<void>? _realtimeSubscription;

  List<NotificationItem> get items => _items;
  int get unreadCount => _unreadCount;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;

  Future<void> initialize() async {
    _realtimeSubscription ??= _realtimeClient.changes.listen((_) {
      load(silent: true);
    });
    await _realtimeClient.start();
    await load();
  }

  Future<void> stopRealtime() async {
    await _realtimeClient.stop();
  }

  Future<void> load({bool silent = false}) async {
    if (!silent) {
      _isLoading = true;
      notifyListeners();
    }
    _errorMessage = null;
    try {
      final result = await _repository.list();
      _items = result.items;
      _unreadCount = result.unreadCount;
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } catch (_) {
      _errorMessage = 'Unable to load notifications.';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> markRead(NotificationItem item) async {
    if (item.isRead) return;
    try {
      final updated = await _repository.markRead(item.id);
      _items = _items
          .map((current) => current.id == updated.id ? updated : current)
          .toList(growable: false);
      _unreadCount = (_unreadCount - 1).clamp(0, 1 << 31).toInt();
      notifyListeners();
    } on ApiException catch (error) {
      _errorMessage = error.message;
      notifyListeners();
    }
  }

  Future<void> markAllRead() async {
    try {
      await _repository.markAllRead();
      await load(silent: true);
    } on ApiException catch (error) {
      _errorMessage = error.message;
      notifyListeners();
    }
  }

  @override
  void dispose() {
    _realtimeSubscription?.cancel();
    _realtimeClient.dispose();
    super.dispose();
  }
}
