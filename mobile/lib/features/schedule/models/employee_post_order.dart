/// Current Post Order version attached to the active Shift's Location.
///
/// The backend returns only the current ACTIVE version. The employee therefore
/// cannot accidentally acknowledge an old PDF that is no longer authoritative.
class EmployeePostOrder {
  const EmployeePostOrder({
    required this.id,
    required this.title,
    required this.versionId,
    required this.versionNumber,
    required this.originalFileName,
    required this.fileSizeBytes,
    required this.publishedAt,
    this.notes,
    this.acknowledgedAt,
  });

  final String id;
  final String title;
  final String versionId;
  final int versionNumber;
  final String originalFileName;
  final int fileSizeBytes;
  final DateTime publishedAt;
  final String? notes;
  final DateTime? acknowledgedAt;

  bool get isAcknowledged =>
      acknowledgedAt != null;

  factory EmployeePostOrder.fromJson(
    Map<String, dynamic> json,
  ) {
    return EmployeePostOrder(
      id: json['id'] as String,
      title: json['title'] as String,
      versionId: json['versionId'] as String,
      versionNumber:
          json['versionNumber'] as int,
      originalFileName:
          json['originalFileName'] as String,
      fileSizeBytes:
          json['fileSizeBytes'] as int,
      publishedAt: DateTime.parse(
        json['publishedAt'] as String,
      ),
      notes: json['notes'] as String?,
      acknowledgedAt:
          json['acknowledgedAt'] == null
              ? null
              : DateTime.parse(
                  json['acknowledgedAt']
                      as String,
                ),
    );
  }
}
