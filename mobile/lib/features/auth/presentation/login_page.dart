import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_button.dart';
import '../state/auth_controller.dart';

/// Employee login screen.
///
/// The layout follows the same GuardCommand identity used by the web panel:
/// compact GC mark, neutral colors, clear form hierarchy, subtle borders,
/// and a dark primary action.
class LoginPage extends StatefulWidget {
  const LoginPage({
    required this.authController,
    super.key,
  });

  final AuthController authController;

  @override
  State<LoginPage> createState() =>
      _LoginPageState();
}

class _LoginPageState extends State<LoginPage> {
  final _formKey = GlobalKey<FormState>();

  final _tenantCodeController =
      TextEditingController();
  final _employeeNumberController =
      TextEditingController();
  final _passwordController =
      TextEditingController();

  bool _obscurePassword = true;

  @override
  void initState() {
    super.initState();

    /*
     * AuthController.initialize() runs before LoginPage is shown, so these
     * remembered values are already available synchronously here.
     */
    _tenantCodeController.text =
        widget.authController.rememberedTenantCode ??
        '';

    _employeeNumberController.text =
        widget.authController.rememberedEmployeeNumber ??
        '';
  }

  @override
  void dispose() {
    _tenantCodeController.dispose();
    _employeeNumberController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

  /// Validates the local form and then delegates authentication to the
  /// AuthController. The UI does not communicate with the API directly.
  Future<void> _submit() async {
    FocusScope.of(context).unfocus();

    if (!_formKey.currentState!.validate()) {
      return;
    }

    await widget.authController.login(
      tenantCode: _tenantCodeController.text,
      employeeNumber:
          _employeeNumberController.text,
      password: _passwordController.text,
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor:
          GcColors.backgroundPrimary,
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(
              GcTokens.space2xl,
            ),
            child: ConstrainedBox(
              constraints:
                  const BoxConstraints(maxWidth: 420),
              child: Form(
                key: _formKey,
                onChanged:
                    widget.authController.clearError,
                child: Column(
                  crossAxisAlignment:
                      CrossAxisAlignment.stretch,
                  children: [
                    const _BrandHeader(),
                    const SizedBox(height: 36),
                    _FieldLabel(
                      text: 'Tenant code',
                    ),
                    const SizedBox(
                      height: GcTokens.spaceSm,
                    ),
                    TextFormField(
                      controller:
                          _tenantCodeController,
                      textCapitalization:
                          TextCapitalization
                              .characters,
                      autocorrect: false,
                      decoration:
                          const InputDecoration(
                        hintText: 'GUARDCO',
                      ),
                      validator: (value) {
                        if (value == null ||
                            value.trim().isEmpty) {
                          return 'Tenant code is required.';
                        }

                        return null;
                      },
                    ),
                    const SizedBox(
                      height: GcTokens.spaceXl,
                    ),
                    _FieldLabel(
                      text: 'Employee number',
                    ),
                    const SizedBox(
                      height: GcTokens.spaceSm,
                    ),
                    TextFormField(
                      controller:
                          _employeeNumberController,
                      autocorrect: false,
                      decoration:
                          const InputDecoration(
                        hintText: '1048',
                      ),
                      validator: (value) {
                        if (value == null ||
                            value.trim().isEmpty) {
                          return 'Employee number is required.';
                        }

                        return null;
                      },
                    ),
                    const SizedBox(
                      height: GcTokens.spaceXl,
                    ),
                    _FieldLabel(text: 'Password'),
                    const SizedBox(
                      height: GcTokens.spaceSm,
                    ),
                    TextFormField(
                      controller:
                          _passwordController,
                      obscureText: _obscurePassword,
                      enableSuggestions: false,
                      autocorrect: false,
                      textInputAction:
                          TextInputAction.done,
                      onFieldSubmitted: (_) =>
                          _submit(),
                      decoration: InputDecoration(
                        hintText:
                            'Enter your password',
                        suffixIcon: IconButton(
                          onPressed: () {
                            setState(() {
                              _obscurePassword =
                                  !_obscurePassword;
                            });
                          },
                          icon: Icon(
                            _obscurePassword
                                ? Icons
                                    .visibility_outlined
                                : Icons
                                    .visibility_off_outlined,
                            size: 20,
                            color:
                                GcColors.textTertiary,
                          ),
                        ),
                      ),
                      validator: (value) {
                        if (value == null ||
                            value.isEmpty) {
                          return 'Password is required.';
                        }

                        return null;
                      },
                    ),
                    const SizedBox(
                      height: GcTokens.spaceXl,
                    ),

                    // Only this small section rebuilds when login status/error
                    // changes instead of recreating the entire page manually.
                    ListenableBuilder(
                      listenable:
                          widget.authController,
                      builder: (context, _) {
                        final error = widget
                            .authController
                            .errorMessage;

                        return Column(
                          crossAxisAlignment:
                              CrossAxisAlignment
                                  .stretch,
                          children: [
                            if (error != null) ...[
                              _ErrorMessage(
                                message: error,
                              ),
                              const SizedBox(
                                height:
                                    GcTokens.spaceLg,
                              ),
                            ],
                            GcButton(
                              label: 'Sign in',
                              onPressed: _submit,
                              isLoading: widget
                                  .authController
                                  .isSubmitting,
                            ),
                          ],
                        );
                      },
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _BrandHeader extends StatelessWidget {
  const _BrandHeader();

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        // Same compact "GC" brand mark used by the web sidebar.
        Container(
          width: 40,
          height: 40,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: GcColors.brandPrimary,
            borderRadius: BorderRadius.circular(
              GcTokens.radiusLg,
            ),
          ),
          child: const Text(
            'GC',
            style: TextStyle(
              color: GcColors.textOnDark,
              fontSize: 14,
              fontWeight: FontWeight.w700,
            ),
          ),
        ),
        const SizedBox(
          height: GcTokens.spaceXl,
        ),
        Text(
          'Welcome back',
          style: Theme.of(context)
              .textTheme
              .headlineSmall,
        ),
        const SizedBox(
          height: GcTokens.spaceSm,
        ),
        Text(
          'Sign in to GuardCommand to view your schedule and manage your shifts.',
          style: Theme.of(context)
              .textTheme
              .bodyMedium
              ?.copyWith(
                color: GcColors.textTertiary,
              ),
        ),
      ],
    );
  }
}

class _FieldLabel extends StatelessWidget {
  const _FieldLabel({
    required this.text,
  });

  final String text;

  @override
  Widget build(BuildContext context) {
    return Text(
      text,
      style: const TextStyle(
        color: GcColors.textSecondary,
        fontSize: 14,
        fontWeight: FontWeight.w500,
      ),
    );
  }
}

class _ErrorMessage extends StatelessWidget {
  const _ErrorMessage({
    required this.message,
  });

  final String message;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(
        GcTokens.spaceMd,
      ),
      decoration: BoxDecoration(
        color: GcColors.errorSoft,
        border: Border.all(
          color: const Color(0xFFFDA29B),
        ),
        borderRadius: BorderRadius.circular(
          GcTokens.radiusLg,
        ),
      ),
      child: Row(
        crossAxisAlignment:
            CrossAxisAlignment.start,
        children: [
          const Icon(
            Icons.error_outline,
            color: GcColors.errorPrimary,
            size: 20,
          ),
          const SizedBox(
            width: GcTokens.spaceSm,
          ),
          Expanded(
            child: Text(
              message,
              style: const TextStyle(
                color: GcColors.errorPrimary,
                fontSize: 14,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
