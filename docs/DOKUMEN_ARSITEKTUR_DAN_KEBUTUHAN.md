# DOKUMEN RINGKAS KEBUTUHAN DAN ARSITEKTUR SISTEM
**Mata Kuliah:** Pemrograman Aplikasi Mobile (Flutter)  
**Judul Proyek:** Smart E-Voting BEM & DPM Universitas (PEMIRA Kampus 2026)  
**Panjang Dokumen:** Ringkas (Maksimal 2 Halaman)

---

## 1. Problem Statement & Stakeholder

### 1.1 Problem Statement
Pemilihan Umum Mahasiswa (PEMIRA / Pemilwa) konvensional dengan surat suara berbasis kertas kerap menghadapi berbagai kendala mendasar:
1. **Inefisiensi Waktu & Biaya:** Antrean panjang mahasiswa di Tempat Pemungutan Suara (TPS), biaya logistik pencetakan kertas suara dan bilik fisik yang mahal.
2. **Risiko Human Error & Suara Rusak:** Kesalahan pencoblosan kertas fisik yang mengakibatkan suara tidak sah serta lambatnya proses rekapitulasi manual oleh panitia.
3. **Integritas & Keamanan Hak Suara:** Risiko pemilih ganda (*double voting*) dan minimnya transparansi bukti tanda terima bagi mahasiswa yang telah menyalurkan suaranya.

**Solusi:** Aplikasi *Smart E-Voting BEM & DPM* berbasis Flutter menghadirkan platform pemungutan suara digital yang aman, transparan, cepat, dan mudah diakses mahasiswa melalui verifikasi NIM + Token Unik, dilengkapi *single-vote guarantee*, digital receipt kriptografis, dan live quick count perolehan suara.

### 1.2 Stakeholder
| Stakeholder | Peran & Kepentingan |
|---|---|
| **Mahasiswa (Pemilih / Voter)** | Mengakses bilik suara digital, melihat visi-misi kandidat, memberikan hak suara untuk paslon BEM dan calon DPM, serta menerima bukti kuitansi digital. |
| **Panitia Pemilihan (KPUM)** | Memastikan verifikasi DPT (Daftar Pemilih Tetap), menjamin *single-vote enforcement* (satu pemilih satu suara), serta memantau perolehan suara secara adil. |
| **Dewan Pengawas (Bawaslu Kampus)** | Memverifikasi integritas, audit jejak digital pemungutan suara, dan memastikan prinsip Luber Jurdil (Langsung, Umum, Bebas, Rahasia, Jujur, Adil). |

---

## 2. Analisis Kebutuhan Sistem

### 2.1 Kebutuhan Fungsional (Functional Requirements)
1. **FR-01 (Autentikasi & Verifikasi Pemilih):** Sistem harus mampu memvalidasi kredensial pemilih berupa NIM (8–12 digit angka) dan Token Akses unik, serta menolak pemilih yang tidak terdaftar di DPT atau yang telah menggunakan hak suaranya.
2. **FR-02 (Pemilihan Multi-Kategori BEM & DPM):** Sistem harus menampilkan katalog calon Presiden Mahasiswa (BEM) dan Anggota Legislatif (DPM) lengkap dengan nomor urut, foto/avatar, visi, misi, program kerja, dan mekanisme seleksi kandidat yang interaktif.
3. **FR-03 (Konfirmasi & Penerbitan Bukti Digital / Quick Count):** Sistem harus menyediakan layar review pilihan sebelum submit permanen, mencatat suara ke *in-memory voting store*, memblokir vote ulang (*lock state*), menerbitkan kuitansi digital bernomor unik, dan menyajikan dashboard *Live Quick Count*.

### 2.2 Kebutuhan Non-Fungsional (Non-Functional Requirements)
1. **NFR-01 (Keamanan & Integritas - Security & Integrity):** Sistem menerapkan prinsip *One-Token One-Vote*. Begitu suara dikonfirmasi, status pemilih langsung terkunci (`hasVoted = true`) dan diterbitkan hash digital receipt yang tidak dapat dimanipulasi. Data suara tidak menyertakan identitas pribadi pada rekapitulasi (menjaga kerahasiaan Luber Jurdil).
2. **NFR-02 (Usabilitas & Kecepatan - Usability & Responsiveness):** Antarmuka responsif di semua resolusi smartphone (*Material 3*), navigasi linier terarah (Login $\rightarrow$ Pilih $\rightarrow$ Konfirmasi $\rightarrow$ Kuitansi), validasi form secara *real-time* dengan pesan kesalahan yang jelas, dan waktu respons transisi layar $< 300\text{ ms}$.

---

## 3. User Story & Acceptance Criteria

### User Story 1: Autentikasi dan Validasi Hak Suara
> *Sebagai* Mahasiswa (Pemilih),  
> *Saya ingin* memasukkan NIM dan Token Akses unik pada form login,  
> *Agar* hak suara saya terverifikasi secara resmi oleh sistem sebelum masuk ke bilik suara digital.

