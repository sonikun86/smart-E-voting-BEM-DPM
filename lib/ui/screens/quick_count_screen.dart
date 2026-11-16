import 'package:flutter/material.dart';
import '../../services/voting_service.dart';
import '../widgets/stat_bar.dart';
import '../widgets/custom_button.dart';

class QuickCountScreen extends StatefulWidget {
  const QuickCountScreen({super.key});

  @override
  State<QuickCountScreen> createState() => _QuickCountScreenState();
}

class _QuickCountScreenState extends State<QuickCountScreen> {
  final VotingService _service = VotingService();

  @override
  void initState() {
    super.initState();
    _service.addListener(_onUpdate);
  }

  void _onUpdate() {
    if (mounted) setState(() {});
  }

  @override
  void dispose() {
    _service.removeListener(_onUpdate);
    super.dispose();
  }

  void _showResetDialog() {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Reset Data Demo?'),
        content: const Text(
          'Tindakan ini akan mengembalikan seluruh data DPT dan hasil suara ke kondisi awal demo.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Batal'),
          ),
          ElevatedButton(
            onPressed: () {
              _service.resetDemoState();
              Navigator.pop(ctx);
              ScaffoldMessenger.of(context).showSnackBar(
                const SnackBar(
                  content: Text('Data demo berhasil direset ke kondisi awal!'),
                  backgroundColor: Colors.green,
                ),
              );
            },
            style: ElevatedButton.styleFrom(backgroundColor: Colors.red),
            child: const Text('Reset Data', style: TextStyle(color: Colors.white)),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final bemList = _service.bemCandidates;
    final dpmList = _service.dpmCandidates;

    final totalBemVotes = bemList.fold<int>(0, (sum, c) => sum + c.voteCount);
    final totalDpmVotes = dpmList.fold<int>(0, (sum, c) => sum + c.voteCount);

    return Scaffold(
      backgroundColor: Colors.grey.shade100,
      appBar: AppBar(
        title: const Text(
          'Quick Count Real-Time',
          style: TextStyle(fontWeight: FontWeight.bold),
        ),
        actions: [
          IconButton(
            tooltip: 'Reset Data Demo',
            icon: const Icon(Icons.refresh),
            onPressed: _showResetDialog,
          ),
        ],
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 600),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                // Top Metrics Cards
                Row(
                  children: [
                    Expanded(
                      child: _buildMetricCard(
                        title: 'Total Suara Masuk',
                        value: '$totalBemVotes',
                        subtitle: 'Dari seluruh TPS',
                        icon: Icons.how_to_vote,
                        color: theme.colorScheme.primary,
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: _buildMetricCard(
                        title: 'Partisipasi DPT',
                        value:
                            '${_service.participationRate.toStringAsFixed(1)}%',
                        subtitle:
                            '${_service.totalVotesCast} / ${_service.totalRegisteredVoters} Pemilih',
                        icon: Icons.people_alt,
                        color: Colors.teal.shade700,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 20),

                // Section 1: Pemilihan Presma BEM
                _buildSectionHeader(
                  title: 'HASIL PEMILIHAN PRESMA BEM',
                  subtitle: 'Total Suara: $totalBemVotes suara',
                  icon: Icons.groups,
                  color: theme.colorScheme.primary,
                ),
                const SizedBox(height: 12),
                ...bemList.map((c) => StatBar(
                      label: c.displayName,
                      sublabel: c.faculty,
                      ballotNumber: c.ballotNumber,
                      votes: c.voteCount,
                      totalVotes: totalBemVotes,
                      barColor: c.ballotNumber == 1
                          ? Colors.indigo.shade600
                          : Colors.deepOrange.shade600,
                    )),

                const SizedBox(height: 20),

                // Section 2: Pemilihan Anggota DPM
                _buildSectionHeader(
                  title: 'HASIL PEMILIHAN LEGISLATIF DPM',
                  subtitle: 'Total Suara: $totalDpmVotes suara',
                  icon: Icons.account_balance,
                  color: Colors.teal.shade800,
                ),
                const SizedBox(height: 12),
                ...dpmList.map((c) => StatBar(
                      label: c.displayName,
                      sublabel: c.faculty,
                      ballotNumber: c.ballotNumber,
                      votes: c.voteCount,
                      totalVotes: totalDpmVotes,
                      barColor: c.ballotNumber == 1
                          ? Colors.teal.shade600
                          : (c.ballotNumber == 2
                              ? Colors.purple.shade600
                              : Colors.amber.shade800),
                    )),

                const SizedBox(height: 20),

                // Back Button
                CustomButton(
                  text: 'Tutup & Kembali ke Beranda',
                  icon: Icons.arrow_back,
                  isOutlined: true,
                  onPressed: () => Navigator.pop(context),
                ),
                const SizedBox(height: 16),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildMetricCard({
    required String title,
    required String value,
    required String subtitle,
    required IconData icon,
    required Color color,
  }) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: Colors.grey.shade200),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                title,
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w600,
                  color: Colors.grey.shade600,
                ),
              ),
              Icon(icon, size: 18, color: color),
            ],
          ),
          const SizedBox(height: 8),
          Text(
            value,
            style: TextStyle(
              fontSize: 22,
              fontWeight: FontWeight.bold,
              color: color,
            ),
          ),
          const SizedBox(height: 2),
          Text(
            subtitle,
            style: TextStyle(fontSize: 10, color: Colors.grey.shade500),
          ),
        ],
      ),
    );
  }

  Widget _buildSectionHeader({
    required String title,
    required String subtitle,
    required IconData icon,
    required Color color,
  }) {
    return Row(
      children: [
        Icon(icon, size: 20, color: color),
        const SizedBox(width: 8),
        Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              title,
              style: TextStyle(
                fontSize: 12,
                fontWeight: FontWeight.bold,
                letterSpacing: 0.6,
                color: color,
              ),
            ),
            Text(
              subtitle,
              style: TextStyle(fontSize: 11, color: Colors.grey.shade600),
            ),
          ],
        ),
      ],
    );
  }
}
