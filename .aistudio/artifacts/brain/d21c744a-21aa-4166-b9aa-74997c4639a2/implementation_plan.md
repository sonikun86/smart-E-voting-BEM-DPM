# Smart E-Voting BEM & DPM (Verifikasi KTM AI OCR)

Aplikasi mobile Android berbasis Jetpack Compose untuk menyelenggarakan pemilihan umum mahasiswa (**BEM / Presma**, **DPM Universitas**, dan **DPM Fakultas**) secara fleksibel mengikuti jadwal kampus masing-masing, dilengkapi verifikasi Kartu Tanda Mahasiswa (KTM) otomatis menggunakan AI OCR multimodal, **Real Count *real-time* untuk mahasiswa pemilih**, serta **Panel Admin Panitia** lengkap untuk mengelola DPT dan mengisi data paslon (nama calon, visi, misi, dan program unggulan).

---

### User Review & Critical Decisions

> [!IMPORTANT]
> Rencana ini telah diperbarui untuk menegaskan dua hal yang Anda tanyakan:
> 1. **Real Count Real-Time untuk Mahasiswa Pemilih**: Ya, tersedia dan aktif secara *default* (`showLiveResultsToVoters = true`) sehingga mahasiswa dapat memantau grafik perolehan suara resmi secara *real-time* (dan tetap bisa dikunci sementara oleh Panitia bila diperlukan).
> 2. **Form Lengkap Paslon di Panel Admin**: Ya, Panel Admin sudah siap dengan formulir lengkap untuk mengisi **Nama Calon Ketua & Wakil, Nomor Urut, Slogan, Visi, Poin-Poin Misi, dan Program Unggulan** tiap paslon.

- **Real Count Real-Time Langsung dari Basis Data Suara (Diperjelas)**: Setiap suara sah yang masuk ke Cloud Firestore langsung memperbarui perolehan suara pada tab **Real Count**, menampilkan jumlah suara, persentase, dan tingkat partisipasi DPT secara *live* untuk mahasiswa pemilih maupun Panitia.
- **Panel Admin Siap Isi Paslon Lengkap (Diperjelas)**: Panitia dapat langsung menambah, mengubah, dan menghapus paslon dengan input terstruktur untuk **Nomor Urut**, **Kategori** (BEM/Presma, DPM U, DPM F), **Nama Ketua & Wakil**, **Fakultas/Prodi**, **Tagline**, **Visi**, **Daftar Misi**, serta **Daftar Program Unggulan**.
- **Konfigurasi Kategori Dinamis oleh Panitia (Confirmed)**: Panitia bebas mengaktifkan/menonaktifkan surat suara secara terpisah (**BEM / Presma** aktif sebagai fokus saat ini, sedangkan **DPM Universitas** dan **DPM Fakultas** per fakultas dapat diaktifkan kapan saja sesuai jadwal kampus).
- **Basis Data Terpusat & Validasi Kampus 3 Lapis (Confirmed)**: **Cloud Firestore** + Identitas Kampus resmi + AI OCR (`gemini-3.8-flash`) + Whitelist **DPT (`/dpt/{nim}`)** dengan fitur **Import Massal CSV/Teks**.
- **Jaminan 1 NIM = 1 Hak Suara per Kategori (Confirmed)**: Penguncian atomik `/nimClaims/{nim}` dan `/ballotReceipts/{uid}_{cycleId}_{category}` di `firestore.rules`. Admin awal bawaan: `sonikuncoro0386@gmail.com`.

---

### 1. Overview & Core Concept

