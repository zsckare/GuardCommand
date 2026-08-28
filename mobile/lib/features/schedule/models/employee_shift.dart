/// Mobile representation of one Shift assigned to the signed-in employee.
///
/// The backend returns display-ready related data (client/location/site) so the
/// phone does not need to request each entity separately.
class EmployeeShift {
  const EmployeeShift({
    required this.id,
    required this.version,
    required this.startLocalDateTime,
    required this.endLocalDateTime,
    required this.client,
    required this.location,
    required this.breaks,
    required this.publicationStatus,
    required this.lifecycleStatus,
    this.site,
    this.notes,
    this.employeeClockInUtc,
    this.employeeClockOutUtc,
    this.employeeConfirmedAt,
    this.employeeConfirmedVersion,
  });

  final String id;
  final int version;
  final DateTime startLocalDateTime;
  final DateTime endLocalDateTime;
  final EmployeeShiftClient client;
  final EmployeeShiftLocation location;
  final EmployeeShiftSite? site;
  final List<EmployeeShiftBreak> breaks;
  final String publicationStatus;
  final String lifecycleStatus;
  final String? notes;
  final DateTime? employeeClockInUtc;
  final DateTime? employeeClockOutUtc;

  final DateTime? employeeConfirmedAt;
  final int? employeeConfirmedVersion;

  factory EmployeeShift.fromJson(
    Map<String, dynamic> json,
  ) {
    return EmployeeShift(
      id: json['id'] as String,
      version: json['version'] as int,
      startLocalDateTime: DateTime.parse(
        json['startLocalDateTime'] as String,
      ),
      endLocalDateTime: DateTime.parse(
        json['endLocalDateTime'] as String,
      ),
      client: EmployeeShiftClient.fromJson(
        json['client'] as Map<String, dynamic>,
      ),
      location: EmployeeShiftLocation.fromJson(
        json['location'] as Map<String, dynamic>,
      ),
      site: json['site'] == null
          ? null
          : EmployeeShiftSite.fromJson(
              json['site'] as Map<String, dynamic>,
            ),
      breaks: (json['breaks'] as List<dynamic>? ?? const [])
          .map(
            (item) => EmployeeShiftBreak.fromJson(
              item as Map<String, dynamic>,
            ),
          )
          .toList(growable: false),
      publicationStatus:
          json['publicationStatus'] as String,
      lifecycleStatus:
          json['lifecycleStatus'] as String,
      notes: json['notes'] as String?,
      employeeClockInUtc:
          _parseOptionalDateTime(
        json['employeeClockInUtc'],
      ),
      employeeClockOutUtc:
          _parseOptionalDateTime(
        json['employeeClockOutUtc'],
      ),
      employeeConfirmedAt:
          _parseOptionalDateTime(
        json['employeeConfirmedAt'],
      ),
      employeeConfirmedVersion:
          json['employeeConfirmedVersion'] as int?,
    );
  }

  /// A shift is considered active on-device after clock-in and before clock-out.
  bool get isClockedIn =>
      employeeClockInUtc != null &&
      employeeClockOutUtc == null;

  /// True only if the employee confirmed this exact Shift revision.
  bool get isConfirmed =>
      employeeConfirmedAt != null &&
      employeeConfirmedVersion == version;

  int get totalBreakMinutes => breaks.fold(
        0,
        (total, item) => total + item.durationMinutes,
      );

  static DateTime? _parseOptionalDateTime(
    Object? value,
  ) {
    if (value is! String || value.isEmpty) {
      return null;
    }

    return DateTime.parse(value);
  }
}

class EmployeeShiftClient {
  const EmployeeShiftClient({
    required this.id,
    required this.name,
  });

  final String id;
  final String name;

  factory EmployeeShiftClient.fromJson(
    Map<String, dynamic> json,
  ) {
    return EmployeeShiftClient(
      id: json['id'] as String,
      name: json['name'] as String,
    );
  }
}

