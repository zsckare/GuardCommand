enum IncidentType {
  security,
  theft,
  trespass,
  medical,
  fire,
  propertyDamage,
  safety,
  disturbance,
  accessControl,
  other;

  String get apiValue {
    switch (this) {
      case IncidentType.security:
        return 'SECURITY';
      case IncidentType.theft:
        return 'THEFT';
      case IncidentType.trespass:
        return 'TRESPASS';
      case IncidentType.medical:
        return 'MEDICAL';
      case IncidentType.fire:
        return 'FIRE';
      case IncidentType.propertyDamage:
        return 'PROPERTY_DAMAGE';
      case IncidentType.safety:
        return 'SAFETY';
      case IncidentType.disturbance:
        return 'DISTURBANCE';
      case IncidentType.accessControl:
        return 'ACCESS_CONTROL';
      case IncidentType.other:
        return 'OTHER';
    }
  }

  String get label {
    switch (this) {
      case IncidentType.security:
        return 'Security';
      case IncidentType.theft:
        return 'Theft';
      case IncidentType.trespass:
        return 'Trespass';
      case IncidentType.medical:
        return 'Medical';
      case IncidentType.fire:
        return 'Fire';
      case IncidentType.propertyDamage:
        return 'Property damage';
      case IncidentType.safety:
        return 'Safety';
      case IncidentType.disturbance:
        return 'Disturbance';
      case IncidentType.accessControl:
        return 'Access control';
      case IncidentType.other:
        return 'Other';
    }
  }

  static IncidentType fromApi(String value) {
    return IncidentType.values.firstWhere(
      (item) => item.apiValue == value,
      orElse: () => IncidentType.other,
    );
  }
}

enum IncidentSeverity {
  low,
  medium,
  high,
  critical;

  String get apiValue => name.toUpperCase();

  String get label {
    switch (this) {
      case IncidentSeverity.low:
        return 'Low';
      case IncidentSeverity.medium:
        return 'Medium';
      case IncidentSeverity.high:
        return 'High';
      case IncidentSeverity.critical:
        return 'Critical';
    }
  }

  static IncidentSeverity fromApi(
    String value,
  ) {
    return IncidentSeverity.values.firstWhere(
      (item) => item.apiValue == value,
      orElse: () => IncidentSeverity.medium,
    );
  }
}

enum IncidentReportStatus {
  draft,
  submitted;

  String get apiValue => name.toUpperCase();

  String get label =>
      this == IncidentReportStatus.draft
          ? 'Draft'
          : 'Submitted';

  static IncidentReportStatus fromApi(
    String value,
  ) {
    return value == 'SUBMITTED'
        ? IncidentReportStatus.submitted
        : IncidentReportStatus.draft;
  }
}

enum IncidentAttachmentType {
  photo,
  file;

  static IncidentAttachmentType fromApi(
    String value,
  ) {
    return value == 'PHOTO'
        ? IncidentAttachmentType.photo
        : IncidentAttachmentType.file;
  }
}

/// Evidence already persisted by the backend.
class IncidentAttachment {
  const IncidentAttachment({
    required this.id,
    required this.attachmentType,
    required this.originalFileName,
    required this.mimeType,
    required this.fileSizeBytes,
    required this.createdAt,
  });

  final String id;
  final IncidentAttachmentType attachmentType;
  final String originalFileName;
  final String mimeType;
  final int fileSizeBytes;
  final DateTime createdAt;

  factory IncidentAttachment.fromJson(
    Map<String, dynamic> json,
  ) {
    return IncidentAttachment(
      id: json['id'] as String,
      attachmentType:
          IncidentAttachmentType.fromApi(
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

/// Incident Report returned by the mobile API.
class IncidentReport {
  const IncidentReport({
    required this.id,
    required this.incidentType,
    required this.severity,
    required this.status,
    required this.occurredAt,
    required this.description,
    required this.createdAt,
    required this.updatedAt,
    required this.attachments,
    this.locationDetails,
    this.personsInvolved,
    this.actionTaken,
    this.submittedAt,
  });

  final String id;
  final IncidentType incidentType;
  final IncidentSeverity severity;
  final IncidentReportStatus status;
  final DateTime occurredAt;
  final String? locationDetails;
  final String? personsInvolved;
  final String description;
  final String? actionTaken;
  final DateTime? submittedAt;
  final DateTime createdAt;
  final DateTime updatedAt;
  final List<IncidentAttachment> attachments;

  bool get isDraft =>
      status == IncidentReportStatus.draft;

  int get photoCount => attachments
      .where(
        (item) =>
            item.attachmentType ==
            IncidentAttachmentType.photo,
      )
      .length;

  int get fileCount => attachments
      .where(
        (item) =>
            item.attachmentType ==
            IncidentAttachmentType.file,
      )
      .length;

  factory IncidentReport.fromJson(
    Map<String, dynamic> json,
  ) {
    final rawAttachments =
        json['attachments'] as List<dynamic>? ??
        const [];

    return IncidentReport(
      id: json['id'] as String,
      incidentType: IncidentType.fromApi(
        json['incidentType'] as String,
      ),
      severity: IncidentSeverity.fromApi(
        json['severity'] as String,
      ),
      status: IncidentReportStatus.fromApi(
        json['status'] as String,
      ),
      occurredAt: DateTime.parse(
        json['occurredAt'] as String,
      ),
      locationDetails:
          json['locationDetails'] as String?,
      personsInvolved:
          json['personsInvolved'] as String?,
      description:
          json['description'] as String,
      actionTaken:
          json['actionTaken'] as String?,
      submittedAt: json['submittedAt'] == null
          ? null
          : DateTime.parse(
              json['submittedAt'] as String,
            ),
      createdAt: DateTime.parse(
        json['createdAt'] as String,
      ),
      updatedAt: DateTime.parse(
        json['updatedAt'] as String,
      ),
      attachments: rawAttachments
          .map(
            (item) =>
                IncidentAttachment.fromJson(
              item as Map<String, dynamic>,
            ),
          )
          .toList(growable: false),
    );
  }

  IncidentReport copyWith({
    IncidentReportStatus? status,
    DateTime? submittedAt,
    List<IncidentAttachment>? attachments,
  }) {
    return IncidentReport(
      id: id,
      incidentType: incidentType,
      severity: severity,
      status: status ?? this.status,
      occurredAt: occurredAt,
      locationDetails: locationDetails,
      personsInvolved: personsInvolved,
      description: description,
      actionTaken: actionTaken,
      submittedAt:
          submittedAt ?? this.submittedAt,
      createdAt: createdAt,
      updatedAt: updatedAt,
      attachments:
          attachments ?? this.attachments,
    );
  }
}

/// File selected on-device but not uploaded yet.
class IncidentPendingAttachment {
  const IncidentPendingAttachment({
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
