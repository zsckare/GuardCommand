import 'package:flutter/material.dart';

import '../theme/gc_colors.dart';
import '../theme/gc_tokens.dart';

enum GcBadgeTone {
  neutral,
  success,
  warning,
  error,
}

/// Small semantic status label modeled after Untitled UI badges.
class GcBadge extends StatelessWidget {
  const GcBadge({
    required this.label,
    this.tone = GcBadgeTone.neutral,
    super.key,
  });

  final String label;
  final GcBadgeTone tone;

  @override
  Widget build(BuildContext context) {
    final (background, foreground) = switch (tone) {
      GcBadgeTone.neutral => (
          GcColors.backgroundTertiary,
          GcColors.textSecondary,
        ),
      GcBadgeTone.success => (
          GcColors.successSoft,
          GcColors.successPrimary,
        ),
      GcBadgeTone.warning => (
          GcColors.warningSoft,
          GcColors.warningPrimary,
        ),
      GcBadgeTone.error => (
          GcColors.errorSoft,
          GcColors.errorPrimary,
        ),
    };

    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: GcTokens.spaceSm,
        vertical: GcTokens.spaceXs,
      ),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        label,
        style: TextStyle(
          color: foreground,
          fontSize: 12,
          fontWeight: FontWeight.w600,
        ),
      ),
    );
  }
}
