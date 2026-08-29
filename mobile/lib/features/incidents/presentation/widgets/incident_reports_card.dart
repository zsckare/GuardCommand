import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_button.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';
import '../../models/incident_report.dart';
import '../incident_report_page.dart';

/// Shift-level Incident Reports summary shown while the guard is clocked in.
///
/// Unlike DAR, Incident Reports have an explicit DRAFT -> SUBMITTED lifecycle.
/// Submitted reports remain visible but cannot be edited.
class IncidentReportsCard extends StatefulWidget {
  const IncidentReportsCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<IncidentReportsCard> createState() =>
      _IncidentReportsCardState();
}

class _IncidentReportsCardState
    extends State<IncidentReportsCard> {
  @override
  void initState() {
    super.initState();

    WidgetsBinding.instance.addPostFrameCallback(
      (_) {
        if (mounted) {
          widget.controller.loadIncidentReports(
            widget.shift,
          );
        }
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final reports =
        widget.controller.incidentReportsFor(
      widget.shift.id,
    );

    final isLoading =
        widget.controller.isIncidentReportsLoading(
      widget.shift.id,
    );

    final error =
        widget.controller.incidentReportsError(
      widget.shift.id,
    );

    return GcCard(
      child: Column(
        crossAxisAlignment:
            CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Expanded(
                child: Column(
                  crossAxisAlignment:
                      CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Incident Reports',
                      style: TextStyle(
                        color:
                            GcColors.textPrimary,
                        fontSize: 16,
                        fontWeight:
                            FontWeight.w600,
                      ),
                    ),
                    SizedBox(
                      height:
                          GcTokens.spaceXs,
                    ),
                    Text(
                      'Document security and safety incidents',
                      style: TextStyle(
                        color:
                            GcColors.textTertiary,
                        fontSize: 12,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(
                width: GcTokens.spaceMd,
              ),
              SizedBox(
                width: 146,
                child: GcButton(
                  label: 'New Report',
                  icon: Icons.add,
                  onPressed:
                      _openCreate,
                ),
              ),
            ],
          ),
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          if (
            isLoading &&
            reports.isEmpty
          )
            const Center(
              child:
                  CircularProgressIndicator(),
            )
          else if (
            error != null &&
            reports.isEmpty
          )
            _IncidentError(
              message: error,
              onRetry: () =>
                  widget.controller
                      .loadIncidentReports(
                widget.shift,
                force: true,
              ),
            )
          else if (reports.isEmpty)
            const _IncidentEmpty()
          else
            for (
              var index = 0;
              index < reports.length;
              index++
            ) ...[
              _IncidentItem(
                report: reports[index],
                onTap: () =>
                    _openReport(
                  reports[index],
                ),
              ),
              if (
                index <
                reports.length - 1
              )
                const Padding(
                  padding:
                      EdgeInsets.symmetric(
                    vertical:
                        GcTokens.spaceMd,
                  ),
                  child: Divider(
                    height: 1,
                  ),
                ),
            ],
          if (
            error != null &&
            reports.isNotEmpty
          ) ...[
            const SizedBox(
              height: GcTokens.spaceMd,
            ),
            Text(
              error,
              style: const TextStyle(
                color:
                    GcColors.errorPrimary,
                fontSize: 12,
              ),
            ),
          ],
        ],
      ),
    );
  }

  Future<void> _openCreate() async {
    await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) =>
            IncidentReportPage(
          shift: widget.shift,
          controller:
              widget.controller,
        ),
      ),
    );
  }

  Future<void> _openReport(
    IncidentReport report,
  ) async {
    await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) =>
            IncidentReportPage(
          shift: widget.shift,
          controller:
              widget.controller,
          report: report,
        ),
      ),
    );
  }
}

class _IncidentItem extends StatelessWidget {
  const _IncidentItem({
    required this.report,
    required this.onTap,
  });

