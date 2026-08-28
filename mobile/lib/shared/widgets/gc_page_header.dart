import 'package:flutter/material.dart';

import '../theme/gc_colors.dart';
import '../theme/gc_tokens.dart';

/// Shared title/subtitle header for top-level mobile pages.
class GcPageHeader extends StatelessWidget {
  const GcPageHeader({
    required this.title,
    required this.subtitle,
    this.trailing,
    super.key,
  });

  final String title;
  final String subtitle;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment:
                CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: Theme.of(context)
                    .textTheme
                    .headlineSmall,
              ),
              const SizedBox(
                height: GcTokens.spaceXs,
              ),
              Text(
                subtitle,
                style: Theme.of(context)
                    .textTheme
                    .bodyMedium
                    ?.copyWith(
                      color:
                          GcColors.textTertiary,
                    ),
              ),
            ],
          ),
        ),
        if (trailing != null) ...[
          const SizedBox(
            width: GcTokens.spaceMd,
          ),
          trailing!,
        ],
      ],
    );
  }
}
