enum ShiftPatrolStatus {
  pending, inProgress, completed;

  bool get isPending => this == ShiftPatrolStatus.pending;
  bool get isInProgress => this == ShiftPatrolStatus.inProgress;
  bool get isCompleted => this == ShiftPatrolStatus.completed;

  static ShiftPatrolStatus fromApi(String value) => switch (value) {
    'IN_PROGRESS' => ShiftPatrolStatus.inProgress,
    'COMPLETED' => ShiftPatrolStatus.completed,
    _ => ShiftPatrolStatus.pending,
  };
}

enum ShiftPatrolCheckpointStatus {
  pending, completed, skipped;

  bool get isCompleted => this == ShiftPatrolCheckpointStatus.completed;
  bool get isSkipped => this == ShiftPatrolCheckpointStatus.skipped;
  bool get isResolved => isCompleted || isSkipped;

  static ShiftPatrolCheckpointStatus fromApi(String value) => switch (value) {
    'COMPLETED' => ShiftPatrolCheckpointStatus.completed,
    'SKIPPED' => ShiftPatrolCheckpointStatus.skipped,
    _ => ShiftPatrolCheckpointStatus.pending,
  };
}

class ShiftPatrolCheckpointAttachment {
  const ShiftPatrolCheckpointAttachment({
    required this.id,
    required this.originalFileName,
    required this.mimeType,
    required this.fileSizeBytes,
    required this.createdAt,
  });

  final String id;
  final String originalFileName;
  final String mimeType;
  final int fileSizeBytes;
  final DateTime createdAt;

  factory ShiftPatrolCheckpointAttachment.fromJson(Map<String, dynamic> json) =>
      ShiftPatrolCheckpointAttachment(
        id: json['id'] as String,
        originalFileName: json['originalFileName'] as String,
        mimeType: json['mimeType'] as String,
        fileSizeBytes: (json['fileSizeBytes'] as num).toInt(),
        createdAt: DateTime.parse(json['createdAt'] as String),
      );
}

/// Snapshot of one checkpoint. The server owns all execution timestamps.
/// Snapshot de un checkpoint. El servidor controla los timestamps de ejecución.
class ShiftPatrolCheckpoint {
  const ShiftPatrolCheckpoint({
    required this.id,
    required this.name,
    required this.sortOrder,
    required this.required,
    required this.status,
    this.instructions,
    this.requireNote = false,
    this.requirePhoto = false,
    this.requireGps = false,
    this.completedAt,
    this.completionNote,
    this.completionLatitude,
    this.completionLongitude,
  });

  final String id;
  final String name;
  final String? instructions;
  final int sortOrder;
  final bool required;
  final bool requireNote;
  final bool requirePhoto;
  final bool requireGps;
  final ShiftPatrolCheckpointStatus status;
  final DateTime? completedAt;
  final String? completionNote;
  final double? completionLatitude;
  final double? completionLongitude;

  bool get isCompleted => status.isCompleted;
  bool get isSkipped => status.isSkipped;
  bool get isResolved => status.isResolved;
  bool get hasExecutionRequirements => requireNote || requirePhoto || requireGps;
  bool get hasCompletionGps =>
      completionLatitude != null && completionLongitude != null;

  factory ShiftPatrolCheckpoint.fromJson(Map<String, dynamic> json) =>
      ShiftPatrolCheckpoint(
        id: json['id'] as String,
        name: json['name'] as String,
        instructions: json['instructions'] as String?,
        sortOrder: (json['sortOrder'] as num).toInt(),
        required: json['required'] as bool? ?? true,
        requireNote: json['requireNote'] as bool? ?? false,
        requirePhoto: json['requirePhoto'] as bool? ?? false,
        requireGps: json['requireGps'] as bool? ?? false,
        status: ShiftPatrolCheckpointStatus.fromApi(json['status'] as String),
        completedAt: json['completedAt'] == null
            ? null
            : DateTime.parse(json['completedAt'] as String),
        completionNote: json['completionNote'] as String?,
        completionLatitude:
            (json['completionLatitude'] as num?)?.toDouble(),
        completionLongitude:
            (json['completionLongitude'] as num?)?.toDouble(),
      );
}

class ShiftPatrol {
  const ShiftPatrol({
    required this.id,
    required this.shiftId,
    required this.sourcePatrolTemplateId,
    required this.name,
    required this.status,
    required this.checkpoints,
    required this.assignedAt,
    this.description,
    this.scheduledAt,
    this.startedAt,
    this.completedAt,
  });

  final String id;
  final String shiftId;
  final String sourcePatrolTemplateId;
  final String name;
  final String? description;
  final DateTime? scheduledAt;
  final ShiftPatrolStatus status;
  final DateTime? startedAt;
  final DateTime? completedAt;
  final List<ShiftPatrolCheckpoint> checkpoints;
  final DateTime assignedAt;

  int get requiredCheckpointCount =>
      checkpoints.where((item) => item.required).length;
  int get resolvedRequiredCheckpointCount =>
      checkpoints.where((item) => item.required && item.isResolved).length;
  bool get canComplete =>
      status.isInProgress && resolvedRequiredCheckpointCount == requiredCheckpointCount;

  factory ShiftPatrol.fromJson(Map<String, dynamic> json) {
    final raw = json['checkpoints'] as List<dynamic>? ?? const [];
    return ShiftPatrol(
      id: json['id'] as String,
      shiftId: json['shiftId'] as String,
      sourcePatrolTemplateId: json['sourcePatrolTemplateId'] as String,
      name: json['name'] as String,
      description: json['description'] as String?,
      scheduledAt: json['scheduledAt'] == null
          ? null
          : DateTime.parse(json['scheduledAt'] as String),
      status: ShiftPatrolStatus.fromApi(json['status'] as String),
      startedAt: json['startedAt'] == null
          ? null
          : DateTime.parse(json['startedAt'] as String),
      completedAt: json['completedAt'] == null
          ? null
          : DateTime.parse(json['completedAt'] as String),
      checkpoints: raw
          .map((item) => ShiftPatrolCheckpoint.fromJson(
                item as Map<String, dynamic>,
              ))
          .toList(growable: false),
      assignedAt: DateTime.parse(json['assignedAt'] as String),
    );
  }
}
