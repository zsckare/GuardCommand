/// Supported manual activity categories for a Daily Activity Report entry.
enum DarActivityType {
  general,
  patrol,
  observation,
  visitor,
  delivery,
  accessControl,
  opening,
  closing,
  breakActivity,
  other;

  String get apiValue {
    switch (this) {
      case DarActivityType.accessControl:
        return 'ACCESS_CONTROL';
      case DarActivityType.breakActivity:
        return 'BREAK';
      default:
        return name.toUpperCase();
    }
  }

  String get label {
    switch (this) {
      case DarActivityType.accessControl:
        return 'Access Control';
      case DarActivityType.breakActivity:
        return 'Break';
      default:
        return '${name[0].toUpperCase()}${name.substring(1)}';
    }
  }

  static DarActivityType fromApi(String value) {
    return DarActivityType.values.firstWhere(
      (item) => item.apiValue == value,
      orElse: () => DarActivityType.other,
    );
  }
}

/// V1 keeps priority intentionally simple so guards can flag notable entries
/// without turning DAR into an incident-management system.
enum DarPriority {
  normal,
  important;

  String get apiValue => name.toUpperCase();

  String get label =>
      this == DarPriority.important
          ? 'Important'
          : 'Normal';

  static DarPriority fromApi(String value) {
    return value == 'IMPORTANT'
        ? DarPriority.important
        : DarPriority.normal;
  }
}

enum DarAttachmentType {
  photo,
  file;

  static DarAttachmentType fromApi(
    String value,
  ) {
    return value == 'PHOTO'
        ? DarAttachmentType.photo
        : DarAttachmentType.file;
  }
}

class DarAttachment {
  const DarAttachment({
    required this.id,
    required this.attachmentType,
    required this.originalFileName,
    required this.mimeType,
    required this.fileSizeBytes,
    required this.createdAt,
  });

  final String id;
  final DarAttachmentType attachmentType;
  final String originalFileName;
  final String mimeType;
  final int fileSizeBytes;
  final DateTime createdAt;

  bool get isPhoto =>
      attachmentType == DarAttachmentType.photo;

  factory DarAttachment.fromJson(
    Map<String, dynamic> json,
  ) {
    return DarAttachment(
      id: json['id'] as String,
      attachmentType:
          DarAttachmentType.fromApi(
        json['attachmentType'] as String,
      ),
      originalFileName:
          json['originalFileName'] as String,
      mimeType: json['mimeType'] as String,
      fileSizeBytes:
          (json['fileSizeBytes'] as num).toInt(),
      createdAt: DateTime.parse(
        json['createdAt'] as String,
      ),
    );
  }
}

/// One employee-authored item in the Shift's Daily Activity Report.
class DarEntry {
  const DarEntry({
    required this.id,
    required this.activityType,
    required this.priority,
    required this.occurredAt,
    required this.notes,
    required this.createdAt,
    required this.updatedAt,
    required this.attachments,
  });

  final String id;
  final DarActivityType activityType;
  final DarPriority priority;

  /// When the activity actually happened. This may be a little earlier than
  /// [createdAt] because guards can document something after it occurs.
  final DateTime occurredAt;

  final String notes;

  /// Server timestamps are kept separately for auditability.
  final DateTime createdAt;
  final DateTime updatedAt;

  final List<DarAttachment> attachments;

  int get photoCount =>
      attachments
          .where((item) => item.isPhoto)
          .length;

  int get fileCount =>
      attachments
          .where((item) => !item.isPhoto)
          .length;

  factory DarEntry.fromJson(
    Map<String, dynamic> json,
  ) {
    final rawAttachments =
        json['attachments'] as List<dynamic>? ??
            const [];

    return DarEntry(
      id: json['id'] as String,
      activityType:
          DarActivityType.fromApi(
        json['activityType'] as String,
      ),
      priority: DarPriority.fromApi(
        json['priority'] as String,
      ),
      occurredAt: DateTime.parse(
        json['occurredAt'] as String,
      ),
      notes: json['notes'] as String,
      createdAt: DateTime.parse(
        json['createdAt'] as String,
      ),
      updatedAt: DateTime.parse(
        json['updatedAt'] as String,
      ),
      attachments: rawAttachments
          .map(
            (item) => DarAttachment.fromJson(
              item as Map<String, dynamic>,
            ),
          )
          .toList(growable: false),
    );
  }

  DarEntry copyWith({
    List<DarAttachment>? attachments,
  }) {
    return DarEntry(
      id: id,
      activityType: activityType,
      priority: priority,
      occurredAt: occurredAt,
      notes: notes,
      createdAt: createdAt,
      updatedAt: updatedAt,
      attachments:
          attachments ?? this.attachments,
    );
  }
}

/// Local file waiting to be uploaded after a DAR entry has been saved.
class DarPendingAttachment {
  const DarPendingAttachment({
    required this.path,
    required this.fileName,
    required this.mimeType,
    this.bytes,
  });

  final String path;
  final String fileName;
  final String mimeType;

  /// Browser-selected files may not expose a native filesystem path.
  /// In Flutter Web their bytes are kept in memory for the immediate upload.
  final List<int>? bytes;

  bool get isPhoto =>
      mimeType.startsWith('image/');
}
