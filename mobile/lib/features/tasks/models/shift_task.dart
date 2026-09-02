enum ShiftTaskStatus {
  pending,
  completed;

  bool get isCompleted => this == ShiftTaskStatus.completed;

  static ShiftTaskStatus fromApi(String value) =>
      value == 'COMPLETED' ? ShiftTaskStatus.completed : ShiftTaskStatus.pending;
}

/// Photo evidence returned by the Task execution API.
/// Evidencia fotográfica devuelta por la API de ejecución de Tasks.
class ShiftTaskAttachment {
  const ShiftTaskAttachment({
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

  factory ShiftTaskAttachment.fromJson(Map<String, dynamic> json) =>
      ShiftTaskAttachment(
        id: json['id'] as String,
        originalFileName: json['originalFileName'] as String,
        mimeType: json['mimeType'] as String,
        fileSizeBytes: (json['fileSizeBytes'] as num).toInt(),
        createdAt: DateTime.parse(json['createdAt'] as String),
      );
}

/// One checklist/task assigned to a concrete Shift.
/// Una tarea/checklist asignada a un Shift concreto.
class ShiftTask {
  const ShiftTask({
    required this.id,
    required this.shiftId,
    required this.title,
    required this.sortOrder,
    required this.status,
    required this.createdAt,
    required this.updatedAt,
    this.instructions,
    this.dueAt,
    this.required = true,
    this.requireNote = false,
    this.requirePhoto = false,
    this.requireGps = false,
    this.completedAt,
    this.completedByEmployeeId,
    this.completionNote,
    this.completionLatitude,
    this.completionLongitude,
  });

  final String id;
  final String shiftId;
  final String title;
  final String? instructions;
  final int sortOrder;
  final DateTime? dueAt;
  final bool required;
  final bool requireNote;
  final bool requirePhoto;
  final bool requireGps;
  final ShiftTaskStatus status;
  final DateTime? completedAt;
  final String? completedByEmployeeId;
  final String? completionNote;
  final double? completionLatitude;
  final double? completionLongitude;
  final DateTime createdAt;
  final DateTime updatedAt;

  bool get isCompleted => status.isCompleted;
  bool get hasExecutionRequirements => requireNote || requirePhoto || requireGps;
  bool get hasCompletionGps =>
      completionLatitude != null && completionLongitude != null;

  factory ShiftTask.fromJson(Map<String, dynamic> json) => ShiftTask(
        id: json['id'] as String,
        shiftId: json['shiftId'] as String,
        title: json['title'] as String,
        instructions: json['instructions'] as String?,
        sortOrder: (json['sortOrder'] as num).toInt(),
        dueAt: json['dueAt'] == null
            ? null
            : DateTime.parse(json['dueAt'] as String),
        required: json['required'] as bool? ?? true,
        requireNote: json['requireNote'] as bool? ?? false,
        requirePhoto: json['requirePhoto'] as bool? ?? false,
        requireGps: json['requireGps'] as bool? ?? false,
        status: ShiftTaskStatus.fromApi(json['status'] as String),
        completedAt: json['completedAt'] == null
            ? null
            : DateTime.parse(json['completedAt'] as String),
        completedByEmployeeId: json['completedByEmployeeId'] as String?,
        completionNote: json['completionNote'] as String?,
        completionLatitude: (json['completionLatitude'] as num?)?.toDouble(),
        completionLongitude: (json['completionLongitude'] as num?)?.toDouble(),
        createdAt: DateTime.parse(json['createdAt'] as String),
        updatedAt: DateTime.parse(json['updatedAt'] as String),
      );
}