- **What It Does**: Mendigitalkan pemilu raya mahasiswa dengan jadwal modular (BEM / Presma, DPM Universitas, DPM Fakultas), autentikasi Google, verifikasi keaslian KTM kampus via **Gemini AI Vision (`Firebase.ai`)**, pencocokan **Whitelist DPT Cloud Firestore**, bilik suara lengkap dengan **profil visi-misi & program unggulan tiap paslon**, bukti pilih digital, serta **Real Count *real-time*** yang transparan bagi mahasiswa pemilih.
- **Target Audience / Persona**:
  - **Mahasiswa Pemilih**: Dapat memverifikasi KTM dengan cepat, membaca profil lengkap **Visi, Misi, dan Program Unggulan** setiap paslon sebelum mencoblos secara digital, menerima resi suara, dan memantau **Real Count** suara masuk secara langsung.
  - **Panitia Pemilihan / KPU Mahasiswa (Admin)**: Memiliki panel lengkap untuk mengatur kategori pemilihan aktif, mengimpor seluruh DPT kampus, mengisi/mengedit daftar paslon beserta **Visi, Misi, dan Program Unggulan**, meninjau verifikasi KTM, dan memantau audit pemilu.
- **Key Value**: Transparansi penuh bagi mahasiswa melalui **Real Count *real-time*** dan kejelasan **Program Unggulan** paslon, dipadukan dengan keamanan tingkat basis data (`1 NIM = 1 Akun = 1 Suara per Kategori`) serta fleksibilitas jadwal panitia.

---

### 2. User Experience & Visual Design

- **Key User Flows**:
  1. **Masuk & Pengenalan Peran**: Pengguna masuk menggunakan **Google Sign-In** (Credential Manager). Sistem otomatis mengenali apakah akun adalah Admin Panitia atau Pemilih Mahasiswa.
  2. **Verifikasi KTM Berbasis AI OCR & Cek Kampus (Pemilih)**:
     - Memotret KTM via **Kamera** atau memilih dari **Galeri** (Android Photo Picker tanpa izin penyimpanan luas).
     - AI Vision memvalidasi keaslian KTM kampus target lalu mengekstrak `NIM`, `Nama Lengkap`, `Fakultas`, dan `Program Studi`.
     - Sistem mencocokkan terhadap `/dpt/{nim}` dan mengunci `/nimClaims/{nim}` secara atomik agar 1 NIM hanya dapat memilih 1 kali per kategori.
  3. **Bilik Suara & Profil Paslon (Pemilih)**:
     - Menampilkan kategori pemilihan yang sedang diaktifkan Panitia (fokus utama saat ini: **BEM / Presma**; DPM Univ & DPM Fakultas muncul sesuai jadwal yang diaktifkan Panitia).
     - Setiap kartu paslon menampilkan **Nomor Urut Emas**, **Nama Ketua & Wakil**, **Tagline/Slogan**, dan ringkasan **Program Unggulan**.
     - Ketuk paslon untuk membuka halaman/lembar **Profil Lengkap Paslon** berisi **Visi**, **Poin-Poin Misi**, dan **Program Unggulan** sebelum menekan **"Pilih Paslon Ini"**.
     - Konfirmasi akhir mengirimkan suara secara atomik dan menerbitkan **Bukti Pilih Digital** ber-hash SHA-256.
  4. **Tab Real Count (Terbuka untuk Mahasiswa Pemilih & Panitia)**:
     - Dapat diakses langsung melalui menu navigasi bawah (**Real Count**) oleh mahasiswa pemilih (aktif secara *default*).
     - Menampilkan total suara masuk, persentase partisipasi dari total DPT aktif, grafik batang berperingkat beserta jumlah suara & persentase akurat tiap paslon pada kategori aktif (**BEM / Presma**, **DPM Universitas**, dan filter fakultas untuk **DPM Fakultas**), serta penanda *Live Sync* dari Cloud Firestore.
     - Panitia tetap memiliki opsi sakelar di Panel Admin apabila ingin menunda tampilan Real Count ke pemilih selama jam pemungutan suara berlangsung.
  5. **Panel Admin Panitia (Khusus Admin)**:
     - **Tab Kontrol Pemilu & Jadwal**: Mengatur Identitas Kampus, mengaktifkan/menonaktifkan **BEM / Presma**, **DPM Universitas**, dan **DPM Fakultas** (termasuk memilih fakultas mana saja yang aktif), jadwal per kategori, sakelar **Buka/Tutup Bilik Suara**, serta sakelar **Tampilkan Real Count ke Pemilih**.
     - **Tab Kelola Paslon / Kandidat**:
       - Tombol **+ Tambah Paslon / Calon** dan aksi **Edit / Hapus** di setiap kartu kandidat.
       - Formulir lengkap berisi: **Kategori** (`BEM / Presma`, `DPM Universitas`, `DPM Fakultas` + pilihan Fakultas), **Nomor Urut**, **Nama Calon Ketua / Presma**, **Nama Calon Wakil** (opsional untuk calon tunggal DPM), **Tagline/Slogan**, **Visi**, **Daftar Poin Misi** (tambah/hapus poin dinamis), dan **Daftar Program Unggulan** (Judul Program + Deskripsi singkat per item).
     - **Tab DPT Kampus**: Tambah pemilih satuan, **Import Massal DPT (CSV / Tempel Teks `NIM;Nama;Fakultas;Prodi`)**, pencarian NIM/nama, status hak pilih, dan indikator sudah/belum memilih.
     - **Tab Tinjauan OCR & Log Audit**: Persetujuan/penolakan verifikasi manual KTM serta pemantauan log audit sistem.

