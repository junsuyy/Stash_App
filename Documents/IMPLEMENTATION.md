# Phased Implementation Plan — Stash (IMPLEMENTATION_PLAN.md)

Kerjakan satu fase per sesi AI di VS Code. Jangan lompat ke fase berikutnya sebelum perintah **Verify** berhasil dan sudah di-`git commit`.

---

## Fase 0 — Project Setup & Assets
- [x] Pastikan project Android Kotlin + Compose sudah terbuka di VS Code.
- [x] Kunci dependency di `gradle/libs.versions.toml` (Compose, Material 3, Room + KSP, DataStore, Jetpack Glance, WorkManager).
- [x] Masukkan file font `mona_sans_*.ttf` dan `geist_mono_*.ttf` ke `app/src/main/res/font/`.
- [x] Masukkan SVG ikon Hugeicons (converted ke Vector XML) ke `app/src/main/res/drawable/`.
- [ ] Taruh 5 file dokumentasi (`PRD.md`, `DESIGN.md`, `ARCHITECTURE.md`, `AGENTS.md`, `IMPLEMENTATION_PLAN.md`) di root proyek. *(Catatan: `AGENTS.md` di root; 4 dokumen lain di `Documents/`)*
- **Verify:** `./gradlew assembleDebug`

## Fase 1 — Data Layer (Room + Media + Preferences)
- [ ] Buat `ItemType.kt`, `CategoryEntity.kt`, `NoteEntity.kt`, `SubTaskEntity.kt`.
- [ ] Buat `NoteDao.kt` (feed, tasks, bento stats, heatmap aggregation, overdue 7d query, search) dan `CategoryDao.kt`.
- [ ] Buat `AppDatabase.kt` (termasuk callback pre-seed kategori template: `Urgent`, `Work`, `Kuliah`, `Personal`).
- [ ] Buat `MediaStorageHelper.kt`, `ProfilePreferences.kt`, dan `StashRepository.kt`.
- [ ] Buat `StashApp.kt` dengan manual `AppContainer`.
- **Verify:** `./gradlew compileDebugKotlin`

## Fase 2 — Design System & Reusable UI Components
- [ ] Buat `Color.kt`, `Type.kt`, dan `Theme.kt` sesuai `DESIGN.md`.
- [ ] Buat `AmbientMeshBackground.kt` dan `GlassCard.kt`.
- [ ] Buat `FloatingBottomBar.kt` (pill nav + detached solid `#0F172A` `+` FAB).
- [ ] Buat `BentoStatCard.kt` dan `CobaltHeatmapStrip.kt`.
- **Verify:** `./gradlew compileDebugKotlin`

## Fase 3 — Home Dashboard Screen
- [ ] Buat `HomeViewModel.kt` (menggabungkan 4 metrik Bento, 14-day Cobalt heatmap, dan task prioritas/overdue).
- [ ] Buat `HomeScreen.kt` (header avatar + sapaan, 2x2 Bento Grid, Activity strip, bottom Priority Tasks sheet).
- [ ] Hubungkan `QuickCaptureSheet.kt` dari tombol `+` FAB untuk input cepat teks/task/audio/foto/video.
- **Verify:** `./gradlew assembleDebug` + cek visual di emulator.

## Fase 4 — Tasks, Notes Vault & Profile Screens
- [ ] Buat `TasksViewModel.kt` & `TasksScreen.kt` (filter chip kategori, tambah kategori custom, sub-tasks, indikator overdue `7d+`).
- [ ] Buat `NotesViewModel.kt` & `NotesScreen.kt` (card feed untuk teks, foto, video, dan audio mini-player + search).
- [ ] Buat `DayDetailSheet.kt` (buka detail task saat kotak heatmap di-tap).
- [ ] Buat `ProfileScreen.kt` (edit nama/avatar, 1-year Cobalt heatmap, kelola template kategori).
- **Verify:** `./gradlew assembleDebug` + tes CRUD di emulator.

## Fase 5 — OS Integrations (Share Sheet, Widget, Notifikasi 7 Hari)
- [ ] Tambahkan `intent-filter` `ACTION_SEND` di `AndroidManifest.xml` & handler di `MainActivity.kt`.
- [ ] Buat `TasksWidget.kt`, `TasksWidgetReceiver.kt`, dan `ToggleTaskAction.kt` (Jetpack Glance `4x2`).
- [ ] Buat `OverdueCheckWorker.kt` & `NotificationHelper.kt` (tombol `Selesai` & `Tunda 3 Hari`).
- [ ] Daftarkan `WorkManager` periodik 12 jam di `StashApp.kt`.
- **Verify:** `./gradlew assembleDebug` + tes pasang widget di Home Screen & tes *Share* dari galeri/browser.
