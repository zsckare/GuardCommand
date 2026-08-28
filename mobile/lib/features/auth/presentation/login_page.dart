import 'package:flutter/material.dart';

import '../state/auth_controller.dart';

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
  void dispose() {
    _tenantCodeController.dispose();
    _employeeNumberController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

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
    final theme = Theme.of(context);

    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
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
                    Container(
                      width: 56,
                      height: 56,
                      decoration: BoxDecoration(
                        color: const Color(0xFF111827),
                        borderRadius:
                            BorderRadius.circular(16),
                      ),
                      child: const Icon(
                        Icons.shield_outlined,
                        color: Colors.white,
                        size: 30,
                      ),
                    ),
                    const SizedBox(height: 24),
                    Text(
                      'GuardCommand',
                      style: theme.textTheme
                          .headlineMedium
                          ?.copyWith(
                            fontWeight:
                                FontWeight.w700,
                          ),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      'Sign in to view your schedule and manage your shifts.',
                      style: theme.textTheme.bodyLarge
                          ?.copyWith(
                            color: const Color(
                              0xFF6B7280,
                            ),
                          ),
                    ),
                    const SizedBox(height: 32),
                    _FieldLabel(
                      text: 'Tenant code',
                    ),
                    const SizedBox(height: 8),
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
                    const SizedBox(height: 20),
                    _FieldLabel(
                      text: 'Employee number',
                    ),
                    const SizedBox(height: 8),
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
                    const SizedBox(height: 20),
                    _FieldLabel(text: 'Password'),
                    const SizedBox(height: 8),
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
                    const SizedBox(height: 20),
                    ListenableBuilder(
                      listenable:
                          widget.authController,
                      builder: (context, _) {
                        final error = widget
                            .authController
                            .errorMessage;

                        if (error == null) {
                          return const SizedBox
                              .shrink();
                        }

                        return Container(
                          margin: const EdgeInsets.only(
                            bottom: 20,
                          ),
                          padding:
                              const EdgeInsets.all(14),
                          decoration: BoxDecoration(
                            color: const Color(
                              0xFFFEF2F2,
                            ),
                            border: Border.all(
                              color: const Color(
                                0xFFFECACA,
                              ),
                            ),
                            borderRadius:
                                BorderRadius.circular(
                              12,
                            ),
                          ),
                          child: Text(
                            error,
                            style: const TextStyle(
                              color: Color(
                                0xFFB91C1C,
                              ),
                            ),
                          ),
                        );
                      },
                    ),
                    ListenableBuilder(
                      listenable:
                          widget.authController,
                      builder: (context, _) {
                        return FilledButton(
                          onPressed: widget
                                  .authController
                                  .isSubmitting
                              ? null
                              : _submit,
                          style:
                              FilledButton.styleFrom(
                            minimumSize:
                                const Size.fromHeight(
                              52,
                            ),
                            backgroundColor:
                                const Color(
                              0xFF111827,
                            ),
                          ),
                          child: widget
                                  .authController
                                  .isSubmitting
                              ? const SizedBox(
                                  width: 22,
                                  height: 22,
                                  child:
                                      CircularProgressIndicator(
                                    strokeWidth: 2,
                                    color: Colors.white,
                                  ),
                                )
                              : const Text(
                                  'Sign in',
                                  style: TextStyle(
                                    fontWeight:
                                        FontWeight.w600,
                                  ),
                                ),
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

class _FieldLabel extends StatelessWidget {
  const _FieldLabel({
    required this.text,
  });

  final String text;

  @override
  Widget build(BuildContext context) {
    return Text(
      text,
      style: Theme.of(context)
          .textTheme
          .labelLarge
          ?.copyWith(
            fontWeight: FontWeight.w600,
          ),
    );
  }
}
