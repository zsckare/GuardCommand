/// Lifecycle used by employee Time Off requests.
enum TimeOffStatus {
  pending,
  approved,
  denied,
  cancelled;

  static TimeOffStatus fromApi(String value) {
    return switch (value) {
      'APPROVED' => TimeOffStatus.approved,
      'DENIED' => TimeOffStatus.denied,
      'CANCELLED' => TimeOffStatus.cancelled,
      _ => TimeOffStatus.pending,
    };
  }
}

enum TimeOffType {
  vacation('VACATION', 'Vacation'),
  sick('SICK', 'Sick'),
  personal('PERSONAL', 'Personal'),
  unpaid('UNPAID', 'Unpaid'),
  other('OTHER', 'Other');

  const TimeOffType(this.apiValue, this.label);
  final String apiValue;
  final String label;

  static TimeOffType fromApi(String value) {
    return TimeOffType.values.firstWhere(
      (item) => item.apiValue == value,
      orElse: () => TimeOffType.other,
    );
  }
}

class TimeOffConflict {
  const TimeOffConflict({
    required this.shiftId,
    required this.branchName,
    required this.clientName,
    required this.locationName,
    required this.siteName,
    required this.timezone,
    required this.startAt,
    required this.endAt,
  });

  final String shiftId;
  final String branchName;
  final String clientName;
  final String locationName;
  final String? siteName;
  final String timezone;
  final DateTime startAt;
  final DateTime endAt;

  factory TimeOffConflict.fromJson(Map<String, dynamic> json) {
    return TimeOffConflict(
      shiftId: json['shiftId'] as String,
      branchName: json['branchName'] as String? ?? '',
      clientName: json['clientName'] as String? ?? '',
      locationName: json['locationName'] as String? ?? '',
      siteName: json['siteName'] as String?,
      timezone: json['timezone'] as String? ?? 'UTC',
      startAt: DateTime.parse(json['startAt'] as String).toLocal(),
      endAt: DateTime.parse(json['endAt'] as String).toLocal(),
    );
  }
}

/// Employee-facing Time Off projection returned by GuardCommand.
class TimeOffRequest {
  const TimeOffRequest({
    required this.id,
    required this.type,
    required this.startAt,
    required this.endAt,
    required this.status,
    required this.reason,
    required this.reviewNote,
    required this.version,
    required this.conflicts,
  });

  final String id;
  final TimeOffType type;
  final DateTime startAt;
  final DateTime endAt;
  final TimeOffStatus status;
  final String? reason;
  final String? reviewNote;
  final int version;
  final List<TimeOffConflict> conflicts;

  bool get canCancel =>
      status == TimeOffStatus.pending || status == TimeOffStatus.approved;

  factory TimeOffRequest.fromJson(Map<String, dynamic> json) {
    final conflictsJson = json['conflicts'] as List<dynamic>? ?? const [];
    return TimeOffRequest(
      id: json['id'] as String,
      type: TimeOffType.fromApi(json['typeCode'] as String? ?? 'OTHER'),
      startAt: DateTime.parse(json['startAt'] as String).toLocal(),
      endAt: DateTime.parse(json['endAt'] as String).toLocal(),
      status: TimeOffStatus.fromApi(json['status'] as String? ?? 'PENDING'),
      reason: json['reason'] as String?,
      reviewNote: json['reviewNote'] as String?,
      version: (json['version'] as num).toInt(),
      conflicts: conflictsJson
          .map((item) => TimeOffConflict.fromJson(item as Map<String, dynamic>))
          .toList(growable: false),
    );
  }
}
