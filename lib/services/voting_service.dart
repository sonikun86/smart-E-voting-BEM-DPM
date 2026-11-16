import 'dart:math';
import 'package:flutter/foundation.dart';
import '../models/candidate.dart';
import '../models/voter.dart';
import '../models/vote_receipt.dart';

class VotingService extends ChangeNotifier {
  // Singleton pattern for accessible shared state
  static final VotingService _instance = VotingService._internal();
  factory VotingService() => _instance;
  VotingService._internal() {
    _initInitialData();
  }

  // --- State Variables ---
  Voter? _currentVoter;
  Candidate? _selectedBemCandidate;
  Candidate? _selectedDpmCandidate;
  VoteReceipt? _lastReceipt;

  final List<Voter> _voters = [];
  final List<Candidate> _candidates = [];
  final List<VoteReceipt> _allReceipts = [];

  // --- Getters ---
  Voter? get currentVoter => _currentVoter;
  Candidate? get selectedBemCandidate => _selectedBemCandidate;
  Candidate? get selectedDpmCandidate => _selectedDpmCandidate;
  VoteReceipt? get lastReceipt => _lastReceipt;
  List<Voter> get voters => List.unmodifiable(_voters);
  List<Candidate> get candidates => List.unmodifiable(_candidates);

  List<Candidate> get bemCandidates =>
      _candidates.where((c) => c.category == CandidateCategory.bem).toList();

  List<Candidate> get dpmCandidates =>
      _candidates.where((c) => c.category == CandidateCategory.dpm).toList();

  bool get canProceedToConfirmation =>
      _selectedBemCandidate != null && _selectedDpmCandidate != null;

  int get totalRegisteredVoters => _voters.length;
  int get totalVotesCast => _voters.where((v) => v.hasVoted).length;

  double get participationRate => totalRegisteredVoters > 0
      ? (totalVotesCast / totalRegisteredVoters) * 100
      : 0.0;

