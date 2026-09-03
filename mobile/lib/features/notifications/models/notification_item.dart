class NotificationItem {
  const NotificationItem({
    required this.id,
    required this.type,
    required this.title,
    required this.message,
    required this.entityType,
    required this.entityId,
    required this.actionPath,
    required this.metadata,
    required this.isRead,
    required this.readAt,
    required this.createdAt,
  });

  final String id;
  final String type;
  final String title;
  final String message;
  final String? entityType;
  final String? entityId;
  final String? actionPath;
  final Map<String, String> metadata;
  final bool isRead;
  final DateTime? readAt;
  final DateTime createdAt;

  factory NotificationItem.fromJson(Map<String, dynamic> json) {
    final rawMetadata = json['metadata'];
    return NotificationItem(
      id: json['id'] as String,
      type: json['type'] as String,
      title: json['title'] as String,
      message: json['message'] as String,
      entityType: json['entityType'] as String?,
      entityId: json['entityId'] as String?,
      actionPath: json['actionPath'] as String?,
      metadata: rawMetadata is Map<String, dynamic>
          ? rawMetadata.map((key, value) => MapEntry(key, value.toString()))
          : const {},
      isRead: json['isRead'] as bool? ?? false,
      readAt: _parseDate(json['readAt']),
      createdAt: DateTime.parse(json['createdAt'] as String),
    );
  }
}

class NotificationPageResult {
  const NotificationPageResult({
    required this.items,
    required this.page,
    required this.pageSize,
    required this.total,
    required this.unreadCount,
  });

  final List<NotificationItem> items;
  final int page;
  final int pageSize;
  final int total;
  final int unreadCount;

  factory NotificationPageResult.fromJson(Map<String, dynamic> json) {
    final rawItems = json['items'] as List<dynamic>? ?? const [];
    return NotificationPageResult(
      items: rawItems
          .map((item) => NotificationItem.fromJson(item as Map<String, dynamic>))
          .toList(growable: false),
      page: json['page'] as int? ?? 1,
      pageSize: json['pageSize'] as int? ?? 25,
      total: json['total'] as int? ?? 0,
      unreadCount: json['unreadCount'] as int? ?? 0,
    );
  }
}

DateTime? _parseDate(dynamic value) {
  if (value is! String || value.isEmpty) return null;
  return DateTime.tryParse(value);
}
