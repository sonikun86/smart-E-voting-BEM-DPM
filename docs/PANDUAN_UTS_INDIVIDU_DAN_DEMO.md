# PANDUAN PENILAIAN UTS INDIVIDU & SKENARIO DEMO
**Mata Kuliah:** Pemrograman Aplikasi Mobile (Flutter)  
**Bobot:** Tugas Individu (40 Poin) + Panduan Demo Kelompok (60 Poin)

---

## BAGIAN 1: IDENTITAS ANGGOTA & PEMBAGIAN PERAN KELOMPOK

Silakan sesuaikan data anggota kelompok Anda pada tabel berikut:

| No | Nama Mahasiswa | NIM | Peran Utama | Modul / Berkas yang Dimiliki |
|---|---|---|---|---|
| 1 | *(Nama Anggota 1 - Misal: Ketua)* | `220101001` | **Lead Developer & State Architect** | `voting_service.dart`, `models/`, `confirmation_screen.dart`, `receipt_screen.dart` |
| 2 | *(Nama Anggota 2)* | `220101002` | **Frontend UI & Form Validation Specialist** | `login_screen.dart`, `custom_text_field.dart`, `custom_button.dart`, form regex validator |
| 3 | *(Nama Anggota 3)* | `220101004` | **Screen Interaction & Visualization Specialist** | `voting_screen.dart`, `candidate_card.dart`, `candidate_detail_sheet.dart`, `quick_count_screen.dart`, `stat_bar.dart` |

---

## BAGIAN 2: MATERI JAWABAN TUGAS INDIVIDU (40 POIN)

Saat dosen menguji masing-masing anggota secara individu, berikut contekan dan penjelasan terstruktur yang dapat dijawab sesuai peran masing-masing:

### 1. Bukti Kontribusi (Explain Your Contribution & Show Code)

#### Jika Peran Anda: Frontend & Form Validation (Anggota 2)
* **Penjelasan Jawaban:**  
  *"Saya bertanggung jawab membangun autentikasi pemilih di `lib/ui/screens/login_screen.dart` serta widget reusable `lib/ui/widgets/custom_text_field.dart`. Saya mengimplementasikan `GlobalKey<FormState>()` untuk validasi form real-time. Pada input NIM, saya menerapkan validator regex `r'^[0-9]+$'` dengan batas 8–12 digit agar hanya angka yang dapat diterima. Pada input Token, saya memvalidasi panjang minimum 6 karakter. Selain itu, saya menambahkan fitur chip Quick-Fill untuk mempermudah pengujian dengan akun dummy."*
* **Tunjukkan Kode:**
  ```dart
  // Lokasi: lib/ui/screens/login_screen.dart
  validator: (val) {
    if (val == null || val.trim().isEmpty) return 'NIM wajib diisi!';
    final clean = val.trim();
    if (!RegExp(r'^[0-9]+$').hasMatch(clean)) return 'NIM harus berupa angka saja!';
    if (clean.length < 8 || clean.length > 12) return 'NIM harus antara 8 - 12 digit!';
    return null;
  }
  ```

#### Jika Peran Anda: Bilik Suara, Kartu Kandidat & Visualisasi (Anggota 3)
* **Penjelasan Jawaban:**  
  *"Saya merancang antarmuka pemilihan multi-kategori di `lib/ui/screens/voting_screen.dart`, kartu interaktif `candidate_card.dart`, bottom sheet visi-misi `candidate_detail_sheet.dart`, serta layar `quick_count_screen.dart`. Saya menggunakan `TabController` untuk memisahkan bilik suara Presma BEM dan Anggota DPM. Widget `CandidateCard` mendeteksi state terpilih dan memberikan efek highlight border biru serta indikator radio. Tombol 'Lanjut ke Konfirmasi' saya buat dinamis hanya aktif saat kedua kategori telah dipilih."*
* **Tunjukkan Kode:**
  ```dart
  // Lokasi: lib/ui/widgets/candidate_card.dart
  border: Border.all(
    color: isSelected ? theme.colorScheme.primary : Colors.grey.shade300,
    width: isSelected ? 2.5 : 1.0,
  ),
  ```

#### Jika Peran Anda: Business Logic, State Management & Receipt (Anggota 1)
* **Penjelasan Jawaban:**  
  *"Saya membangun arsitektur data dan logika bisnis terpusat di `lib/services/voting_service.dart` menggunakan pola Singleton dan `ChangeNotifier`. Saya mengelola state sesi pemilih aktif, pencegahan pemungutan suara ganda (`hasVoted`), pemutasi perolehan suara secara thread-safe di memori, pembuatan kuitansi digital dengan nomor unik di `lib/models/vote_receipt.dart`, serta perhitungan persentase partisipasi pemilih di Quick Count."*
