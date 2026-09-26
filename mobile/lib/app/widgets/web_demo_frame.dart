import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';

/// Keeps the browser demo visually equivalent to the mobile application.
///
/// GuardCommand Web is intentionally a demo target, not a desktop UI. On wide
/// browser windows the application is centered inside a phone-sized viewport.
/// Native iOS/Android builds and narrow browser windows are left untouched.
class WebDemoFrame extends StatelessWidget {
  const WebDemoFrame({required this.child, super.key});

  final Widget child;

  static const double maxPhoneWidth = 430;

  @override
  Widget build(BuildContext context) {
    if (!kIsWeb) {
      return child;
    }

    return LayoutBuilder(
      builder: (context, constraints) {
        if (constraints.maxWidth <= maxPhoneWidth) {
          return child;
        }

        return ColoredBox(
          color: const Color(0xFFF1F3F5),
          child: Center(
            child: SizedBox(
              width: maxPhoneWidth,
              height: constraints.maxHeight,
              child: DecoratedBox(
                decoration: const BoxDecoration(
                  color: Colors.white,
                  boxShadow: [
                    BoxShadow(
                      blurRadius: 24,
                      spreadRadius: 2,
                      color: Color(0x22000000),
                    ),
                  ],
                ),
                child: child,
              ),
            ),
          ),
        );
      },
    );
  }
}
