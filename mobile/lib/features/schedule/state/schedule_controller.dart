import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:open_filex/open_filex.dart';

import '../../../core/api/api_exception.dart';
import '../data/schedule_repository.dart';
import '../models/employee_post_order.dart';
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

  /*
   * Post Orders are cached per Shift. They are deliberately not embedded in
   * EmployeeShift because they are operational data loaded only after Clock In.
   */
  final Map<String, List<EmployeePostOrder>>
      _postOrdersByShift = {};

  final Set<String> _postOrdersLoading =
      <String>{};

  final Set<String> _postOrderActionsLoading =
      <String>{};

  final Map<String, String>
      _postOrdersErrors = {};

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

  List<EmployeePostOrder> postOrdersFor(
    String shiftId,
  ) =>
      _postOrdersByShift[shiftId] ??
      const [];

  bool isPostOrdersLoading(
    String shiftId,
  ) =>
      _postOrdersLoading.contains(
        shiftId,
      );

  bool isPostOrderActionLoading(
    String versionId,
  ) =>
      _postOrderActionsLoading.contains(
        versionId,
      );

  String? postOrdersError(
    String shiftId,
  ) =>
      _postOrdersErrors[shiftId];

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

  /// Loads current Post Orders for an active Shift.
  Future<void> loadPostOrders(
    EmployeeShift shift, {
    bool force = false,
  }) async {
    if (
      _postOrdersLoading.contains(shift.id) ||
      (!force &&
          _postOrdersByShift.containsKey(
            shift.id,
          ))
    ) {
      return;
    }

    _postOrdersLoading.add(
      shift.id,
    );
    _postOrdersErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      _postOrdersByShift[shift.id] =
          await _scheduleRepository.getPostOrders(
        shift.id,
      );
    } on ApiException catch (error) {
      _postOrdersErrors[shift.id] =
          error.message;
    } catch (_) {
      _postOrdersErrors[shift.id] =
          'Unable to load Post Orders.';
    } finally {
      _postOrdersLoading.remove(
        shift.id,
      );
      notifyListeners();
    }
  }

  /// Acknowledges the exact version currently shown to the employee.
  Future<bool> acknowledgePostOrder({
    required EmployeeShift shift,
    required EmployeePostOrder postOrder,
  }) async {
    if (
      postOrder.isAcknowledged ||
      _postOrderActionsLoading.contains(
        postOrder.versionId,
      )
    ) {
      return false;
    }

    _postOrderActionsLoading.add(
      postOrder.versionId,
    );
    _postOrdersErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final updated =
          await _scheduleRepository
              .acknowledgePostOrder(
        shiftId: shift.id,
        versionId:
            postOrder.versionId,
      );

      final current =
          postOrdersFor(
            shift.id,
          );

      _postOrdersByShift[shift.id] =
          current
              .map(
                (item) =>
                    item.versionId ==
                            updated.versionId
                        ? updated
                        : item,
              )
              .toList(
                growable: false,
              );

      return true;
    } on ApiException catch (error) {
      _postOrdersErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _postOrdersErrors[shift.id] =
          'Unable to acknowledge this Post Order.';
      return false;
    } finally {
      _postOrderActionsLoading.remove(
        postOrder.versionId,
      );
      notifyListeners();
    }
  }

  /// Downloads the authenticated PDF to a temporary file and opens the
  /// platform's normal PDF viewer.
  Future<bool> openPostOrderPdf({
    required EmployeeShift shift,
    required EmployeePostOrder postOrder,
  }) async {
    if (
      _postOrderActionsLoading.contains(
        postOrder.versionId,
      )
    ) {
      return false;
    }

    _postOrderActionsLoading.add(
      postOrder.versionId,
    );
    _postOrdersErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final bytes =
          await _scheduleRepository
              .downloadPostOrderPdf(
        shiftId: shift.id,
        versionId:
            postOrder.versionId,
      );

      final safeName =
          postOrder.originalFileName
              .replaceAll(
                RegExp(
                  r'[^A-Za-z0-9._-]',
                ),
                '_',
              );

      final file =
          File(
        '${Directory.systemTemp.path}/gc_${postOrder.versionId}_$safeName',
      );

      await file.writeAsBytes(
        bytes,
        flush: true,
      );

      final result =
          await OpenFilex.open(
        file.path,
        type: 'application/pdf',
      );

      if (
        result.type !=
        ResultType.done
      ) {
        _postOrdersErrors[shift.id] =
            result.message.isNotEmpty
                ? result.message
                : 'Unable to open the PDF.';
        return false;
      }

      return true;
    } on ApiException catch (error) {
      _postOrdersErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _postOrdersErrors[shift.id] =
          'Unable to open this Post Order PDF.';
      return false;
    } finally {
      _postOrderActionsLoading.remove(
        postOrder.versionId,
      );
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
    final success =
        await _performClockAction(
      action: () => _scheduleRepository.clockOut(
        shift.id,
      ),
    );

    if (success) {
      _postOrdersByShift.remove(
        shift.id,
      );
      _postOrdersErrors.remove(
        shift.id,
      );
    }

    return success;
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
