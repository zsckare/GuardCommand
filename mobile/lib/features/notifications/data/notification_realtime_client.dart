import 'dart:async';
import 'dart:convert';

import '../../../core/config/app_config.dart';
import '../../../core/storage/secure_storage.dart';
import '../../../core/platform/realtime/realtime_socket.dart';

/// Lightweight employee-scoped WebSocket client for notification invalidation.
/// Cliente WebSocket ligero aislado por empleado para refrescar notificaciones.
///
/// It does not depend on Firebase. When push is configured in the future this
/// realtime channel can continue working unchanged.
/// No depende de Firebase; el futuro canal Push podrá añadirse sin modificar
/// este canal realtime.
class NotificationRealtimeClient {
  NotificationRealtimeClient({required SecureStorage secureStorage})
      : _secureStorage = secureStorage;

  final SecureStorage _secureStorage;
  RealtimeSocket? _socket;
  Timer? _reconnectTimer;
  bool _disposed = false;
  int _attempt = 0;

  final StreamController<void> _changes = StreamController<void>.broadcast();
  Stream<void> get changes => _changes.stream;

  Future<void> start() async {
    _disposed = false;
    await _connect();
  }

  Future<void> _connect() async {
    if (_disposed || _socket != null) return;
    final token = await _secureStorage.getAccessToken();
    if (token == null || token.isEmpty) {
      _scheduleReconnect();
      return;
    }

    try {
      final base = Uri.parse(AppConfig.apiBaseUrl);
      final uri = base.replace(
        scheme: base.scheme == 'https' ? 'wss' : 'ws',
        path: '/api/v1/notifications/realtime',
        query: null,
      );
      final socket = await connectRealtimeSocket(uri);
      if (_disposed) {
        await socket.close();
        return;
      }
      _socket = socket;
      _attempt = 0;
      socket.send(jsonEncode({'type': 'AUTHENTICATE', 'accessToken': token}));
      socket.messages.listen(
        (_) => _changes.add(null),
        onDone: _handleClosed,
        onError: (_) => _handleClosed(),
        cancelOnError: true,
      );
    } catch (_) {
      _socket = null;
      _scheduleReconnect();
    }
  }

  void _handleClosed() {
    _socket = null;
    _scheduleReconnect();
  }

  void _scheduleReconnect() {
    if (_disposed || _reconnectTimer != null) return;
    final seconds = 1 << _attempt.clamp(0, 5).toInt();
    _attempt += 1;
    _reconnectTimer = Timer(Duration(seconds: seconds), () {
      _reconnectTimer = null;
      _connect();
    });
  }

  Future<void> stop() async {
    _disposed = true;
    _reconnectTimer?.cancel();
    _reconnectTimer = null;
    final socket = _socket;
    _socket = null;
    await socket?.close();
  }

  Future<void> dispose() async {
    await stop();
    await _changes.close();
  }
}
