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

class EligibilityReasonItem {
  const EligibilityReasonItem({
    required this.code,
    required this.message,
    required this.blocking,
  });

  final String code;
  final String message;
  final bool blocking;

  factory EligibilityReasonItem.fromJson(Map<String, dynamic> json) {
    return EligibilityReasonItem(
      code: json['code'] as String? ?? '',
      message: json['message'] as String? ?? '',
      blocking: json['blocking'] as bool? ?? true,
    );
  }
}

class ShiftEligibilityItem {
  const ShiftEligibilityItem({
    required this.eligible,
    required this.reasons,
    this.projectedWeeklyHours,
  });

  final bool eligible;
  final List<EligibilityReasonItem> reasons;
  final String? projectedWeeklyHours;

  factory ShiftEligibilityItem.fromJson(Map<String, dynamic> json) {
    final reasons = json['reasons'] as List<dynamic>? ?? const [];

    return ShiftEligibilityItem(
      eligible: json['eligible'] as bool? ?? false,
      reasons: reasons
          .whereType<Map<String, dynamic>>()
          .map(EligibilityReasonItem.fromJson)
          .toList(),
      projectedWeeklyHours: json['projectedWeeklyHours'] as String?,
    );
  }
}

class ShiftSwapCandidateItem {
  const ShiftSwapCandidateItem({
    required this.employeeId,
    required this.employeeName,
    required this.eligibility,
  });

  final String employeeId;
  final String employeeName;
  final ShiftEligibilityItem eligibility;

  factory ShiftSwapCandidateItem.fromJson(Map<String, dynamic> json) {
    return ShiftSwapCandidateItem(
      employeeId: json['employeeId'] as String? ?? '',
      employeeName: json['employeeName'] as String? ?? '',
      eligibility: ShiftEligibilityItem.fromJson(
        json['eligibility'] as Map<String, dynamic>? ?? const {},
      ),
    );
  }
}

class ShiftSwapItem {
  const ShiftSwapItem({
    required this.id,
    required this.shiftId,
    required this.requestedByEmployeeId,
    required this.requestedByEmployeeName,
    required this.clientName,
    required this.locationName,
    required this.startLocalDateTime,
    required this.endLocalDateTime,
    required this.status,
    required this.createdAt,
    this.proposedEmployeeId,
    this.proposedEmployeeName,
    this.acceptedByEmployeeId,
    this.acceptedByEmployeeName,
    this.siteName,
    this.locationTimezone,
    this.employeeNote,
    this.supervisorNote,
    this.decidedAt,
    this.decidedByEmployeeName,
    this.replacementEligibility,
    this.canAccept = false,
    this.canCancel = false,
  });

  final String id;
  final String shiftId;

  final String requestedByEmployeeId;
  final String requestedByEmployeeName;

  final String? proposedEmployeeId;
  final String? proposedEmployeeName;

  final String? acceptedByEmployeeId;
  final String? acceptedByEmployeeName;

  final String clientName;
  final String locationName;
  final String? siteName;
  final String? locationTimezone;
  final String startLocalDateTime;
  final String endLocalDateTime;

  final String status;
  final String? employeeNote;
  final String? supervisorNote;
  final String createdAt;
  final String? decidedAt;
  final String? decidedByEmployeeName;

  final ShiftEligibilityItem? replacementEligibility;

  final bool canAccept;
  final bool canCancel;