class EmployeeShiftLocation {
  const EmployeeShiftLocation({
    required this.id,
    required this.name,
    this.addressLine1,
    this.addressLine2,
    this.city,
    this.state,
    this.postalCode,
    this.country,
    this.timezone,
  });

  final String id;
  final String name;
  final String? addressLine1;
  final String? addressLine2;
  final String? city;
  final String? state;
  final String? postalCode;
  final String? country;
  final String? timezone;

  factory EmployeeShiftLocation.fromJson(
    Map<String, dynamic> json,
  ) {
    return EmployeeShiftLocation(
      id: json['id'] as String,
      name: json['name'] as String,
      addressLine1: json['addressLine1'] as String?,
      addressLine2: json['addressLine2'] as String?,
      city: json['city'] as String?,
      state: json['state'] as String?,
      postalCode: json['postalCode'] as String?,
      country: json['country'] as String?,
      timezone: json['timezone'] as String?,
    );
  }

  /// Builds a compact human-readable address while skipping missing fields.
  String? get formattedAddress {
    final firstLine = [
      addressLine1,
      addressLine2,
    ].where(_hasText).join(', ');

    final secondLine = [
      city,
      state,
      postalCode,
    ].where(_hasText).join(', ');

    final parts = [
      firstLine,
      secondLine,
      country,
    ].where(_hasText).toList();

    if (parts.isEmpty) return null;
    return parts.join('\n');
  }

  static bool _hasText(String? value) =>
      value != null && value.trim().isNotEmpty;
}

class EmployeeShiftSite {
  const EmployeeShiftSite({
    required this.id,
    required this.name,
  });

  final String id;
  final String name;

  factory EmployeeShiftSite.fromJson(
    Map<String, dynamic> json,
  ) {
    return EmployeeShiftSite(
      id: json['id'] as String,
      name: json['name'] as String,
    );
  }
}

class EmployeeShiftBreak {
  const EmployeeShiftBreak({
    required this.id,
    required this.breakTypeName,
    required this.payrollTreatment,
    required this.durationMinutes,
    this.startLocalDateTime,
    this.endLocalDateTime,
    this.employeeClockInUtc,
    this.employeeClockOutUtc,
  });

  final String id;

  /// Display name configured by the company, e.g. Lunch or Rest Break.
  final String breakTypeName;

  /// Backend BreakTreatment value: NONE, BASE or WORK.
  ///
  /// We keep it in the mobile model because payroll behavior belongs to the
  /// configured Break Type, not to hard-coded mobile assumptions.
  final String payrollTreatment;

  final int durationMinutes;
  final DateTime? startLocalDateTime;
  final DateTime? endLocalDateTime;

  /// Actual server-recorded break timestamps.
  final DateTime? employeeClockInUtc;
  final DateTime? employeeClockOutUtc;

  bool get isClockedIn =>
      employeeClockInUtc != null &&
      employeeClockOutUtc == null;

  bool get isCompleted =>
      employeeClockInUtc != null &&
      employeeClockOutUtc != null;

  factory EmployeeShiftBreak.fromJson(
    Map<String, dynamic> json,
  ) {
    return EmployeeShiftBreak(
      id: json['id'] as String,
      breakTypeName:
          json['breakTypeName'] as String,
      payrollTreatment:
          json['payrollTreatment'] as String,
      durationMinutes:
          json['durationMinutes'] as int,
      startLocalDateTime: _parse(
        json['startLocalDateTime'],
      ),
      endLocalDateTime: _parse(
        json['endLocalDateTime'],
      ),
      employeeClockInUtc: _parse(
        json['employeeClockInUtc'],
      ),
      employeeClockOutUtc: _parse(
        json['employeeClockOutUtc'],
      ),
    );
  }

  static DateTime? _parse(Object? value) {
    if (value is! String || value.isEmpty) {
      return null;
    }
    return DateTime.parse(value);
  }
}
