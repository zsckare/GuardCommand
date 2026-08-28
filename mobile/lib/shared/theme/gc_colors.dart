import 'package:flutter/material.dart';

/// Central color palette for GuardCommand Mobile.
///
/// These values mirror the neutral Untitled UI / Tailwind-style palette used
/// by the GuardCommand web panel. The goal is for web and mobile to feel like
/// the same product.
///
/// Keeping colors here also prevents screens from hardcoding hexadecimal
/// values all over the project.
abstract final class GcColors {
  // Backgrounds / surfaces.
  static const backgroundPrimary = Color(0xFFFFFFFF);
  static const backgroundSecondary = Color(0xFFFAFAFA);
  static const backgroundTertiary = Color(0xFFF5F5F5);

  // Text.
  static const textPrimary = Color(0xFF181D27);
  static const textSecondary = Color(0xFF535862);
  static const textTertiary = Color(0xFF717680);
  static const textPlaceholder = Color(0xFFA4A7AE);
  static const textOnDark = Color(0xFFFFFFFF);

  // Borders.
  static const borderPrimary = Color(0xFFE9EAEB);
  static const borderSecondary = Color(0xFFD5D7DA);
  static const borderStrong = Color(0xFFA4A7AE);

  // Brand / neutral primary action.
  //
  // GuardCommand currently uses a neutral dark identity in the web panel,
  // rather than a strong blue/purple brand color.
  static const brandPrimary = Color(0xFF181D27);
  static const brandPrimaryHover = Color(0xFF252B37);
  static const brandSoft = Color(0xFFF5F5F5);

  // Semantic states.
  static const successPrimary = Color(0xFF079455);
  static const successSoft = Color(0xFFECFDF3);

  static const warningPrimary = Color(0xFFDC6803);
  static const warningSoft = Color(0xFFFFFAEB);

  static const errorPrimary = Color(0xFFD92D20);
  static const errorSoft = Color(0xFFFEF3F2);

  // Disabled.
  static const disabledBackground = Color(0xFFF5F5F5);
  static const disabledForeground = Color(0xFFA4A7AE);
}
