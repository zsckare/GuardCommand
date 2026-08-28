import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_button.dart';
import '../../models/employee_shift.dart';
import '../../state/schedule_controller.dart';

/// Employee acknowledgement UI for an upcoming Shift.
///
/// Place this inside the existing card in the Schedule screen. The shared
/// ScheduleController replaces the Shift with the server response after a
/// successful confirmation.
class ShiftConfirmationAction extends StatelessWidget {
  const ShiftConfirmationAction({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final canConfirm =
        shift.lifecycleStatus == 'ACTIVE' &&
        shift.employeeClockInUtc == null &&
        shift.employeeClockOutUtc == null;

    if (!canConfirm) {
      return const SizedBox.shrink();
    }

    if (shift.isConfirmed) {
      return const GcBadge(
        label: 'Confirmed',
        tone: GcBadgeTone.success,
      );
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GcButton(
          label: 'Confirm shift',
          icon: Icons.check_circle_outline,
          variant: GcButtonVariant.secondary,
          isLoading: controller.isConfirmationLoading,
          onPressed: () => _confirm(context),
        ),
        if (controller.confirmationErrorMessage != null) ...[
          const SizedBox(
            height: GcTokens.spaceSm,
          ),
          Text(
            controller.confirmationErrorMessage!,
            style: const TextStyle(
              color: GcColors.errorPrimary,
              fontSize: 12,
              fontWeight: FontWeight.w500,
            ),
          ),
        ],
      ],
    );
  }

  Future<void> _confirm(
    BuildContext context,
  ) async {
    final success =
        await controller.confirmShift(
      shift,
    );

    if (!context.mounted || !success) {
      return;
    }

    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text(
          'Shift confirmed.',
        ),
      ),
    );
  }
}