  // --- Initial Dummy Data ---
  void _initInitialData() {
    _voters.clear();
    _candidates.clear();
    _allReceipts.clear();
    _currentVoter = null;
    _selectedBemCandidate = null;
    _selectedDpmCandidate = null;
    _lastReceipt = null;

    // Dummy DPT (Daftar Pemilih Tetap) Mahasiswa
    _voters.addAll([
      Voter(
        nim: '220101001',
        name: 'Ahmad Laksana Pratama',
        studyProgram: 'Teknik Informatika',
        faculty: 'Fakultas Ilmu Komputer',
        token: 'VOTE99',
        hasVoted: false,
      ),
      Voter(
        nim: '220101002',
        name: 'Siti Nurhaliza',
        studyProgram: 'Sistem Informasi',
        faculty: 'Fakultas Ilmu Komputer',
        token: 'VOTE88',
        hasVoted: false,
      ),
      Voter(
        nim: '220101003',
        name: 'Budi Santoso',
        studyProgram: 'Teknik Elektro',
        faculty: 'Fakultas Teknik',
        token: 'VOTE77',
        hasVoted: true, // Sudah memilih untuk demo validasi
        votedAt: DateTime.now().subtract(const Duration(hours: 2)),
        receiptCode: 'RCPT-2026-DPMBEM-7A9B1C',
      ),
      Voter(
        nim: '220101004',
        name: 'Dewi Lestari',
        studyProgram: 'Manajemen Bisnis',
        faculty: 'Fakultas Ekonomi & Bisnis',
        token: 'VOTE66',
        hasVoted: false,
      ),
      Voter(
        nim: '220101005',
        name: 'Rian Hidayat',
        studyProgram: 'Ilmu Komunikasi',
        faculty: 'Fakultas Ilmu Sosial & Politik',
        token: 'VOTE55',
        hasVoted: false,
      ),
    ]);

    // Dummy Kandidat BEM (Badan Eksekutif Mahasiswa)
    _candidates.addAll([
      Candidate(
        id: 'BEM-01',
        ballotNumber: 1,
        category: CandidateCategory.bem,
        leaderName: 'Farhan Maulana',
        viceLeaderName: 'Nadia Az-Zahra',
        faculty: 'Fasilkom & FEB',
        slogan: 'Kolaborasi Progresif, Mahasiswa Berdaya',
        vision:
            'Mewujudkan BEM Universitas yang inklusif, adaptif terhadap teknologi digital, dan menjadi katalisator pergerakan mahasiswa yang solutif.',
        missions: [
          'Digitalisasi seluruh layanan birokrasi dan advokasi kemahasiswaan.',
          'Mengembangkan ekosistem riset, karier, dan kewirausahaan mahasiswa.',
          'Memperkuat transparansi anggaran dan akuntabilitas kepengurusan BEM.',
        ],
        workPrograms: [
          'Portal Satu Data Mahasiswa (SI-Mawa Pintar)',
          'Inkubator Startup & Karier Kampus',
          'Forum Dialog Rektorat & Mahasiswa Terbuka',
        ],
        voteCount: 142,
      ),
      Candidate(
        id: 'BEM-02',
        ballotNumber: 2,
        category: CandidateCategory.bem,
        leaderName: 'Dimas Satria',
        viceLeaderName: 'Audrey Clarissa',
        faculty: 'Fakultas Teknik & FISIP',
        slogan: 'Karya Nyata, Aksi Nyata untuk Almamater',
        vision:
            'Menjadikan BEM sebagai wadah aspirasi kritis, berintegritas tinggi, berpihak pada kesejahteraan mahasiswa, dan aktif dalam pengabdian masyarakat.',
        missions: [
          'Advokasi aktif dan responsif terhadap isu UKT dan fasilitas penunjang kampus.',
          'Optimalisasi kegiatan minat, bakat, olahraga, dan seni mahasiswa berprestasi.',
          'Membangun jejaring kolaborasi strategis dengan alumni dan industri nasional.',
        ],
        workPrograms: [
          'Satgas Advokasi Bantuan UKT Tepat Sasaran',
          'Pekan Olahraga & Seni Mahasiswa Nasional (Porseni)',
          'Kampus Mengabdi: Gerakan Literasi Pedesaan',
        ],
        voteCount: 118,
      ),

      // Dummy Kandidat DPM (Dewan Perwakilan Mahasiswa)
      Candidate(
        id: 'DPM-01',
        ballotNumber: 1,
        category: CandidateCategory.dpm,
        leaderName: 'Kevin Wijaya',
        faculty: 'Fakultas Ilmu Komputer',
        slogan: 'Legislasi Berintegritas & Transparan',
        vision:
            'Mengawal keterbukaan informasi publik lembaga legislatif mahasiswa dan menampung aspirasi tanpa diskriminasi.',
        missions: [
          'Menerbitkan notulensi sidang dan laporan legislasi secara terbuka di website pemilu.',
          'Membentuk posko dengar aspirasi mahasiswa bulanan di setiap fakultas.',
        ],
        workPrograms: [
          'Sistem Pengaduan Aspirasi Online (Lapor-DPM)',
          'Uji Publik Kebijakan Ormawa Mahasiswa',
        ],
        voteCount: 95,
      ),
      Candidate(
        id: 'DPM-02',
        ballotNumber: 2,
        category: CandidateCategory.dpm,
        leaderName: 'Anindya Putri',
        faculty: 'Fakultas Hukum',
        slogan: 'Pengawasan Kuat, Kebijakan Tepat',
        vision:
            'Mewujudkan pengawasan anggaran ormawa yang transparan, bebas KKN, dan berbasis kebutuhan riil mahasiswa.',
        missions: [
          'Penguatan audit kinerja dan keuangan lembaga eksekutif berkala.',
          'Sosialisasi produk hukum dan peraturan pemira yang edukatif.',
        ],
        workPrograms: [
          'Klinik Hukum & Regulasi Mahasiswa',
          'Audit Anggaran Terbuka BEM',
        ],
        voteCount: 104,
      ),
      Candidate(
        id: 'DPM-03',
        ballotNumber: 3,
        category: CandidateCategory.dpm,
        leaderName: 'Muhammad Rizky',
        faculty: 'Fakultas Ekonomi & Bisnis',
        slogan: 'Sinergi Harmonis Lembaga Kemahasiswaan',
        vision:
            'Menjembatani aspirasi mahasiswa fakultas secara proporsional dan menjaga harmonisasi antar ormawa.',
        missions: [
          'Mendorong kemitraan konstruktif antara DPM, BEM, dan UKM.',
          'Membangun standar operasional layanan aspirasi yang cepat tanggap.',
        ],
        workPrograms: [
          'Musyawarah Akbar Ormawa Berkala',
          'Dashboard Evaluasi Kinerja Lembaga',
        ],
        voteCount: 61,
      ),
    ]);
  }