**Acceptance Criteria (AC):**
- **AC 1.1:** Form menyediakan input NIM dan Token dengan validasi form (NIM wajib diisi, berupa angka, panjang 8–12 digit; Token minimal 6 karakter).
- **AC 1.2:** Jika NIM tidak terdaftar dalam DPT atau token salah, sistem menampilkan pesan error berwarna merah di bawah input tanpa berpindah layar.
- **AC 1.3:** Jika mahasiswa terdeteksi sudah pernah memilih sebelumnya (`hasVoted = true`), sistem menampilkan peringatan penolakan: *"Anda sudah menggunakan hak suara!"*.
- **AC 1.4:** Jika valid dan belum memilih, sistem menyimpan data pemilih aktif ke session service dan mengarahkan pengguna ke Layar Pemilihan (*Voting Screen*).

### User Story 2: Pemilihan Kandidat & Konfirmasi Permanen
> *Sebagai* Mahasiswa (Pemilih),  
> *Saya ingin* melihat visi-misi kandidat, memilih 1 paslon BEM dan 1 calon DPM, serta meninjau ulang pilihan saya di layar konfirmasi,  
> *Agar* pilihan saya tepat sasaran dan suara saya tercatat secara sah tanpa risiko salah klik.

**Acceptance Criteria (AC):**
- **AC 2.1:** Pengguna dapat berpindah antara tab BEM dan tab DPM, serta membuka *bottom sheet* detail Visi & Misi untuk setiap kandidat.
- **AC 2.2:** Tombol *"Lanjut ke Konfirmasi"* hanya dapat diklik (aktif) apabila pengguna telah memilih tepat 1 kandidat BEM dan 1 kandidat DPM.
- **AC 2.3:** Layar Konfirmasi menampilkan ringkasan kandidat terpilih beserta peringatan bahwa pengiriman suara bersifat permanen.
- **AC 2.4:** Setelah menekan tombol *"Kirim Suara Sekarang"*, sistem memutasi data suara, mengubah status pemilih menjadi `hasVoted = true`, dan menampilkan Layar Kuitansi (*Receipt Screen*) berisi kode kuitansi unik dan tanda tangan digital.

---

## 4. Arsitektur Perangkat Lunak & Struktur Folder

Aplikasi dirancang menggunakan **Layered Architecture (UI, Model, Service)** yang bersih dan terisolasi:

```
smart-E-voting-BEM-DPM/
├── lib/
│   ├── main.dart                      # Inisialisasi App, Thema Material 3, Routing awal
│   ├── models/                        # LAYER DATA (Pure Entities & Business Models)
│   │   ├── candidate.dart             # Model data Paslon BEM & Calon DPM
│   │   ├── voter.dart                 # Model pemilih DPT (NIM, Nama, Status Vote)
│   │   └── vote_receipt.dart          # Model bukti kuitansi digital voting
│   ├── services/                      # LAYER SERVICE / BUSINESS LOGIC
│   │   └── voting_service.dart        # Store data dummy, logika verifikasi, submit suara, quick count
│   └── ui/                            # LAYER PRESENTATION / UI
│       ├── screens/                   # Layar Utama Aplikasi (Min. 3 Layar Terhubung)
│       │   ├── login_screen.dart             # Layar 1: Form validasi autentikasi pemilih
│       │   ├── voting_screen.dart            # Layar 2: Katalog & bilik suara BEM/DPM
│       │   ├── candidate_detail_sheet.dart   # Modal Visi, Misi & Program Kerja
│       │   ├── confirmation_screen.dart      # Layar 3: Review & verifikasi pilihan akhir
│       │   ├── receipt_screen.dart           # Layar 4: Bukti sah kuitansi digital
│       │   └── quick_count_screen.dart       # Layar 5: Live perolehan suara sementara
│       └── widgets/                   # Reusable & Consistent UI Components
│           ├── custom_button.dart            # Tombol konsisten dengan loading state
│           ├── custom_text_field.dart        # Input form terstandarisasi + validator
│           ├── candidate_card.dart           # Kartu kandidat beranimasi & radio indicator
│           ├── status_badge.dart             # Chip status (Terdaftar/Belum/Sudah Vote)
│           └── stat_bar.dart                 # Progress bar perolehan suara Quick Count
```

### Alasan Pemilihan Arsitektur:
1. **Separation of Concerns (Pemisahan Tanggung Jawab):** Layer Model hanya peduli representasi entitas data, Layer Service hanya peduli logika bisnis dan kalkulasi perolehan suara, sementara Layer UI hanya peduli visualisasi dan interaksi sentuhan.
2. **Reusability & Anti-Duplikasi (DRY Principle):** Widget seperti `CustomButton`, `CustomTextField`, dan `CandidateCard` digunakan berulang kali di berbagai layar, menjaga konsistensi desain sistem dan meminimalkan baris kode duplikat.
3. **Kemudahan Uji & Perawatan (Testability & Maintainability):** Logika verifikasi DPT dan kalkulasi quick count di `VotingService` dapat diuji secara independen tanpa bergantung pada siklus hidup widget Flutter.
4. **Siap Migrasi Backend:** Jika nantinya sistem dihubungkan ke backend REST API atau Firebase, perubahan hanya perlu dilakukan pada `VotingService` tanpa merombak layar UI sama sekali.
