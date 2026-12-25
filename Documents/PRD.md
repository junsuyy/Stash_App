# Product Requirement Document (PRD)

**Project Name:** Stash **Package Name Suggestion:** `com.stash.app` **Platform:** Android Native (Kotlin + Jetpack Compose, Offline-First) **Design Direction:** Light Glassmorphism Bento Dashboard × Electric Cobalt Productivity

---

## 1. Problem Statement

1. **High-friction note capture:** Kebiasaan menggunakan *self-chat* WhatsApp untuk mencatat ide, tautan, dan menyimpan media (foto, video, audio) karena aksesnya yang instan.
2. **Disorganized & forgotten notes:** Catatan dan file media menumpuk dalam satu *timeline* linear tanpa pengelompokan, sehingga tugas penting mudah tenggelam.
3. **Lack of visibility & accountability:** Tidak ada ringkasan status produktivitas di layar utama, tidak ada Home Screen Widget untuk task aktif, tidak ada peringatan untuk task yang mangkrak `>= 7 hari`, dan tidak ada visualisasi progres penyelesaian.

## 2. Product Goals

* Mempertahankan kecepatan input **setara atau lebih cepat dari WhatsApp** melalui tombol Quick Capture (`+`) global dan *Native Share Sheet*.
* Mengorganisasi catatan, lampiran media, dan tugas ke dalam 4 menu yang bersih dan fokus (`Home`, `Tasks`, `Notes`, `Profile`).
* Mendorong akuntabilitas harian lewat **2×2 Bento Summary Dashboard**, **Electric Cobalt Activity Heatmap**, **Home Screen Widget (4×2)**, dan **notifikasi otomatis untuk task > 7 hari**.

---

## 3. Navigation & Core Features (MVP v1.0)

### Global: Floating Glass Navbar & Quick Capture (`+`)

* **Floating Pill Navbar:** 4 tab utama (`Home`, `Tasks`, `Notes`, `Profile`).
* **Detached `+` Obsidian FAB:** Tombol bulat hitam (`#0F172A`) yang selalu dapat diakses dari layar mana saja untuk membuka *Quick Capture Sheet* (membuat Note teks/media, merekam Voice Note, atau menambah Task beserta kategori).
* **Native Android Share Sheet (`ACTION_SEND`):** Teks, link, foto, video, atau audio dari aplikasi lain dapat langsung dibagikan masuk ke **Stash** dan disimpan ke penyimpanan internal aplikasi.

### Tab 1: Home Dashboard

* **Personalized Header:** Avatar profil melingkar + sapaan (`Halo, [Nama]`), tombol *Search*, dan tombol *Notification Bell* (menampilkan titik merah jika ada task `>= 7 hari`).
* **2×2 Bento Summary Grid:**
  1. **Notes:** Total catatan tersimpan (`saved`).
  2. **Active Tasks:** Jumlah task aktif yang belum selesai (`pending`).
  3. **Overdue 7d+:** Jumlah task yang melewati batas 7 hari (`urgent`, aksen `#EF4444`).
  4. **Completed:** Jumlah task selesai dibanding total keseluruhan (`out of X`).
* **Compact Activity Strip (Heatmap):** Visualisasi progres 14 hari terakhir dengan skala gradasi **Electric Cobalt** (`#E8EEF5` → `#1D4ED8`) dan badge `streak` (misal: `12d streak`).
* **Priority Tasks Sheet:** Lembar putih di bagian bawah yang menampilkan 2–3 task prioritas/overdue teratas lengkap dengan checkbox langsung.

### Tab 2: Tasks & Category Badges

* **Custom & Template Categories:** Pengguna dapat memfilter task berdasarkan *badge* kategori (`All`, `Urgent`, `Work`, `Kuliah`, `Personal`, dll.) dan membuat kategori baru lengkap dengan pilihan warna.
* **Task Card & Sub-Tasks:** Setiap task mendukung judul, deskripsi singkat, badge kategori, status umur task (misal: `2d`, `7d overdue`), **Sub-Tasks checklist**, serta lampiran file/media.
* **7-Day Overdue Notification (`WorkManager`):**
  * Berjalan periodik (setiap 12 jam) di latar belakang.
  * Jika task belum selesai (`pending`) dan berumur `>= 7 hari (604.800.000 ms)` serta belum dinotifikasikan: memicu notifikasi lokal dengan tombol aksi langsung **Selesai** dan **Tunda 3 Hari**.

### Tab 3: Notes & Media Vault

* **Rich Single Notes:** Satu catatan dapat menampung teks sekaligus lampiran **Foto, Video, dan Audio (Voice Note)**.
* **Internal Storage Isolation:** Semua file media disalin ke direktori internal aplikasi (`context.filesDir/stash_media/`) agar tidak mengotori Galeri utama HP.
* **Filter & Fast Search:** Filter cepat berdasarkan tipe (`All`, `Media`, `Audio`) dan pencarian teks lokal menggunakan Room SQLite.

### Tab 4: Profile & Full Analytics

* **Profil Lokal:** Pengaturan nama tampilan dan foto profil lokal (disimpan di `DataStore` / internal storage).
* **Full Activity Heatmap:** Riwayat penyelesaian task hingga 3–12 bulan dengan interaksi *Tap-to-Inspect* (menampilkan *Bottom Sheet* berisi daftar task & catatan pada tanggal yang dipilih) serta indikator titik merah jika ada penyelesaian task *overdue*.
* **Manajemen Template Kategori:** Tambah, edit, atau hapus badge kategori default/custom.
* **Preferensi Notifikasi:** Toggle aktif/nonaktif pengingat task 7 hari dan jam cek harian.

### Home Screen Widget (`4×2` — Jetpack Glance)

* Menampilkan header `Stash` / `Tasks` + **7-day Electric Cobalt mini-heatmap strip**.
* Menampilkan 3–4 task aktif dengan **checkbox squircle langsung** yang dapat dicentang dari Home Screen tanpa membuka aplikasi.
* Sinkronisasi dua arah secara *real-time* dengan database Room.

---

## 4. Non-Functional Requirements

* **Offline-First & Privacy:** Seluruh data (teks, task, kategori, media, profil) disimpan 100% lokal di perangkat tanpa server/cloud.
* **Performance:** Cold start `< 1.5 detik`, animasi scroll/transisi mulus `60–120 fps`.
* **Reliability:** `WorkManager` tetap menjadwalkan pengecekan task `>= 7 hari` meski aplikasi ditutup atau perangkat di-*restart*.

## 5. Out of Scope (MVP v1.0)

* Sinkronisasi Cloud / Google Drive & sistem login/autentikasi.
* Transkripsi suara otomatis (*Speech-to-Text*).
* Kolaborasi multi-user atau berbagi catatan antar perangkat.
* Versi iOS / Web.