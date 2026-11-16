# Smart E-Voting BEM & DPM (PEMIRA Kampus 2026)

[![Flutter](https://img.shields.io/badge/Flutter-3.x-blue.svg)](https://flutter.dev)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Architecture: Clean Layered](https://img.shields.io/badge/Architecture-UI%20%7C%20Model%20%7C%20Service-green.svg)](#arsitektur-aplikasi)

Aplikasi mobile berbasis **Flutter** untuk pemilihan umum mahasiswa (*PEMIRA / Pemilwa*) dalam memilih Presiden & Wakil Presiden Mahasiswa (**BEM**) serta Anggota Dewan Perwakilan Mahasiswa (**DPM**) secara elektronik, transparan, cepat, dan berintegritas tinggi (prinsip LUBER JURDIL).

---

## 📌 Masalah yang Diselesaikan (Problem Statement)

Pemilihan umum mahasiswa berbasis bilik suara fisik dan kertas suara konvensional memiliki kelemahan mendasar:
1. **Inefisiensi Waktu & Logistik:** Antrean panjang mahasiswa di Tempat Pemungutan Suara (TPS), biaya cetak surat suara yang tinggi, serta pemborosan kertas.
2. **Risiko Kerusakan & Manipulasi Suara:** Kesalahan pencoblosan yang menyebabkan suara tidak sah, potensi kecurangan saat penghitungan, serta lambatnya proses rekapitulasi suara manual oleh panitia.
3. **Pencegahan Pemilih Ganda (*Double Voting*):** Sulitnya verifikasi real-time apakah seorang mahasiswa sudah menyalurkan suaranya di TPS lain.

**Solusi:** Aplikasi *Smart E-Voting BEM & DPM* mendigitalisasi proses pemungutan suara dengan autentikasi ganda (NIM + Token Akses), verifikasi DPT terpusat, penguncian status hak suara (*single-vote guarantee*), penerbitan kuitansi digital kriptografis, dan transparansi hasil melalui *Live Quick Count*.

---

## ✨ Fitur Utama

- 🔐 **Autentikasi Pemilih & Form Validation:** Validasi NIM (8–12 digit angka) dan Token Akses pemilih dengan pesan kesalahan visual real-time.
- 🛡️ **Pencegahan Pemilih Ganda (*Single-Vote Enforcement*):** Sistem secara otomatis menolak mahasiswa yang telah menggunakan hak suaranya.
- 🗳️ **Bilik Suara Multi-Kategori (BEM & DPM):** Antarmuka pemilihan menggunakan Tab / Segmented Bar untuk memilih 1 Paslon BEM dan 1 Calon DPM.
- 📜 **Modal Visi, Misi & Program Kerja:** Bottom sheet informatif yang memuat visi, butir misi, serta program kerja unggulan masing-masing kandidat.
- ⚠️ **Layar Konfirmasi Sebelum Submit:** Review pilihan secara transparan dengan dialog peringatan sebelum suara dikunci secara permanen.
- 🧾 **Kuitansi Digital (Digital Vote Receipt):** Penerbitan bukti sah pemungutan suara berisi kode unik kuitansi, timestamp presisi, dan tanda tangan digital.
- 📊 **Live Quick Count Dashboard:** Visualisasi perolehan suara sementara dengan progress bar persentase dan tingkat partisipasi pemilih.
- 🧪 **Demo Quick-Fill & Reset State:** Chip sekali klik untuk mengisi akun uji coba (pemilih baru vs pemilih yang sudah vote) serta tombol reset untuk kebutuhan demo penilaian dosen.

---

## 🏗️ Arsitektur Aplikasi & Struktur Folder

Aplikasi menerapkan **Clean Layered Architecture** dengan memisahkan kode ke dalam tiga layer utama: **UI (Presentation)**, **Model (Data)**, dan **Service (Business Logic)**.

```
smart-E-voting-BEM-DPM/
├── lib/
│   ├── main.dart                      # Entry point, tema Material 3 & routing
│   ├── models/                        # LAYER DATA (Entitas Bisnis Murni)
│   │   ├── candidate.dart             # Model Paslon BEM & Calon DPM
│   │   ├── voter.dart                 # Model Pemilih DPT (NIM, Status Vote)
│   │   └── vote_receipt.dart          # Model Kuitansi Bukti Suara Sah
│   ├── services/                      # LAYER BUSINESS LOGIC & STATE
│   │   └── voting_service.dart        # Store data dummy, verifikasi, submit, quick count
│   └── ui/                            # LAYER PRESENTASI / TAMPILAN
│       ├── screens/                   # Layar Utama (5 Layar Terhubung)
│       │   ├── login_screen.dart             # Layar 1: Form validasi autentikasi
│       │   ├── voting_screen.dart            # Layar 2: Bilik pemilihan paslon
│       │   ├── candidate_detail_sheet.dart   # Modal Visi, Misi & Proker
│       │   ├── confirmation_screen.dart      # Layar 3: Review pilihan akhir
│       │   ├── receipt_screen.dart           # Layar 4: Bukti kuitansi digital
│       │   └── quick_count_screen.dart       # Layar 5: Live Quick Count
│       └── widgets/                   # Reusable UI Components
│           ├── custom_button.dart            # Tombol konsisten + state loading
│           ├── custom_text_field.dart        # Input form terstandarisasi + validator
│           ├── candidate_card.dart           # Kartu kandidat beranimasi & radio indicator
│           ├── status_badge.dart             # Chip indikator status pemilih
│           └── stat_bar.dart                 # Progress bar perolehan suara
├── docs/
│   ├── DOKUMEN_ARSITEKTUR_DAN_KEBUTUHAN.md  # Dokumen ringkas kebutuhan & arsitektur (2 hal)
│   └── PANDUAN_UTS_INDIVIDU_DAN_DEMO.md    # Materi jawaban UTS individu & skenario demo
└── test/
    └── widget_test.dart               # Unit test & smoke test widget
```

### Mengapa Arsitektur Ini Dipilih?
1. **Separation of Concerns:** Layer UI murni menangani tampilan, Layer Service menangani logika verifikasi dan transaksi suara, dan Layer Model menampung struktur data.
2. **Reusabilitas Kode (*DRY*):** Komponen widget di folder `ui/widgets/` dapat digunakan berulang kali di seluruh layar tanpa menduplikasi kode.
3. **Maintainable & Testable:** Logika bisnis terisolasi di `VotingService` sehingga mudah diuji (*unit testing*) dan siap diintegrasikan ke backend REST API / Firebase di masa mendatang.

---

## 🚀 Cara Menjalankan Aplikasi (How to Run)

### Prasyarat
- Flutter SDK (versi $\ge 3.0.0$)
- Dart SDK (versi $\ge 3.0.0$)
- Emulator Android / iOS Simulator / Google Chrome / Perangkat Fisik

### Langkah Instalasi
1. **Clone repository ini ke komputer Anda:**
   ```bash
   git clone https://github.com/sonikun86/smart-E-voting-BEM-DPM.git
   cd smart-E-voting-BEM-DPM
   ```

2. **Unduh dependensi Flutter:**
   ```bash
   flutter pub get
   ```

3. **Jalankan aplikasi:**
   ```bash
   # Menjalankan di perangkat/emulator aktif:
   flutter run

   # Atau jalankan di Chrome (Web):
   flutter run -d chrome
   ```

---

## 🔑 Kredensial Akun Dummy untuk Uji Coba

Gunakan kredensial dummy di bawah ini untuk mencoba alur aplikasi, atau gunakan fitur chip **"Akun Dummy Uji Coba"** yang tersedia langsung pada layar login:

| No | NIM | Token Akses | Nama Mahasiswa | Status Awal | Skenario Uji Coba |
|---|---|---|---|---|---|
| 1 | `220101001` | `VOTE99` | Ahmad Laksana Pratama | **Belum Memilih** | Uji alur pemilihan berhasil dari awal hingga akhir. |
| 2 | `220101002` | `VOTE88` | Siti Nurhaliza | **Belum Memilih** | Uji alur pemilihan pemilih kedua. |
| 3 | `220101003` | `VOTE77` | Budi Santoso | **SUDAH Memilih** | Uji validasi penolakan pemilih ganda (*double voting*). |
| 4 | `999999999` | `VOTE00` | Tidak Terdaftar | **Bukan DPT** | Uji validasi NIM tidak terdaftar di DPT. |

> 🔒 **Catatan Keamanan:** Aplikasi ini **tidak mengandung file rahasia, password, atau API key asli**. Seluruh data menggunakan data tiruan (*dummy mock data*) yang aman untuk dikumpulkan melalui portal LMS kampus.

---

## 👥 Identitas Anggota & Bukti Kontribusi Kelompok

| No | Nama Lengkap | NIM | Peran Utama | Rincian Kontribusi & Berkas | Tautan Commit |
|---|---|---|---|---|---|
| 1 | *(Nama Anggota 1)* | `220101001` | **Lead Developer & State Architect** | Merancang `VotingService` (Singleton & `ChangeNotifier`), layer `models/`, flow `confirmation_screen.dart`, dan `receipt_screen.dart`. | [Commit Link](#) |
| 2 | *(Nama Anggota 2)* | `220101002` | **Frontend UI & Form Specialist** | Mengembangkan `login_screen.dart`, validasi form `GlobalKey<FormState>`, komponen `custom_text_field.dart`, dan `custom_button.dart`. | [Commit Link](#) |
| 3 | *(Nama Anggota 3)* | `220101003` | **Interaction & Visualization Lead** | Mengembangkan `voting_screen.dart`, modal `candidate_detail_sheet.dart`, kartu `candidate_card.dart`, layar `quick_count_screen.dart`, dan `stat_bar.dart`. | [Commit Link](#) |

*(Silakan sesuaikan nama, NIM, dan tautan commit anggota kelompok pada tabel di atas sebelum dikumpulkan ke LMS).*

---

## 📑 Dokumen Pendukung UTS

- 📄 **Dokumen Kebutuhan & Arsitektur (Maksimal 2 Halaman):** [docs/DOKUMEN_ARSITEKTUR_DAN_KEBUTUHAN.md](docs/DOKUMEN_ARSITEKTUR_DAN_KEBUTUHAN.md)
- 🎓 **Panduan Ujian Individu (40 Poin) & Skenario Live Coding:** [docs/PANDUAN_UTS_INDIVIDU_DAN_DEMO.md](docs/PANDUAN_UTS_INDIVIDU_DAN_DEMO.md)
