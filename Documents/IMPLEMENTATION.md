# Phased Implementation Plan — Stash (IMPLEMENTATION_PLAN.md)

Kerjakan satu fase per sesi AI di VS Code. Jangan lompat ke fase berikutnya sebelum perintah **Verify** berhasil dan sudah di-`git commit`.

---

## Fase 0 — Project Setup & Assets

- [x] Pastikan project Android Kotlin + Compose sudah terbuka di VS Code.
- [x] Kunci dependency di `gradle/libs.versions.toml` (Compose, Material 3, Room + KSP, DataStore, Jetpack Glance, WorkManager).
- [x] Masukkan file font `mona_sans_*.ttf` dan `geist_mono_*.ttf` ke `app/src/main/res/font/`.
- [x] Masukkan SVG ikon Hugeicons (converted ke Vector XML) ke `app/src/main/res/drawable/`.
- [ ] Taruh 5 file dokumentasi (`PRD.md`, `DESIGN.md`, `ARCHITECTURE.md`, `AGENTS.md`, `IMPLEMENTATION_PLAN.md`) di root proyek. _(Catatan: `AGENTS.md` di root; 4 dokumen lain di `Documents/`)_
- **Verify:** `./gradlew assembleDebug`

## Fase 1 — Data Layer (Room + Media + Preferences)

- [x] Buat `ItemType.kt`, `CategoryEntity.kt`, `NoteEntity.kt`, `SubTaskEntity.kt`.
- [x] Buat `NoteDao.kt` (feed, tasks, bento stats, heatmap aggregation, overdue 7d query, search) dan `CategoryDao.kt`.
- [x] Buat `AppDatabase.kt` (termasuk callback pre-seed kategori template: `Urgent`, `Work`, `Kuliah`, `Personal`).
- [x] Buat `MediaStorageHelper.kt`, `ProfilePreferences.kt`, dan `StashRepository.kt`.
- [x] Buat `StashApp.kt` dengan manual `AppContainer`.
- **Verify:** `./gradlew compileDebugKotlin`

## Fase 2 — Design System & Reusable UI Components

- [x] Buat `Color.kt`, `Type.kt`, dan `Theme.kt` sesuai `DESIGN.md`.
- [x] Buat `AmbientMeshBackground.kt` dan `GlassCard.kt`.
- [x] Buat `FloatingBottomBar.kt` (pill nav + detached solid `#0F172A` `+` FAB).
- [x] Buat `BentoStatCard.kt` dan `CobaltHeatmapStrip.kt`.
- **Verify:** `./gradlew compileDebugKotlin`

## Fase 3 — Home Dashboard Screen

- [x] Buat `HomeViewModel.kt` (menggabungkan 4 metrik Bento, 14-day Cobalt heatmap, dan task prioritas/overdue).
- [x] Buat `HomeScreen.kt` (header avatar + sapaan, 2x2 Bento Grid, Activity strip, bottom Priority Tasks sheet).
- [x] Hubungkan `QuickCaptureSheet.kt` dari tombol `+` FAB untuk input cepat teks/task/audio/foto/video.
- **Verify:** `./gradlew assembleDebug` + cek visual di emulator.

## Fase 4 — Tasks, Notes Vault & Profile Screens

- [x] Buat `TasksViewModel.kt` & `TasksScreen.kt` (filter chip kategori, tambah kategori custom, sub-tasks, indikator overdue `7d+`).
- [x] Buat `NotesViewModel.kt` & `NotesScreen.kt` (card feed untuk teks, foto, video, dan audio mini-player + search).
- [x] Buat `DayDetailSheet.kt` (buka detail task saat kotak heatmap di-tap).
- [x] Buat `ProfileScreen.kt` (edit nama/avatar, 1-year Cobalt heatmap, kelola template kategori).
- **Verify:** `./gradlew assembleDebug` + tes CRUD di emulator.

## Fase 5 — OS Integrations (Share Sheet, Widget, Notifikasi 7 Hari)

- [x] Tambahkan `intent-filter` `ACTION_SEND` di `AndroidManifest.xml` & handler di `MainActivity.kt`.
- [x] Buat `TasksWidget.kt`, `TasksWidgetReceiver.kt`, dan `ToggleTaskAction.kt` (Jetpack Glance `4x2`).
- [x] Buat `OverdueCheckWorker.kt` & `NotificationHelper.kt` (tombol `Selesai` & `Tunda 3 Hari`).
- [x] Daftarkan `WorkManager` periodik 12 jam di `StashApp.kt`.
- **Verify:** `./gradlew assembleDebug` + tes pasang widget di Home Screen & tes _Share_ dari galeri/browser.
