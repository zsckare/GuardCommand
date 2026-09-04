/// Models used by the employee self-service surfaces added in phases 3 and 4.
///
/// The mobile app deliberately keeps these DTO-oriented models small. Business
/// decisions such as eligibility, overtime projection and credential validity
/// remain authoritative in the backend.
class EligibilityReason {
  const EligibilityReason({
    required this.code,
    required this.message,
    required this.blocking,
  });

  final String code;
  final String message;
  final bool blocking;

  factory EligibilityReason.fromJson(Map<String, dynamic> json) {
    return EligibilityReason(
      code: json['code'] as String? ?? '',
      message: json['message'] as String? ?? '',
      blocking: json['blocking'] as bool? ?? true,
    );
  }
}

class ShiftEligibility {
  const ShiftEligibility({
    required this.eligible,
    required this.reasons,
    this.projectedWeeklyHours,
  });

  final bool eligible;
  final List<EligibilityReason> reasons;
  final String? projectedWeeklyHours;

  factory ShiftEligibility.fromJson(Map<String, dynamic> json) {
    return ShiftEligibility(
      eligible: json['eligible'] as bool? ?? false,
      reasons: (json['reasons'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(EligibilityReason.fromJson)
          .toList(),
      projectedWeeklyHours: json['projectedWeeklyHours'] as String?,
    );
  }
}

class OpenShiftItem {
  const OpenShiftItem({
    required this.id,
    required this.clientName,
    required this.locationName,
    required this.startLocalDateTime,
    required this.endLocalDateTime,
    required this.durationHours,
    required this.eligibility,
    this.siteName,
    this.requestStatus,
  });

  final String id;
  final String clientName;
  final String locationName;
  final String? siteName;
  final String startLocalDateTime;
  final String endLocalDateTime;
  final String durationHours;
  final ShiftEligibility eligibility;
  final String? requestStatus;

  factory OpenShiftItem.fromJson(Map<String, dynamic> json) {
    return OpenShiftItem(
      id: json['id'] as String? ?? '',
      clientName: json['clientName'] as String? ?? '',
      locationName: json['locationName'] as String? ?? '',
      siteName: json['siteName'] as String?,
      startLocalDateTime: json['startLocalDateTime'] as String? ?? '',
      endLocalDateTime: json['endLocalDateTime'] as String? ?? '',
      durationHours: json['durationHours'] as String? ?? '0',
      eligibility: ShiftEligibility.fromJson(
        json['eligibility'] as Map<String, dynamic>? ?? const {},
      ),
      requestStatus: json['requestStatus'] as String?,
    );
  }
}

class ShiftSwapItem {
  const ShiftSwapItem({
    required this.id,
    required this.shiftId,
    required this.requestedByEmployeeName,
    required this.status,
    required this.createdAt,
    this.proposedEmployeeId,
    this.acceptedByEmployeeId,
    this.employeeNote,
    this.supervisorNote,
    this.canAccept = false,
    this.canCancel = false,
  });

  final String id;
  final String shiftId;
  final String requestedByEmployeeName;
  final String? proposedEmployeeId;
  final String? acceptedByEmployeeId;
  final String status;
  final String? employeeNote;
  final String? supervisorNote;
  final String createdAt;
  final bool canAccept;
  final bool canCancel;

  factory ShiftSwapItem.fromJson(Map<String, dynamic> json) {
    return ShiftSwapItem(
      id: json['id'] as String? ?? '',
      shiftId: json['shiftId'] as String? ?? '',
      requestedByEmployeeName:
          json['requestedByEmployeeName'] as String? ?? '',
      proposedEmployeeId: json['proposedEmployeeId'] as String?,
      acceptedByEmployeeId: json['acceptedByEmployeeId'] as String?,
      status: json['status'] as String? ?? '',
      employeeNote: json['employeeNote'] as String?,
      supervisorNote: json['supervisorNote'] as String?,
      createdAt: json['createdAt'] as String? ?? '',
      canAccept: json['canAccept'] as bool? ?? false,
      canCancel: json['canCancel'] as bool? ?? false,
    );
  }
}

class AvailabilityRuleItem {
  const AvailabilityRuleItem({
    required this.dayOfWeek,
    required this.startTime,
    required this.endTime,
  });

  final String dayOfWeek;
  final String startTime;
  final String endTime;

  factory AvailabilityRuleItem.fromJson(Map<String, dynamic> json) {
    return AvailabilityRuleItem(
      dayOfWeek: json['dayOfWeek'] as String? ?? '',
      startTime: json['startTime'] as String? ?? '09:00',
      endTime: json['endTime'] as String? ?? '17:00',
    );
  }

  Map<String, dynamic> toJson() => {
        'dayOfWeek': dayOfWeek,
        'startTime': startTime,
        'endTime': endTime,
      };
}

class HoursPreview {
  const HoursPreview({
    required this.from,
    required this.to,
    required this.regularHours,
    required this.overtimeHours,
    required this.doubleTimeHours,
    required this.holidayHours,
    required this.status,
  });

  final String from;
  final String to;
  final String regularHours;
  final String overtimeHours;
  final String doubleTimeHours;
  final String holidayHours;
  final String status;

  factory HoursPreview.fromJson(Map<String, dynamic> json) {
    return HoursPreview(
      from: json['from'] as String? ?? '',
      to: json['to'] as String? ?? '',
      regularHours: json['regularHours'] as String? ?? '0',
      overtimeHours: json['overtimeHours'] as String? ?? '0',
      doubleTimeHours: json['doubleTimeHours'] as String? ?? '0',
      holidayHours: json['holidayHours'] as String? ?? '0',
      status: json['status'] as String? ?? 'ESTIMATED_IN_PROGRESS',
    );
  }
}

class EmployeeCredentialItem {
  const EmployeeCredentialItem({
    required this.id,
    required this.credentialTypeName,
    required this.status,
    this.credentialNumber,
    this.issuedDate,
    this.expirationDate,
    this.issuingAuthority,
    this.notes,
  });

  final String id;
  final String credentialTypeName;
  final String status;
  final String? credentialNumber;
  final String? issuedDate;
  final String? expirationDate;
  final String? issuingAuthority;
  final String? notes;

  factory EmployeeCredentialItem.fromJson(Map<String, dynamic> json) {
    return EmployeeCredentialItem(
      id: json['id'] as String? ?? '',
      credentialTypeName: json['credentialTypeName'] as String? ?? '',
      status: json['status'] as String? ?? '',
      credentialNumber: json['credentialNumber'] as String?,
      issuedDate: json['issuedDate'] as String?,
      expirationDate: json['expirationDate'] as String?,
      issuingAuthority: json['issuingAuthority'] as String?,
      notes: json['notes'] as String?,
    );
  }
}
