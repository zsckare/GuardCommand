import 'package:flutter/material.dart';

import '../theme/gc_colors.dart';
import '../theme/gc_tokens.dart';

/// Standard GuardCommand card.
///
/// This replaces Flutter's default Card appearance with the same visual
/// language used by the web panel: white surface, subtle border, 12px radius,
/// and a very light shadow.
class GcCard extends StatelessWidget {
  const GcCard({
    required this.child,
    this.padding = const EdgeInsets.all(GcTokens.spaceLg),
    this.onTap,
    super.key,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final content = Container(
      width: double.infinity,
      padding: padding,
      decoration: BoxDecoration(
        color: GcColors.backgroundPrimary,
        borderRadius: BorderRadius.circular(
          GcTokens.radiusXl,
        ),
        border: Border.all(
          color: GcColors.borderPrimary,
        ),
        boxShadow: const [
          BoxShadow(
            color: Color(0x0D000000),
            blurRadius: 2,
            offset: Offset(0, 1),
          ),
        ],
      ),
      child: child,
    );

    if (onTap == null) {
      return content;
    }

    // Material + InkWell gives us the native Flutter ripple/pressed feedback.
    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(
          GcTokens.radiusXl,
        ),
        child: content,
      ),
    );
  }
}
