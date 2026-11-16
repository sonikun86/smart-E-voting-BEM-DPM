import 'package:flutter/material.dart';
import '../../services/voting_service.dart';
import '../widgets/custom_button.dart';
import '../widgets/custom_text_field.dart';
import 'voting_screen.dart';
import 'quick_count_screen.dart';

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formKey = GlobalKey<FormState>();
  final _nimController = TextEditingController();
  final _tokenController = TextEditingController();

  bool _isLoading = false;
  String? _errorMessage;

  @override
  void dispose() {
    _nimController.dispose();
    _tokenController.dispose();
    super.dispose();
  }

  void _quickFill(String nim, String token) {
    setState(() {
      _nimController.text = nim;
      _tokenController.text = token;
      _errorMessage = null;
    });
  }

  void _handleLogin() async {
    // 1. Form Validation Check
    if (!_formKey.currentState!.validate()) {
      return;
    }

    setState(() {
      _isLoading = true;
      _errorMessage = null;
    });

    // Simulate short network verification delay
    await Future.delayed(const Duration(milliseconds: 600));

    if (!mounted) return;

    final votingService = VotingService();
    final error = votingService.verifyAndLogin(
      _nimController.text,
      _tokenController.text,
    );

    setState(() {
      _isLoading = false;
      _errorMessage = error;
    });

    if (error == null && mounted) {
      // Navigate to Voting Screen
      Navigator.push(
        context,
        MaterialPageRoute(builder: (context) => const VotingScreen()),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Scaffold(
      backgroundColor: Colors.grey.shade100,
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 460),
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  // Logo & Header
                  Container(
                    width: 76,
                    height: 76,
                    decoration: BoxDecoration(
                      color: theme.colorScheme.primary,
                      shape: BoxShape.circle,
                      boxShadow: [
                        BoxShadow(
                          color: theme.colorScheme.primary.withOpacity(0.3),
                          blurRadius: 16,
                          offset: const Offset(0, 8),
                        ),
                      ],
                    ),
                    child: const Icon(
                      Icons.how_to_vote,
                      color: Colors.white,
                      size: 40,
                    ),
                  ),
                  const SizedBox(height: 16),
                  const Text(
                    'PEMIRA KAMPUS 2026',
                    style: TextStyle(
                      fontSize: 22,
                      fontWeight: FontWeight.bold,
                      letterSpacing: 0.5,
                      color: Colors.black87,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    'Smart E-Voting Pemilihan BEM & DPM',
                    style: TextStyle(
                      fontSize: 14,
                      color: Colors.grey.shade600,
                    ),
                  ),
                  const SizedBox(height: 28),

                  // Login Form Card
                  Card(
                    elevation: 3,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(20),
                    ),
                    color: Colors.white,
                    child: Padding(
                      padding: const EdgeInsets.all(24),
                      child: Form(
                        key: _formKey,
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            const Text(
                              'Autentikasi Pemilih',
                              style: TextStyle(
                                fontSize: 18,
                                fontWeight: FontWeight.bold,
                                color: Colors.black87,
                              ),
                            ),
                            const SizedBox(height: 4),
                            Text(
                              'Masukkan NIM dan Token Pemilih yang diberikan oleh Panitia KPUM.',
                              style: TextStyle(
                                fontSize: 12,
                                color: Colors.grey.shade600,
                              ),
                            ),
                            const SizedBox(height: 20),

                            // Error Box if any
                            if (_errorMessage != null) ...[
                              Container(
                                padding: const EdgeInsets.all(12),
                                decoration: BoxDecoration(
                                  color: Colors.red.shade50,
                                  borderRadius: BorderRadius.circular(10),
                                  border: Border.all(color: Colors.red.shade200),
                                ),
                                child: Row(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Icon(Icons.error_outline,
                                        color: Colors.red.shade700, size: 20),
                                    const SizedBox(width: 8),
                                    Expanded(
                                      child: Text(
                                        _errorMessage!,
                                        style: TextStyle(
                                          color: Colors.red.shade800,
                                          fontSize: 12,
                                          height: 1.3,
                                        ),
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(height: 16),
                            ],

                            // NIM Input Field with Validation
                            CustomTextField(
                              controller: _nimController,
                              label: 'Nomor Induk Mahasiswa (NIM)',
                              hint: 'Contoh: 220101001',
                              prefixIcon: Icons.badge_outlined,
                              keyboardType: TextInputType.number,
                              maxLength: 12,
                              validator: (val) {
                                if (val == null || val.trim().isEmpty) {
                                  return 'NIM wajib diisi!';
                                }
                                final clean = val.trim();
                                if (!RegExp(r'^[0-9]+$').hasMatch(clean)) {
                                  return 'NIM harus berupa angka saja!';
                                }
                                if (clean.length < 8 || clean.length > 12) {
                                  return 'NIM harus antara 8 - 12 digit!';
                                }
                                return null;
                              },
                            ),
                            const SizedBox(height: 16),

                            // Token Input Field with Validation
                            CustomTextField(
                              controller: _tokenController,
                              label: 'Token / Kode Akses Pemilih',
                              hint: 'Contoh: VOTE99',
                              prefixIcon: Icons.lock_outline,
                              obscureText: false,
                              maxLength: 10,
                              validator: (val) {
                                if (val == null || val.trim().isEmpty) {
                                  return 'Token akses wajib diisi!';
                                }
                                if (val.trim().length < 6) {
                                  return 'Token minimal 6 karakter!';
                                }
                                return null;
                              },
                            ),
                            const SizedBox(height: 24),

                            // Submit Button
                            CustomButton(
                              text: 'Masuk & Beri Suara',
                              icon: Icons.login,
                              isLoading: _isLoading,
                              onPressed: _handleLogin,
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),

                  const SizedBox(height: 20),

                  // Quick-Fill Demo Chips for Testing
                  Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: Colors.grey.shade300),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Icon(Icons.science_outlined,
                                size: 16, color: theme.colorScheme.primary),
                            const SizedBox(width: 6),
                            const Text(
                              'Akun Dummy Uji Coba (Pilih Cepat):',
                              style: TextStyle(
                                fontSize: 12,
                                fontWeight: FontWeight.bold,
                                color: Colors.black87,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 8),
                        Wrap(
                          spacing: 8,
                          runSpacing: 6,
                          children: [
                            ActionChip(
                              avatar: const Icon(Icons.person, size: 14),
                              label: const Text('Mhs 1: 220101001 (Belum Vote)',
                                  style: TextStyle(fontSize: 11)),
                              onPressed: () => _quickFill('220101001', 'VOTE99'),
                            ),
                            ActionChip(
                              avatar: const Icon(Icons.person, size: 14),
                              label: const Text('Mhs 2: 220101002 (Belum Vote)',
                                  style: TextStyle(fontSize: 11)),
                              onPressed: () => _quickFill('220101002', 'VOTE88'),
                            ),
                            ActionChip(
                              avatar: const Icon(Icons.block,
                                  size: 14, color: Colors.red),
                              label: const Text('Mhs 3: 220101003 (Sudah Vote)',
                                  style: TextStyle(fontSize: 11, color: Colors.red)),
                              onPressed: () => _quickFill('220101003', 'VOTE77'),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),

                  const SizedBox(height: 16),

                  // Public Quick Count Link
                  TextButton.icon(
                    onPressed: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => const QuickCountScreen(),
                        ),
                      );
                    },
                    icon: const Icon(Icons.bar_chart, size: 18),
                    label: const Text(
                      'Lihat Quick Count Hasil Sementara (Publik)',
                      style: TextStyle(fontWeight: FontWeight.w600),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