* **Tunjukkan Kode:**
  ```dart
  // Lokasi: lib/services/voting_service.dart
  VoteReceipt? submitVote() {
    if (_currentVoter == null) return null;
    _selectedBemCandidate!.voteCount += 1;
    _selectedDpmCandidate!.voteCount += 1;
    _currentVoter!.hasVoted = true;
    _currentVoter!.votedAt = DateTime.now();
    ...
    notifyListeners();
  }
  ```

---

### 2. Penjelasan Alur Kerja Fitur (End-to-End Data & State Flow)

Ketika dosen meminta: *"Jelaskan bagaimana data mengalir dari UI sampai state berubah!"*, jelaskan alur berikut secara runtut:

1. **User Action di UI:**  
   Pengguna menekan salah satu paslon pada `CandidateCard` di `voting_screen.dart`.
2. **Event Trigger:**  
   Callback `onTap` memicu pemanggilan `_votingService.selectCandidate(candidate)`.
3. **State Mutation di Service Layer:**  
   Di dalam `VotingService`, metode memeriksa kategori kandidat (`CandidateCategory.bem` atau `CandidateCategory.dpm`), lalu memperbarui variabel privat `_selectedBemCandidate` atau `_selectedDpmCandidate`.
4. **Notifikasi Subscriber:**  
   Metode memanggil `notifyListeners()`.
5. **Re-render Tampilan:**  
   Layar `VotingScreen` yang mendaftarkan listener via `_votingService.addListener()` menerima notifikasi dan mengeksekusi `setState(() {})`. Widget kartu otomatis ter-render ulang dengan border aktif dan tombol *"Lanjut ke Konfirmasi"* berubah menjadi enabled.
6. **Final Transaction (Submit Suara):**  
   Pada layar konfirmasi, saat tombol *"Kirim Suara Sekarang"* ditekan, `submitVote()` dijalankan. Di sini data dimutasi: status pemilih diubah menjadi `hasVoted = true`, `voteCount` kandidat ditambah $+1$, dan objek `VoteReceipt` diinstansiasi dengan kode acak dan timestamp lalu diteruskan ke `ReceiptScreen`.

---

### 3. Alasan Keputusan Teknis (Technical Decision Rationale)

Jika dosen bertanya mengenai alasan pengambilan keputusan arsitektural:

* **Kenapa Memilih Struktur Folder Layered (UI, Model, Service)?**  
  *Jawaban:* Untuk mematuhi prinsip *Separation of Concerns* (pemisahan tanggung jawab). Jika ada perubahan pada aturan bisnis (misal pergantian kriteria validasi token atau migrasi backend ke REST API), kode tampilan UI tidak perlu diubah, cukup memodifikasi `VotingService`.
* **Kenapa Menggunakan Form dan GlobalKey<FormState>?**  
  *Jawaban:* Dibandingkan validasi manual pada `onChanged`, `Form` dengan `GlobalKey<FormState>` memusatkan validasi seluruh input sekaligus (`_formKey.currentState!.validate()`). Ini mencegah pengiriman data yang tidak lengkap sebelum fungsi login dipanggil dan secara otomatis menampilkan teks error visual di bawah field yang bermasalah.
* **Kenapa Menggunakan ChangeNotifier & Singleton untuk State?**  
  *Jawaban:* Menggunakan bawaan Flutter murni tanpa dependency pihak ketiga (seperti Bloc atau Riverpod yang kompleks) menjamin aplikasi ringan, minim boilerplate, mudah dipahami dosen, dan bebas masalah dependensi versi SDK, sementara tetap memberikan reaktivitas data antar layar.
* **Kenapa Menggunakan pushAndRemoveUntil saat Selesai Vote?**  
  *Jawaban:* Untuk mencegah pemilih menekan tombol *"Back"* di smartphone Android dan kembali ke bilik suara setelah suaranya dikirim. Rute dibersihkan kembali ke root agar sesi voting aman dan tertutup secara permanen.

---

### 4. Cheat Sheet Live Coding Ujian UTS

Dosen penguji sering memberikan instruksi modifikasi kode secara mendadak saat live coding. Berikut 5 skenario paling umum dan cara menyelesaikannya:

#### Skenario 1: *"Ubah batas minimal panjang Token pemilih dari 6 karakter menjadi 8 karakter!"*
* **Buka berkas:** `lib/ui/screens/login_screen.dart`
* **Cari bagian:** `CustomTextField` untuk token (sekitar baris 190)
* **Ubah kode:**
  ```dart
  // Sebelum:
  if (val.trim().length < 6) {
    return 'Token minimal 6 karakter!';
  }
  // Menjadi:
  if (val.trim().length < 8) {
    return 'Token minimal 8 karakter!';
  }
  ```

#### Skenario 2: *"Tambahkan tombol Reset Pilihan di layar pemilihan kandidat!"*
* **Buka berkas:** `lib/ui/screens/voting_screen.dart`
* **Pada `appBar actions`:** Tambahkan IconButton:
  ```dart
  IconButton(
    tooltip: 'Reset Pilihan',
    icon: const Icon(Icons.clear_all),
    onPressed: () {
      _votingService.clearSelection();
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Pilihan berhasil dikosongkan')),
      );
    },
  ),
  ```

