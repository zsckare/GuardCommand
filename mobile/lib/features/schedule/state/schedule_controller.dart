import 'package:flutter/foundation.dart';

import '../../../core/api/api_exception.dart';
import '../data/schedule_repository.dart';
import '../models/employee_shift.dart';

/// Observable state shared by Home, Schedule and My Shift.
///
/// Comparable concepts:
/// - Android/Kotlin: a shared ViewModel.
/// - SwiftUI: an ObservableObject shared by several screens.
class ScheduleController extends ChangeNotifier {
  ScheduleController({
    required ScheduleRepository scheduleRepository,
  }) : _scheduleRepository = scheduleRepository;

  final ScheduleRepository _scheduleRepository;

  bool _isLoading = false;
  bool _hasLoaded = false;
  String? _errorMessage;
  List<EmployeeShift> _shifts = const [];

  bool _isClockActionLoading = false;
  String? _clockActionErrorMessage;

  bool _isConfirmationLoading = false;
  String? _confirmationErrorMessage;

  bool get isLoading => _isLoading;
  bool get hasLoaded => _hasLoaded;
  String? get errorMessage => _errorMessage;
  List<EmployeeShift> get shifts => _shifts;

  bool get isClockActionLoading => _isClockActionLoading;
  String? get clockActionErrorMessage => _clockActionErrorMessage;

  bool get isConfirmationLoading =>
      _isConfirmationLoading;

  String? get confirmationErrorMessage =>
      _confirmationErrorMessage;

  /// Loads the previous 14 days plus the next 60 days.
  Future<void> load() async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    final now = DateTime.now();
    final from = DateTime(
      now.year,
      now.month,
      now.day,
    ).subtract(const Duration(days: 14));
    final to = DateTime(
      now.year,
      now.month,
      now.day,
    ).add(const Duration(days: 61));

    try {
      final result = await _scheduleRepository.getMyShifts(
        from: from,
        to: to,
      );

      _shifts = [...result]
        ..sort(
          (a, b) => a.startLocalDateTime.compareTo(
            b.startLocalDateTime,
          ),
        );

      _hasLoaded = true;
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } catch (_) {
      _errorMessage =
          'Unable to load your schedule. Please try again.';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> refresh() => load();

  /// Confirms the exact current Shift revision.
  Future<bool> confirmShift(
    EmployeeShift shift,
  ) async {
    if (_isConfirmationLoading || shift.isConfirmed) {
      return false;
    }

    _isConfirmationLoading = true;
    _confirmationErrorMessage = null;
    notifyListeners();

    try {
      final updatedShift =
          await _scheduleRepository.confirmShift(
        shift.id,
      );

      _replaceShift(updatedShift);
      return true;
    } on ApiException catch (error) {
      _confirmationErrorMessage = error.message;
      return false;
    } catch (_) {
      _confirmationErrorMessage =
          'Unable to confirm this shift. Please try again.';
      return false;
    } finally {
      _isConfirmationLoading = false;
      notifyListeners();
    }
  }

  /// Sends Clock In to the backend and replaces the local Shift with the
  /// authoritative response returned by the server.
  Future<bool> clockIn(
    EmployeeShift shift,
  ) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockIn(
        shift.id,
      ),
    );
  }

  Future<bool> clockOut(
    EmployeeShift shift,
  ) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockOut(
        shift.id,
      ),
    );
  }

  Future<bool> clockInBreak({
    required EmployeeShift shift,
    required EmployeeShiftBreak breakItem,
  }) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockInBreak(
        shiftId: shift.id,
        breakId: breakItem.id,
      ),
    );
  }

  Future<bool> clockOutBreak({
    required EmployeeShift shift,
    required EmployeeShiftBreak breakItem,
  }) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockOutBreak(
        shiftId: shift.id,
        breakId: breakItem.id,
      ),
    );
  }

  Future<bool> _performClockAction({
    required Future<EmployeeShift> Function() action,
  }) async {
    if (_isClockActionLoading) {
      return false;
    }

    _isClockActionLoading = true;
    _clockActionErrorMessage = null;
    notifyListeners();

    try {
      final updatedShift = await action();
      _replaceShift(updatedShift);
      return true;
    } on ApiException catch (error) {
      _clockActionErrorMessage = error.message;
      return false;
    } catch (_) {
      _clockActionErrorMessage =
          'Unable to update your clock status. Please try again.';
      return false;
    } finally {
      _isClockActionLoading = false;
      notifyListeners();
    }
  }

  /// One shared update automatically refreshes Home, Schedule and My Shift.
  void _replaceShift(
    EmployeeShift updatedShift,
  ) {
    _shifts = _shifts
        .map(
          (shift) => shift.id == updatedShift.id
              ? updatedShift
              : shift,
        )
        .toList()
      ..sort(
        (a, b) => a.startLocalDateTime.compareTo(
          b.startLocalDateTime,
        ),
      );
  }

  List<EmployeeShift> get upcomingShifts {
    final now = DateTime.now();

    return _shifts
        .where(
          (shift) =>
              shift.employeeClockOutUtc == null &&
              shift.endLocalDateTime.isAfter(now),
        )
        .toList(growable: false);
  }

  List<EmployeeShift> get previousShifts {
    final now = DateTime.now();

    return _shifts
        .where(
          (shift) =>
              shift.employeeClockOutUtc != null ||
              !shift.endLocalDateTime.isAfter(now),
        )
        .toList(growable: false)
        .reversed
        .toList(growable: false);
  }
}