- **Visual Identity & Theme**:
  - *Aesthetic Direction*: **Civic Institutional Authority** — tampilan resmi, berwibawa, dan jernih khas lembaga pemilu universitas.
  - *Color Palette & Mood*:
    - **Primary (Civic Navy)**: `#0D2244` dengan *Container* `#E8EEF7`.
    - **Accent (Sovereign Gold)**: `#C89B2B` / `#E5B94C` untuk segel terverifikasi, nomor urut paslon, pemimpin klasemen Real Count, dan indikator aktif.
    - **Background & Surface**: Putih Gading (`#F7F9FC`) dan kartu putih bersih (`#FFFFFF`) berbatas halus (`#DCE3EE`); *Dark Mode* bertema *Midnight Navy* (`#081326`).
    - **Semantic Status**: Hijau Zamrud (`#15803D`), Amber (`#B45309`), Merah (`#B91C1C`).
  - *Typography & Hierarchy*:
    - Font Google lokal: **Plus Jakarta Sans** (isi, visi-misi, program unggulan), **Space Grotesk** (judul & angka Real Count), dan **JetBrains Mono** (NIM, nomor urut, persentase, dan hash resi).
  - *Component Styling & Layout*:
    - Kartu paslon dan grafik Real Count dirancang bersih dengan tata letak adaptif (*NavigationBar* untuk ponsel, *NavigationRail* untuk layar lebar).

- **Interactive Feedback & Motion**:
  - Animasi pembaruan bar **Real Count** yang halus saat suara baru masuk dari Cloud Firestore.
  - Animasi pemindaian bingkai KTM saat AI OCR berjalan dan transisi berpegas (*spring*) saat membuka detail **Visi, Misi & Program Unggulan**.

---

### 3. Key Product Decisions & Trade-Offs

- **Decision 1: Real Count Transparan Secara Real-Time (Dengan Opsi Kontrol Panitia)**
  - *Chosen Approach*: Menggunakan listener *real-time* Cloud Firestore (`snapshots()`) pada koleksi `/candidates` dan agregasi partisipasi `/dpt` sehingga tab **Real Count** memperbarui angka dan persentase suara secara langsung di layar mahasiswa pemilih tanpa perlu refresh manual.
  - *Why*: Memberikan transparansi pemilu dan keterlibatan mahasiswa yang tinggi (sesuai kebutuhan sistem e-voting modern), sekaligus tetap memberi Panitia sakelar kendali apabila pada masa tenang/pemungutan suara ingin menyembunyikan hasil sementara hingga waktu hitung resmi.
  - *Alternatives Considered*: Menghitung suara hanya secara manual setelah pemilu selesai — ditolak karena mengurangi keunggulan utama e-voting dalam hal kecepatan dan transparansi.

