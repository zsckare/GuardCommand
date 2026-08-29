enum ShiftTaskStatus {
  pending,
  completed;

  bool get isCompleted =>
      this == ShiftTaskStatus.completed;

  static ShiftTaskStatus fromApi(
    String value,
  ) {
    return value == 'COMPLETED'
        ? ShiftTaskStatus.completed
        : ShiftTaskStatus.pending;
  }
}

/// One checklist/task assigned to a concrete Shift.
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
    this.completedAt,
    this.completedByEmployeeId,
  });

  final String id;
  final String shiftId;
  final String title;
  final String? instructions;
  final int sortOrder;
  final DateTime? dueAt;
  final ShiftTaskStatus status;
  final DateTime? completedAt;
  final String? completedByEmployeeId;
  final DateTime createdAt;
  final DateTime updatedAt;

  bool get isCompleted =>
      status.isCompleted;

  factory ShiftTask.fromJson(
    Map<String, dynamic> json,
  ) {
    return ShiftTask(
      id: json['id'] as String,
      shiftId: json['shiftId'] as String,
      title: json['title'] as String,
      instructions:
          json['instructions'] as String?,
      sortOrder:
          (json['sortOrder'] as num).toInt(),
      dueAt: json['dueAt'] == null
          ? null
          : DateTime.parse(
              json['dueAt'] as String,
            ),
      status: ShiftTaskStatus.fromApi(
        json['status'] as String,
      ),
      completedAt:
          json['completedAt'] == null
              ? null
              : DateTime.parse(
                  json['completedAt']
                      as String,
                ),
      completedByEmployeeId:
          json['completedByEmployeeId']
              as String?,
      createdAt: DateTime.parse(
        json['createdAt'] as String,
      ),
      updatedAt: DateTime.parse(
        json['updatedAt'] as String,
      ),
    );
  }
}
