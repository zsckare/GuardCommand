import 'package:flutter/material.dart';

import '../theme/gc_colors.dart';
import '../theme/gc_tokens.dart';

/// Visual variants supported by GuardCommand buttons.
enum GcButtonVariant {
  primary,
  secondary,
}

/// Reusable GuardCommand button.
///
/// Using one button component means every feature gets the same height,
/// typography, radius, loading behavior, and disabled treatment.
class GcButton extends StatelessWidget {
  const GcButton({
    required this.label,
    required this.onPressed,
    this.icon,
    this.variant = GcButtonVariant.primary,
    this.isLoading = false,
    this.expand = true,
    super.key,
  });

  final String label;
  final VoidCallback? onPressed;
  final IconData? icon;
  final GcButtonVariant variant;
  final bool isLoading;
  final bool expand;

  @override
  Widget build(BuildContext context) {
    final isPrimary =
        variant == GcButtonVariant.primary;

    final button = SizedBox(
      height: 44,
      child: isPrimary
          ? FilledButton(
              onPressed:
                  isLoading ? null : onPressed,
              style: FilledButton.styleFrom(
                backgroundColor:
                    GcColors.brandPrimary,
                foregroundColor:
                    GcColors.textOnDark,
                disabledBackgroundColor:
                    GcColors.disabledBackground,
                disabledForegroundColor:
                    GcColors.disabledForeground,
                elevation: 1,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(
                    GcTokens.radiusLg,
                  ),
                ),
                padding: const EdgeInsets.symmetric(
                  horizontal: GcTokens.spaceLg,
                ),
              ),
              child: _ButtonContent(
                label: label,
                icon: icon,
                isLoading: isLoading,
              ),
            )
          : OutlinedButton(
              onPressed:
                  isLoading ? null : onPressed,
              style: OutlinedButton.styleFrom(
                foregroundColor:
                    GcColors.textSecondary,
                side: const BorderSide(
                  color: GcColors.borderSecondary,
                ),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(
                    GcTokens.radiusLg,
                  ),
                ),
                padding: const EdgeInsets.symmetric(
                  horizontal: GcTokens.spaceLg,
                ),
              ),
              child: _ButtonContent(
                label: label,
                icon: icon,
                isLoading: isLoading,
              ),
            ),
    );

    if (!expand) {
      return button;
    }

    return SizedBox(
      width: double.infinity,
      child: button,
    );
  }
}

class _ButtonContent extends StatelessWidget {
  const _ButtonContent({
    required this.label,
    required this.icon,
    required this.isLoading,
  });

  final String label;
  final IconData? icon;
  final bool isLoading;

  @override
  Widget build(BuildContext context) {
    if (isLoading) {
      return const SizedBox.square(
        dimension: 18,
        child: CircularProgressIndicator(
          strokeWidth: 2,
        ),
      );
    }

    if (icon == null) {
      return Text(
        label,
        style: const TextStyle(
          fontSize: 14,
          fontWeight: FontWeight.w600,
        ),
      );
    }

    return Row(
      mainAxisSize: MainAxisSize.min,
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        Icon(icon, size: 18),
        const SizedBox(width: GcTokens.spaceSm),
        Text(
          label,
          style: const TextStyle(
            fontSize: 14,
            fontWeight: FontWeight.w600,
          ),
        ),
      ],
    );
  }
}
