import 'package:flutter/material.dart';

import '../theme/gc_colors.dart';
import '../theme/gc_tokens.dart';
import 'gc_card.dart';

/// Reusable empty-state presentation.
///
/// Schedule, notifications, open shifts and other modules can share this
/// instead of each screen creating its own placeholder design.
class GcEmptyState extends StatelessWidget {
  const GcEmptyState({
    required this.icon,
    required this.title,
    required this.message,
    this.action,
    super.key,
  });

  final IconData icon;
  final String title;
  final String message;
  final Widget? action;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      padding: const EdgeInsets.all(
        GcTokens.space2xl,
      ),
      child: Column(
        children: [
          Container(
            width: 48,
            height: 48,
            decoration: BoxDecoration(
              color: GcColors.backgroundTertiary,
              borderRadius: BorderRadius.circular(
                GcTokens.radiusLg,
              ),
            ),
            child: Icon(
              icon,
              color: GcColors.textSecondary,
              size: 24,
            ),
          ),
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          Text(
            title,
            textAlign: TextAlign.center,
            style: Theme.of(context)
                .textTheme
                .titleMedium,
          ),
          const SizedBox(
            height: GcTokens.spaceSm,
          ),
          Text(
            message,
            textAlign: TextAlign.center,
            style: Theme.of(context)
                .textTheme
                .bodyMedium
                ?.copyWith(
                  color: GcColors.textTertiary,
                ),
          ),
          if (action != null) ...[
            const SizedBox(
              height: GcTokens.spaceXl,
            ),
            action!,
          ],
        ],
      ),
    );
  }
}