- **Decision 2: Struktur Data Paslon Kaya Informasi (Nama Paslon, Visi, Misi, & Program Unggulan)**
  - *Chosen Approach*: Menyimpan `missions: List<String>` dan `featuredPrograms: List<FeaturedProgram>` (`title`, `description`) langsung di dokumen `/candidates/{candidateId}` dengan form editor interaktif di Panel Admin Panitia.
  - *Why*: Mahasiswa tidak hanya memilih nama, tetapi dapat membandingkan visi, misi, dan program unggulan tiap paslon secara terstruktur dan rapi di dalam satu aplikasi, dan Panitia dapat mengubahnya kapan saja sebelum/selama masa kampanye tanpa update aplikasi.
  - *Alternatives Considered*: Menggabungkan visi, misi, dan program unggulan dalam satu kolom teks panjang — ditolak karena sulit dibaca di layar ponsel.

- **Decision 3: Pengaturan Kategori Dinamis, Cloud Firestore, & Validasi Kampus 3 Lapis**
  - *Chosen Approach*: `/electionConfig/current` menyimpan kategori & fakultas aktif (`enableBem` aktif default, `enableDpmUniv` & `enableDpmFak` dapat dinyalakan Panitia kapan saja); **Cloud Firestore** sebagai database terpusat; **Firebase AI Logic (`gemini-3.8-flash`)** + **Whitelist `/dpt/{nim}`** + penguncian `/nimClaims/{nim}` & `/ballotReceipts/{uid}_{cycleId}_{category}` di `firestore.rules`.
  - *Why*: Memastikan jadwal pemilu kampus yang terpisah tetap berjalan mulus sekaligus kebal terhadap KTM palsu/luar kampus dan pemilihan ganda.
  - *Alternatives Considered*: Penyimpanan lokal Room — tidak sinkron antar perangkat dan tidak aman untuk e-voting.

---

### 4. Technical Architecture & Data Strategy *(Technical Reference)*

- **Architecture & Component Diagram**:

```text
┌──────────────────────────────────────────────────────────────────────────┐
│                       MainActivity (App Check Init)                      │
│            Credential Manager Google Sign-In Gate (Auth Gate)            │
└────────────────────────────────────┬─────────────────────────────────────┘
                                     │ Authenticated (uid, email)
                                     ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                        AppShell & Adaptive Router                        │
│        ┌───────────────────────────┴───────────────────────────┐         │
│        ▼                                                       ▼         │
│  [Pemilih Flow]                                       [Admin Panitia]    │
│  ├─ Verifikasi KTM (Camera / Photo Picker)            ├─ Kontrol Kategori│
│  ├─ Bilik Suara Dinamis (Detail Visi, Misi &          │  & Jadwal Aktif  │
│  │  Program Unggulan tiap Paslon)                     ├─ Form Paslon     │
│  ├─ Bukti Pilih Digital (Hash Resi per Kategori)      │  (Nama, Visi,    │
│  └─ Real Count Live (Grafik Suara & Partisipasi)      │  Misi, Prog. Ung)│
│                                                       ├─ Import Massal   │
│                                                       │  DPT (CSV/Batch) │
│                                                       └─ Tinjau OCR/Audit│
└────────┬───────────────────────────┬───────────────────────────┬─────────┘
         │                           │                           │
         ▼                           ▼                           ▼
┌───────────────────┐     ┌────────────────────┐     ┌─────────────────────┐
│   KtmOcrService   │     │  VotingRepository  │     │   AdminRepository   │
│  (Firebase.ai /   │     │ (Firestore Atomic  │     │  (CRUD Paslon,      │
│ gemini-3.8-flash) │     │  Claims & Ballots) │     │   Batch DPT, Config)│
└────────┬──────────┘     └─────────┬──────────┘     └──────────┬──────────┘
         │                          │                           │
         ▼                          ▼                           ▼
┌──────────────────────────────────────────────────────────────────────────┐
│           Cloud Firestore Enterprise + Firebase AI + App Check           │
│  /electionConfig/current  |  /dpt/{nim}          |  /nimClaims/{nim}     │
│  /voters/{uid}            |  /candidates/{id}    |  /admins/{uid}        │
│  /ballotReceipts/{uid}_{cycleId}_{cat}           |  /auditLogs/{id}      │
└──────────────────────────────────────────────────────────────────────────┘
```

