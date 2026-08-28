import 'package:flutter/material.dart';

import '../../shared/theme/gc_colors.dart';
import '../../shared/theme/gc_tokens.dart';

/// Central GuardCommand visual configuration.
///
/// The values here intentionally mirror the web panel:
/// - neutral gray palette
/// - white cards
/// - gray-50 page background
/// - 8px controls
/// - 12px cards
/// - subtle borders/shadows
class AppTheme {
  const AppTheme._();

  static ThemeData get light {
    const colorScheme = ColorScheme.light(
      primary: GcColors.brandPrimary,
      onPrimary: GcColors.textOnDark,
      surface: GcColors.backgroundPrimary,
      onSurface: GcColors.textPrimary,
      error: GcColors.errorPrimary,
    );

    final base = ThemeData(
      useMaterial3: true,
      colorScheme: colorScheme,
      scaffoldBackgroundColor:
          GcColors.backgroundSecondary,
    );

    return base.copyWith(
      textTheme: base.textTheme.copyWith(
        headlineSmall:
            base.textTheme.headlineSmall?.copyWith(
          color: GcColors.textPrimary,
          fontSize: 24,
          height: 1.3,
          fontWeight: FontWeight.w600,
        ),
        titleLarge:
            base.textTheme.titleLarge?.copyWith(
          color: GcColors.textPrimary,
          fontSize: 18,
          fontWeight: FontWeight.w600,
        ),
        titleMedium:
            base.textTheme.titleMedium?.copyWith(
          color: GcColors.textPrimary,
          fontSize: 16,
          fontWeight: FontWeight.w600,
        ),
        bodyLarge:
            base.textTheme.bodyLarge?.copyWith(
          color: GcColors.textPrimary,
          fontSize: 16,
          height: 1.5,
        ),
        bodyMedium:
            base.textTheme.bodyMedium?.copyWith(
          color: GcColors.textSecondary,
          fontSize: 14,
          height: 1.45,
        ),
        labelLarge:
            base.textTheme.labelLarge?.copyWith(
          fontSize: 14,
          fontWeight: FontWeight.w600,
        ),
      ),

      // Matches the web panel's h-11, rounded-lg, border-gray-300 inputs.
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: GcColors.backgroundPrimary,
        isDense: true,
        hintStyle: const TextStyle(
          color: GcColors.textPlaceholder,
          fontSize: 14,
        ),
        labelStyle: const TextStyle(
          color: GcColors.textSecondary,
        ),
        contentPadding: const EdgeInsets.symmetric(
          horizontal: GcTokens.spaceMd,
          vertical: 13,
        ),
        border: _inputBorder(
          GcColors.borderSecondary,
        ),
        enabledBorder: _inputBorder(
          GcColors.borderSecondary,
        ),
        focusedBorder: _inputBorder(
          GcColors.borderStrong,
          width: 1.5,
        ),
        errorBorder: _inputBorder(
          GcColors.errorPrimary,
        ),
        focusedErrorBorder: _inputBorder(
          GcColors.errorPrimary,
          width: 1.5,
        ),
      ),

      dividerTheme: const DividerThemeData(
        color: GcColors.borderPrimary,
        thickness: 1,
        space: 1,
      ),

      navigationBarTheme:
          const NavigationBarThemeData(
        backgroundColor:
            GcColors.backgroundPrimary,
        indicatorColor:
            GcColors.backgroundTertiary,
        elevation: 0,
        height: 68,
        labelTextStyle:
            WidgetStatePropertyAll(
          TextStyle(
            fontSize: 12,
            fontWeight: FontWeight.w500,
            color: GcColors.textSecondary,
          ),
        ),
        iconTheme: WidgetStatePropertyAll(
          IconThemeData(
            color: GcColors.textTertiary,
            size: 22,
          ),
        ),
      ),
    );
  }

  static OutlineInputBorder _inputBorder(
    Color color, {
    double width = 1,
  }) {
    return OutlineInputBorder(
      borderRadius: BorderRadius.circular(
        GcTokens.radiusLg,
      ),
      borderSide: BorderSide(
        color: color,
        width: width,
      ),
    );
  }
}