  // --- Authentication / Voter Verification ---
  String? verifyAndLogin(String nim, String token) {
    final cleanNim = nim.trim();
    final cleanToken = token.trim();

    // Check if voter exists in DPT
    final voterIndex = _voters.indexWhere((v) => v.nim == cleanNim);
    if (voterIndex == -1) {
      return 'NIM "$cleanNim" tidak terdaftar di Daftar Pemilih Tetap (DPT)! Hubungi panitia KPUM.';
    }

    final voter = _voters[voterIndex];

    // Check token match
    if (voter.token != cleanToken) {
      return 'Token/Kode Akses tidak sesuai untuk NIM $cleanNim.';
    }

    // Check single-vote constraint
    if (voter.hasVoted) {
      return 'Peringatan: Mahasiswa ini (${voter.name}) SUDAH menggunakan hak suaranya pada ${voter.votedAt?.hour}:${voter.votedAt?.minute.toString().padLeft(2, '0')} WIB. Tidak dapat memilih kembali!';
    }

    // Login successful
    _currentVoter = voter;
    _selectedBemCandidate = null;
    _selectedDpmCandidate = null;
    _lastReceipt = null;

    notifyListeners();
    return null; // Null means success
  }

  // --- Selection Actions ---
  void selectCandidate(Candidate candidate) {
    if (candidate.category == CandidateCategory.bem) {
      _selectedBemCandidate = candidate;
    } else {
      _selectedDpmCandidate = candidate;
    }
    notifyListeners();
  }

  void clearSelection() {
    _selectedBemCandidate = null;
    _selectedDpmCandidate = null;
    notifyListeners();
  }

  // --- Submit Vote Transaction ---
  VoteReceipt? submitVote() {
    if (_currentVoter == null) return null;
    if (_selectedBemCandidate == null || _selectedDpmCandidate == null) return null;

    // Generate Unique Receipt Code
    final randomHex = (Random().nextInt(0xFFFFFF) + 0x100000).toRadixString(16).toUpperCase();
    final receiptCode = 'VOTE-2026-${_currentVoter!.nim.substring(_currentVoter!.nim.length - 4)}-$randomHex';
    final now = DateTime.now();

    // Digital signature hash simulation
    final signature = 'SHA256:${_currentVoter!.nim.hashCode ^ receiptCode.hashCode ^ now.millisecondsSinceEpoch}';

    // 1. Update candidate vote counts
    _selectedBemCandidate!.voteCount += 1;
    _selectedDpmCandidate!.voteCount += 1;

    // 2. Mark voter as voted (Single vote enforcement)
    _currentVoter!.hasVoted = true;
    _currentVoter!.votedAt = now;
    _currentVoter!.receiptCode = receiptCode;

    // 3. Create digital receipt
    final receipt = VoteReceipt(
      receiptCode: receiptCode,
      voterNim: _currentVoter!.nim,
      voterName: _currentVoter!.name,
      selectedBemName: _selectedBemCandidate!.displayName,
      selectedBemNumber: _selectedBemCandidate!.ballotNumber,
      selectedDpmName: _selectedDpmCandidate!.displayName,
      selectedDpmNumber: _selectedDpmCandidate!.ballotNumber,
      timestamp: now,
      digitalSignature: signature,
    );

    _lastReceipt = receipt;
    _allReceipts.add(receipt);

    notifyListeners();
    return receipt;
  }

  // --- Logout / Session Reset ---
  void logout() {
    _currentVoter = null;
    _selectedBemCandidate = null;
    _selectedDpmCandidate = null;
    notifyListeners();
  }

  // Reset entire state for demonstration
  void resetDemoState() {
    _initInitialData();
    notifyListeners();
  }
}