- **Data Model & State (Cloud Firestore Collections)**:
  - `/electionConfig/current`: Identitas kampus, siklus, kategori aktif (`enableBem` default `true`, `enableDpmUniv`, `enableDpmFak`, `activeDpmFaculties`), jadwal per kategori, `isVotingOpen`, `showLiveResultsToVoters` (default `true` agar Real Count langsung bisa dilihat mahasiswa pemilih).
  - `/admins/{uid}`: Daftar UID panitia berwenang; dipadukan dengan email admin awal (`sonikuncoro0386@gmail.com`) di `firestore.rules`.
  - `/dpt/{nim}`: Whitelist mahasiswa aktif kampus (`nim`, `fullName`, `normalizedName`, `faculty`, `studyProgram`, `isEligible`, `claimedByUid`, `updatedAt`).
  - `/nimClaims/{nim}`: Pengunci NIM atomik (`nim`, `userId`, `claimedAt`), *create-once & immutable*.
  - `/voters/{uid}`: Profil pemilih (`userId`, `email`, `nim`, `fullName`, `faculty`, `studyProgram`, `verificationStatus`, `detectedCampusName`, `ocrConfidence`, `ocrNotes`, `updatedAt`).
  - `/candidates/{candidateId}`: Data paslon/calon lengkap (`category` [`BEM_UNIV`, `DPM_UNIV`, `DPM_FAK`], `faculty`, `ballotNumber`, `leaderName`, `deputyName`, `tagline`, `vision`, `missions` [daftar poin misi], `featuredPrograms` [daftar `{title, description}` program unggulan], `voteCount`, `createdAt`, `updatedAt`).
  - `/ballotReceipts/{receiptId}`: Kunci anti-pilih-ganda per kategori dengan ID deterministik `{uid}_{cycleId}_{category}` (`userId`, `nim`, `electionCycleId`, `category`, `faculty`, `receiptHash`, `votedAt`).
  - `/auditLogs/{logId}`: Catatan aktivitas verifikasi KTM, perubahan pengaturan, dan pencatatan suara teranonimisasi.

- **Interactive Component & State Mapping**:
  - **Real Count Real-Time (`RealCountScreen`)**: Melakukan *subscribe* ke `/candidates` + `/electionConfig/current` + statistik `/dpt` dan `/ballotReceipts` secara *real-time*. Mahasiswa dapat berpindah tab kategori (BEM / Presma, DPM Universitas, DPM Fakultas) dan melihat grafik batang peringkat, total suara, persentase, serta rasio partisipasi DPT yang otomatis ter-update saat suara baru masuk.
  - **Editor Paslon Panitia (`AdminCandidateFormSheet`)**: Panitia mengisi kategori, fakultas (bila DPM Fakultas), nomor urut, nama calon ketua & wakil, tagline, visi, daftar poin misi (tombol `+ Tambah Poin Misi`), dan daftar program unggulan (`+ Tambah Program Unggulan` dengan judul & deskripsi). Data tersimpan langsung ke `/candidates` di Cloud Firestore dan langsung tampil ke seluruh pemilih.
  - **Verifikasi KTM AI OCR & Penguncian 1 NIM = 1 Suara**: Sama seperti skema sebelumnya—AI OCR validasi kampus + pencocokan `/dpt/{nim}` + penguncian atomik `/nimClaims/{nim}` & `/ballotReceipts/{uid}_{cycleId}_{category}`.