#### Skenario 3: *"Tambahkan satu Paslon BEM ke-3 (Nomor Urut 3)!"*
* **Buka berkas:** `lib/services/voting_service.dart`
* **Pada metode `_initInitialData()`**, tambahkan objek `Candidate` baru ke `_candidates`:
  ```dart
  Candidate(
    id: 'BEM-03',
    ballotNumber: 3,
    category: CandidateCategory.bem,
    leaderName: 'Bagas Pratama',
    viceLeaderName: 'Annisa Rahma',
    faculty: 'Fakultas Kedokteran & Psikologi',
    slogan: 'Kampus Sehat, Mahasiswa Sejahtera',
    vision: 'Mewujudkan lingkungan kampus yang ramah kesehatan mental dan advokatif.',
    missions: ['Penyediaan konseling gratis bagi mahasiswa.', 'Fasilitas olahraga terpadu.'],
    workPrograms: ['Pekan Mental Health Kampus', 'Dana Sosial Mahasiswa'],
    voteCount: 45,
  ),
  ```

#### Skenario 4: *"Ubah warna tema utama aplikasi dari Indigo menjadi Emerald Green!"*
* **Buka berkas:** `lib/main.dart`
* **Ubah baris warna tema:**
  ```dart
  // Sebelum:
  const primaryIndigo = Color(0xFF1E3A8A);
  // Ubah menjadi Emerald Green:
  const primaryIndigo = Color(0xFF059669);
  ```

#### Skenario 5: *"Tampilkan peringatan konfirmasi dialog pop-up sebelum mengirim suara!"*
* Fitur ini sudah terimplementasi secara elegan di `lib/ui/screens/confirmation_screen.dart` lengkap dengan review paslon BEM dan calon DPM terpilih.

---

## BAGIAN 3: SKENARIO STEP-BY-STEP SAAT DEMO APLIKASI DI DEPAN DOSEN

Ikuti urutan langkah berikut saat melakukan presentasi demo:

1. **Buka Aplikasi (Login Screen):**
   - Tunjukkan tampilan form login yang rapi dan konsisten dengan Material 3.
   - **Uji Form Validasi:** Klik tombol *"Masuk & Beri Suara"* saat form masih kosong. Tunjukkan pesan error merah muncul di NIM dan Token.
   - Masukkan NIM berupa huruf (misal: `ABC12345`). Tunjukkan validasi regex: *"NIM harus berupa angka saja!"*.
2. **Uji Validasi Akun Sudah Memilih:**
   - Klik chip demo **"Mhs 3: 220101003 (Sudah Vote)"**.
   - Klik tombol Masuk. Tunjukkan sistem menolak dengan pesan peringatan: *"Mahasiswa ini (Budi Santoso) SUDAH menggunakan hak suaranya... Tidak dapat memilih kembali!"*.
3. **Login dengan Akun Sah:**
   - Klik chip demo **"Mhs 1: 220101001 (Belum Vote)"** (NIM: `220101001`, Token: `VOTE99`).
   - Klik tombol Masuk. Tunjukkan transisi mulus ke Layar Pemilihan.
4. **Bilik Suara (Voting Screen):**
   - Tunjukkan profil pemilih di bagian atas (Ahmad Laksana Pratama, Status Hak Suara Aktif).
   - Tunjukkan tombol bawah berstatus: *"Pilih Kedua Kategori untuk Lanjut"* (dalam kondisi disable).
   - Buka tab Presma BEM $\rightarrow$ Klik *"Visi & Misi"* pada Paslon No. 1. Tunjukkan *modal bottom sheet* menampilkan visi, misi, dan program kerja unggulan. Klik *"Pilih Paslon Ini"*.
   - Pindah ke tab Anggota DPM $\rightarrow$ Pilih Kandidat No. 2 (Anindya Putri).
   - Tunjukkan bahwa tombol bawah kini berubah warna menjadi biru aktif: *"Lanjut ke Konfirmasi Suara"*. Klik tombol tersebut.
5. **Layar Konfirmasi (Confirmation Screen):**
   - Tunjukkan kartu review pilihan BEM No. 1 dan DPM No. 2 beserta kotak peringatan permanen.
   - Klik *"Kirim Suara Sekarang (Sah)"*.
6. **Layar Kuitansi Digital (Receipt Screen):**
   - Tunjukkan bukti digital kuitansi pemungutan suara dengan kode acak (misal `VOTE-2026-0001-XXXXX`) dan tanda tangan digital kriptografis.
   - Klik *"Lihat Hasil Suara (Quick Count)"*.
7. **Layar Quick Count (Hasil Sementara):**
   - Tunjukkan grafik persentase suara paslon ter-update secara real-time.
   - Tunjukkan partisipasi DPT meningkat.
   - Tunjukkan tombol *"Reset Data Demo"* di pojok kanan atas untuk mereset data jika dosen ingin mencoba skenario baru.
