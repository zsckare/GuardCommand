import '../../../core/api/api_client.dart';
import '../models/notification_item.dart';

/// Online-only employee notification inbox.
/// Inbox de notificaciones del empleado, únicamente online.
///
/// The backend remains authoritative. Notifications are intentionally not
/// inserted into the offline mutation queue.
/// El backend sigue siendo la fuente de verdad y estas mutaciones no entran
/// en la cola offline.
class NotificationsRepository {
  const NotificationsRepository({required ApiClient apiClient})
      : _apiClient = apiClient;

  final ApiClient _apiClient;

  Future<NotificationPageResult> list({bool unreadOnly = false}) async {
    final response = await _apiClient.get(
      '/api/v1/mobile/me/notifications?page=1&pageSize=100&unreadOnly=$unreadOnly',
    );
    return NotificationPageResult.fromJson(response);
  }

  Future<int> unreadCount() async {
    final response = await _apiClient.get(
      '/api/v1/mobile/me/notifications/unread-count',
    );
    return response['unreadCount'] as int? ?? 0;
  }

  Future<NotificationItem> markRead(String id) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/notifications/$id/read',
    );
    return NotificationItem.fromJson(response);
  }

  Future<void> markAllRead() async {
    await _apiClient.post('/api/v1/mobile/me/notifications/read-all');
  }
}