  factory ShiftSwapItem.fromJson(Map<String, dynamic> json) {
    final eligibility = json['replacementEligibility'];

    return ShiftSwapItem(
      id: json['id'] as String? ?? '',
      shiftId: json['shiftId'] as String? ?? '',
      requestedByEmployeeId: json['requestedByEmployeeId'] as String? ?? '',
      requestedByEmployeeName:
          json['requestedByEmployeeName'] as String? ?? '',
      proposedEmployeeId: json['proposedEmployeeId'] as String?,
      proposedEmployeeName: json['proposedEmployeeName'] as String?,
      acceptedByEmployeeId: json['acceptedByEmployeeId'] as String?,
      acceptedByEmployeeName: json['acceptedByEmployeeName'] as String?,
      clientName: json['clientName'] as String? ?? '',
      locationName: json['locationName'] as String? ?? '',
      siteName: json['siteName'] as String?,
      locationTimezone: json['locationTimezone'] as String?,
      startLocalDateTime: json['startLocalDateTime'] as String? ?? '',
      endLocalDateTime: json['endLocalDateTime'] as String? ?? '',
      status: json['status'] as String? ?? '',
      employeeNote: json['employeeNote'] as String?,
      supervisorNote: json['supervisorNote'] as String?,
      createdAt: json['createdAt'] as String? ?? '',
      decidedAt: json['decidedAt'] as String?,
      decidedByEmployeeName: json['decidedByEmployeeName'] as String?,
      replacementEligibility: eligibility is Map<String, dynamic>
          ? ShiftEligibilityItem.fromJson(eligibility)
          : null,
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


/// One date-specific availability exception.
///
/// Exceptions override the recurring weekly schedule for [date].
/// - available=false means the employee is unavailable for the full date.
/// - available=true means only [windows] are available on that date.
class AvailabilityExceptionItem {
  const AvailabilityExceptionItem({
    required this.employeeId,
    required this.date,
    required this.available,
    required this.windows,
  });

  final String employeeId;
  final String date;
  final bool available;
  final List<AvailabilityExceptionWindowItem> windows;

  factory AvailabilityExceptionItem.fromJson(Map<String, dynamic> json) {
    final rawWindows = json['windows'] as List<dynamic>? ?? const [];

    return AvailabilityExceptionItem(
      employeeId: json['employeeId'] as String? ?? '',
      date: json['date'] as String? ?? '',
      available: json['available'] as bool? ?? false,
      windows: rawWindows
          .whereType<Map<String, dynamic>>()
          .map(AvailabilityExceptionWindowItem.fromJson)
          .toList(growable: false),
    );
  }
}

class AvailabilityExceptionWindowItem {
  const AvailabilityExceptionWindowItem({
    required this.startTime,
    required this.endTime,
  });

  final String startTime;
  final String endTime;

  factory AvailabilityExceptionWindowItem.fromJson(
    Map<String, dynamic> json,
  ) {
    return AvailabilityExceptionWindowItem(
      startTime: json['startTime'] as String? ?? '09:00',
      endTime: json['endTime'] as String? ?? '17:00',
    );
  }

  Map<String, dynamic> toJson() => {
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

/// Read-only Training assignment shown to the employee.
class EmployeeTrainingItem {
  const EmployeeTrainingItem({required this.id,required this.courseCode,required this.courseName,required this.assignedDate,required this.status,required this.effectiveStatus,this.dueDate,this.completedDate,this.expirationDate,this.provider,this.score,this.hasDocument=false});
  final String id; final String courseCode; final String courseName; final String assignedDate; final String status; final String effectiveStatus; final String? dueDate; final String? completedDate; final String? expirationDate; final String? provider; final String? score; final bool hasDocument;
  factory EmployeeTrainingItem.fromJson(Map<String,dynamic> json)=>EmployeeTrainingItem(id:json['id'] as String? ?? '',courseCode:json['courseCode'] as String? ?? '',courseName:json['courseName'] as String? ?? '',assignedDate:json['assignedDate'] as String? ?? '',status:json['status'] as String? ?? '',effectiveStatus:json['effectiveStatus'] as String? ?? '',dueDate:json['dueDate'] as String?,completedDate:json['completedDate'] as String?,expirationDate:json['expirationDate'] as String?,provider:json['provider'] as String?,score:json['score'] as String?,hasDocument:json['hasDocument'] as bool? ?? false);
}
