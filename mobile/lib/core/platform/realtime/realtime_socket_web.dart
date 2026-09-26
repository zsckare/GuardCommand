// ignore_for_file: deprecated_member_use

import 'dart:async';
import 'dart:html' as html;

abstract class RealtimeSocket {
  Stream<dynamic> get messages;
  void send(String value);
  Future<void> close();
}

class _WebRealtimeSocket implements RealtimeSocket {
  _WebRealtimeSocket(this._socket) {
    _messageSubscription = _socket.onMessage.listen(
      (event) => _messages.add(event.data),
    );
    _errorSubscription = _socket.onError.listen(
      (event) => _messages.addError(StateError('WebSocket error')),
    );
    _closeSubscription = _socket.onClose.listen(
      (_) => _messages.close(),
    );
  }

  final html.WebSocket _socket;
  final StreamController<dynamic> _messages = StreamController<dynamic>();
  late final StreamSubscription<html.MessageEvent> _messageSubscription;
  late final StreamSubscription<html.Event> _errorSubscription;
  late final StreamSubscription<html.CloseEvent> _closeSubscription;

  @override
  Stream<dynamic> get messages => _messages.stream;

  @override
  void send(String value) => _socket.send(value);

  @override
  Future<void> close() async {
    await _messageSubscription.cancel();
    await _errorSubscription.cancel();
    await _closeSubscription.cancel();
    _socket.close();
    if (!_messages.isClosed) {
      await _messages.close();
    }
  }
}

Future<RealtimeSocket> connectRealtimeSocket(Uri uri) async {
  final socket = html.WebSocket(uri.toString());
  final completer = Completer<RealtimeSocket>();

  late StreamSubscription<html.Event> openSubscription;
  late StreamSubscription<html.Event> errorSubscription;

  openSubscription = socket.onOpen.listen((_) {
    if (!completer.isCompleted) {
      completer.complete(_WebRealtimeSocket(socket));
    }
    openSubscription.cancel();
    errorSubscription.cancel();
  });

  errorSubscription = socket.onError.listen((_) {
    if (!completer.isCompleted) {
      completer.completeError(StateError('Unable to connect WebSocket.'));
    }
    openSubscription.cancel();
    errorSubscription.cancel();
  });

  return completer.future;
}
