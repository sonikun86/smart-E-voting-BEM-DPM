import 'package:flutter/material.dart';
import '../../models/candidate.dart';
import '../../services/voting_service.dart';
import '../widgets/candidate_card.dart';
import '../widgets/custom_button.dart';
import '../widgets/status_badge.dart';
import 'candidate_detail_sheet.dart';
import 'confirmation_screen.dart';

class VotingScreen extends StatefulWidget {
  const VotingScreen({super.key});

  @override
  State<VotingScreen> createState() => _VotingScreenState();
}

class _VotingScreenState extends State<VotingScreen>
    with SingleTickerProviderStateMixin {
  late TabController _tabController;
  final VotingService _votingService = VotingService();

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 2, vsync: this);
    _votingService.addListener(_onServiceUpdate);
  }

  void _onServiceUpdate() {
    if (mounted) setState(() {});
  }

  @override
  void dispose() {
    _votingService.removeListener(_onServiceUpdate);
    _tabController.dispose();
    super.dispose();
  }

  void _confirmLogout() {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Batalkan Sesi Voting?'),
        content: const Text(
          'Pilihan Anda belum dikirim. Jika Anda keluar sekarang, Anda harus login kembali.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Batal'),
          ),
          ElevatedButton(
            onPressed: () {
              Navigator.pop(ctx);
              _votingService.logout();
              Navigator.pop(context);
            },
            style: ElevatedButton.styleFrom(backgroundColor: Colors.red),
            child: const Text('Keluar', style: TextStyle(color: Colors.white)),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final voter = _votingService.currentVoter;

    if (voter == null) {
      return Scaffold(
        body: Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              const Text('Sesi tidak valid.'),
              ElevatedButton(
                onPressed: () => Navigator.pop(context),
                child: const Text('Kembali ke Login'),
              ),
            ],
          ),
        ),
      );
    }

    final selectedBem = _votingService.selectedBemCandidate;
    final selectedDpm = _votingService.selectedDpmCandidate;
    final canProceed = _votingService.canProceedToConfirmation;

    return Scaffold(
      backgroundColor: Colors.grey.shade100,
      appBar: AppBar(
        title: const Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Surat Suara Digital',
              style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
            ),
            Text(
              'Pilih 1 Paslon BEM & 1 Kandidat DPM',
              style: TextStyle(fontSize: 11),
            ),
          ],
        ),
        actions: [
          IconButton(
            tooltip: 'Keluar / Ganti Akun',
            icon: const Icon(Icons.logout),
            onPressed: _confirmLogout,
          ),
        ],
        bottom: TabBar(
          controller: _tabController,
          indicatorWeight: 3,
          tabs: [
            Tab(
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Text('Presma BEM'),
                  const SizedBox(width: 6),
                  if (selectedBem != null)
                    const Icon(Icons.check_circle, size: 16, color: Colors.green)
                  else
                    const Icon(Icons.radio_button_unchecked, size: 16),
                ],
              ),
            ),
            Tab(
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Text('Anggota DPM'),
                  const SizedBox(width: 6),
                  if (selectedDpm != null)
                    const Icon(Icons.check_circle, size: 16, color: Colors.green)
                  else
                    const Icon(Icons.radio_button_unchecked, size: 16),
                ],
              ),
            ),
          ],
        ),
      ),
      body: Column(
        children: [
          // Voter Info Strip
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
            color: Colors.white,
            child: Row(
              children: [
                CircleAvatar(
                  radius: 18,
                  backgroundColor: theme.colorScheme.primary.withOpacity(0.12),
                  child: Icon(Icons.person,
                      size: 20, color: theme.colorScheme.primary),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        voter.name,
                        style: const TextStyle(
                          fontWeight: FontWeight.bold,
                          fontSize: 13,
                        ),
                      ),
                      Text(
                        'NIM: ${voter.nim} • ${voter.studyProgram}',
                        style: TextStyle(
                          fontSize: 11,
                          color: Colors.grey.shade600,
                        ),
                      ),
                    ],
                  ),
                ),
                const StatusBadge(
                  label: 'Hak Suara Aktif',
                  isSuccess: true,
                  icon: Icons.verified_user,
                ),
              ],
            ),
          ),
          const Divider(height: 1),

          // Tab Content (List of Candidates)
          Expanded(
            child: TabBarView(
              controller: _tabController,
              children: [
                // BEM Candidates Tab
                _buildCandidateList(
                  candidates: _votingService.bemCandidates,
                  selectedCandidate: selectedBem,
                  emptyMessage: 'Tidak ada kandidat BEM',
                ),

                // DPM Candidates Tab
                _buildCandidateList(
                  candidates: _votingService.dpmCandidates,
                  selectedCandidate: selectedDpm,
                  emptyMessage: 'Tidak ada kandidat DPM',
                ),
              ],
            ),
          ),

          // Bottom Bar Status & Proceed Action
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: Colors.white,
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.08),
                  blurRadius: 10,
                  offset: const Offset(0, -4),
                ),
              ],
            ),
            child: SafeArea(
              top: false,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  // Checklist Summary
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceAround,
                    children: [
                      _buildCheckItem(
                        label: '1. Paslon BEM',
                        value: selectedBem != null
                            ? 'No. ${selectedBem.ballotNumber} (${selectedBem.leaderName})'
                            : 'Belum dipilih',
                        isDone: selectedBem != null,
                      ),
                      const SizedBox(width: 8),
                      _buildCheckItem(
                        label: '2. Calon DPM',
                        value: selectedDpm != null
                            ? 'No. ${selectedDpm.ballotNumber} (${selectedDpm.leaderName})'
                            : 'Belum dipilih',
                        isDone: selectedDpm != null,
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),

                  // Proceed to Confirmation Screen Button
                  CustomButton(
                    text: canProceed
                        ? 'Lanjut ke Konfirmasi Suara'
                        : 'Pilih Kedua Kategori untuk Lanjut',
                    icon: Icons.arrow_forward,
                    onPressed: canProceed
                        ? () {
                            Navigator.push(
                              context,
                              MaterialPageRoute(
                                builder: (context) =>
                                    const ConfirmationScreen(),
                              ),
                            );
                          }
                        : null,
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildCheckItem({
    required String label,
    required String value,
    required bool isDone,
  }) {
    return Expanded(
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
        decoration: BoxDecoration(
          color: isDone ? Colors.green.shade50 : Colors.grey.shade50,
          borderRadius: BorderRadius.circular(8),
          border: Border.all(
            color: isDone ? Colors.green.shade200 : Colors.grey.shade300,
          ),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Icon(
                  isDone ? Icons.check_circle : Icons.radio_button_unchecked,
                  size: 14,
                  color: isDone ? Colors.green.shade700 : Colors.grey.shade500,
                ),
                const SizedBox(width: 4),
                Text(
                  label,
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.bold,
                    color:
                        isDone ? Colors.green.shade800 : Colors.grey.shade700,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 2),
            Text(
              value,
              style: TextStyle(
                fontSize: 11,
                color: isDone ? Colors.green.shade900 : Colors.grey.shade600,
              ),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildCandidateList({
    required List<Candidate> candidates,
    required Candidate? selectedCandidate,
    required String emptyMessage,
  }) {
    if (candidates.isEmpty) {
      return Center(child: Text(emptyMessage));
    }

    return ListView.builder(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
      itemCount: candidates.length,
      itemBuilder: (context, index) {
        final candidate = candidates[index];
        final isSelected = selectedCandidate?.id == candidate.id;

        return CandidateCard(
          candidate: candidate,
          isSelected: isSelected,
          onSelect: () {
            _votingService.selectCandidate(candidate);
          },
          onViewDetails: () {
            CandidateDetailSheet.show(
              context,
              candidate: candidate,
              isSelected: isSelected,
              onSelect: () {
                _votingService.selectCandidate(candidate);
              },
            );
          },
        );
      },
    );
  }
}