  final IncidentReport report;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      borderRadius:
          BorderRadius.circular(
        GcTokens.radiusLg,
      ),
      child: Padding(
        padding:
            const EdgeInsets.symmetric(
          vertical: GcTokens.spaceXs,
        ),
        child: Column(
          crossAxisAlignment:
              CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Text(
                  _formatTime(
                    context,
                    report.occurredAt,
                  ),
                  style:
                      const TextStyle(
                    color:
                        GcColors.textPrimary,
                    fontSize: 14,
                    fontWeight:
                        FontWeight.w600,
                  ),
                ),
                const SizedBox(
                  width:
                      GcTokens.spaceSm,
                ),
                Flexible(
                  child: GcBadge(
                    label:
                        report.incidentType.label,
                    tone:
                        GcBadgeTone.neutral,
                  ),
                ),
                const SizedBox(
                  width:
                      GcTokens.spaceXs,
                ),
                GcBadge(
                  label:
                      report.severity.label,
                  tone:
                      _severityTone(
                    report.severity,
                  ),
                ),
                const Spacer(),
                const Icon(
                  Icons.chevron_right,
                  size: 20,
                  color:
                      GcColors.textPlaceholder,
                ),
              ],
            ),
            const SizedBox(
              height: GcTokens.spaceSm,
            ),
            Row(
              children: [
                GcBadge(
                  label:
                      report.status.label,
                  tone: report.isDraft
                      ? GcBadgeTone.warning
                      : GcBadgeTone.success,
                ),
                if (
                  report.attachments
                      .isNotEmpty
                ) ...[
                  const SizedBox(
                    width:
                        GcTokens.spaceMd,
                  ),
                  Icon(
                    Icons.attach_file,
                    size: 15,
                    color:
                        GcColors.textTertiary,
                  ),
                  const SizedBox(
                    width:
                        GcTokens.spaceXs,
                  ),
                  Text(
                    '${report.attachments.length}',
                    style:
                        const TextStyle(
                      color:
                          GcColors.textTertiary,
                      fontSize: 12,
                    ),
                  ),
                ],
              ],
            ),
            const SizedBox(
              height: GcTokens.spaceSm,
            ),
            Text(
              report.description,
              maxLines: 2,
              overflow:
                  TextOverflow.ellipsis,
              style: const TextStyle(
                color:
                    GcColors.textSecondary,
                fontSize: 13,
                height: 1.4,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _IncidentEmpty extends StatelessWidget {
  const _IncidentEmpty();

  @override
  Widget build(BuildContext context) {
    return const Padding(
      padding:
          EdgeInsets.symmetric(
        vertical: GcTokens.spaceMd,
      ),
      child: Row(
        children: [
          Icon(
            Icons.report_outlined,
            color:
                GcColors.textTertiary,
          ),
          SizedBox(
            width:
                GcTokens.spaceMd,
          ),
          Expanded(
            child: Text(
              'No Incident Reports have been created for this shift.',
              style: TextStyle(
                color:
                    GcColors.textTertiary,
                fontSize: 13,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _IncidentError extends StatelessWidget {
  const _IncidentError({
    required this.message,
    required this.onRetry,
  });

  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        Text(
          message,
          style: const TextStyle(
            color:
                GcColors.errorPrimary,
            fontSize: 13,
          ),
        ),
        TextButton(
          onPressed: onRetry,
          child:
              const Text('Try again'),
        ),
      ],
    );
  }
}

GcBadgeTone _severityTone(
  IncidentSeverity severity,
) {
  switch (severity) {
    case IncidentSeverity.low:
      return GcBadgeTone.neutral;
    case IncidentSeverity.medium:
      return GcBadgeTone.warning;
    case IncidentSeverity.high:
    case IncidentSeverity.critical:
      return GcBadgeTone.error;
  }
}

String _formatTime(
  BuildContext context,
  DateTime value,
) {
  return MaterialLocalizations.of(context)
      .formatTimeOfDay(
    TimeOfDay.fromDateTime(
      value.toLocal(),
    ),
  );
}
