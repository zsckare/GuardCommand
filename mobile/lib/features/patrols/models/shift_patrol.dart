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
  pending, completed;

  bool get isCompleted => this == ShiftPatrolCheckpointStatus.completed;

  static ShiftPatrolCheckpointStatus fromApi(String value) =>
      value == 'COMPLETED'
          ? ShiftPatrolCheckpointStatus.completed
          : ShiftPatrolCheckpointStatus.pending;
}

/// Snapshot of one checkpoint. The server owns all execution timestamps.
class ShiftPatrolCheckpoint {
  const ShiftPatrolCheckpoint({
    required this.id, required this.name, required this.sortOrder,
    required this.required, required this.status, this.instructions,
    this.completedAt,
  });

  final String id;
  final String name;
  final String? instructions;
  final int sortOrder;
  final bool required;
  final ShiftPatrolCheckpointStatus status;
  final DateTime? completedAt;

  bool get isCompleted => status.isCompleted;

  factory ShiftPatrolCheckpoint.fromJson(Map<String, dynamic> json) =>
      ShiftPatrolCheckpoint(
        id: json['id'] as String,
        name: json['name'] as String,
        instructions: json['instructions'] as String?,
        sortOrder: (json['sortOrder'] as num).toInt(),
        required: json['required'] as bool? ?? true,
        status: ShiftPatrolCheckpointStatus.fromApi(json['status'] as String),
        completedAt: json['completedAt'] == null
            ? null
            : DateTime.parse(json['completedAt'] as String),
      );
}

/// Operational Patrol snapshot assigned to one concrete Shift.
class ShiftPatrol {
  const ShiftPatrol({
    required this.id, required this.shiftId,
    required this.sourcePatrolTemplateId, required this.name,
    required this.status, required this.checkpoints, required this.assignedAt,
    this.description, this.scheduledAt, this.startedAt, this.completedAt,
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
  int get completedRequiredCheckpointCount =>
      checkpoints.where((item) => item.required && item.isCompleted).length;
  bool get canComplete =>
      status.isInProgress &&
      completedRequiredCheckpointCount == requiredCheckpointCount;

  factory ShiftPatrol.fromJson(Map<String, dynamic> json) {
    final raw = json['checkpoints'] as List<dynamic>? ?? const [];
    return ShiftPatrol(
      id: json['id'] as String,
      shiftId: json['shiftId'] as String,
      sourcePatrolTemplateId: json['sourcePatrolTemplateId'] as String,
      name: json['name'] as String,
      description: json['description'] as String?,
      scheduledAt: json['scheduledAt'] == null
          ? null : DateTime.parse(json['scheduledAt'] as String),
      status: ShiftPatrolStatus.fromApi(json['status'] as String),
      startedAt: json['startedAt'] == null
          ? null : DateTime.parse(json['startedAt'] as String),
      completedAt: json['completedAt'] == null
          ? null : DateTime.parse(json['completedAt'] as String),
      checkpoints: raw.map((item) => ShiftPatrolCheckpoint.fromJson(
        item as Map<String, dynamic>,
      )).toList(growable: false),
      assignedAt: DateTime.parse(json['assignedAt'] as String),
    );
  }
}
