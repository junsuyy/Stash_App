# System Architecture Specification — Stash (ARCHITECTURE.md)

**Architecture Pattern:** MVVM + Unidirectional Data Flow (UDF)
**Principles:** Offline-First, Single Source of Truth (Room DB), Strict Separation of Concerns

---

## 1. Tech Stack (Locked)

- **Language:** Kotlin (Coroutines + `Flow`)
- **UI Framework:** Jetpack Compose (Material 3 base + custom Glassmorphism & Cobalt tokens from `DESIGN.md`)
- **Local Database:** Room (SQLite)
- **User Preferences:** Jetpack DataStore (Preferences) — stores Profile Name & Avatar URI
- **Home Screen Widget:** Jetpack Glance (`androidx.glance:glance-appwidget`)
- **Background Jobs:** WorkManager (`androidx.work:work-runtime-ktx`)
- **Media Storage:** Internal App-Specific Storage (`context.filesDir/stash_media/`)
- **Icons:** Hugeicons Stroke Rounded (`1.5.dp`) exported as Vector XML in `res/drawable/`
- **Fonts:** `Mona Sans` (UI & Body) + `Geist Mono` (Numbers, Streak, Timestamps) in `res/font/`
- **DI:** Simple manual `AppContainer` singleton in `StashApp.kt` (no Hilt boilerplate for MVP)

---

## 2. Package / Folder Structure

Strictly follow this layout under `app/src/main/java/com/stash/app/`:

```text
com/stash/app/
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt           # Room DB singleton (notes, categories, sub_tasks)
│   │   ├── ItemType.kt              # Enum: TEXT, TASK, IMAGE, VIDEO, AUDIO
│   │   ├── CategoryEntity.kt        # Custom & template task badges
│   │   ├── NoteEntity.kt            # Notes & Tasks (Single Source of Truth)
│   │   ├── SubTaskEntity.kt         # Checklist items inside a Task
│   │   └── dao/
│   │       ├── NoteDao.kt           # Feed, tasks, heatmap, overdue, bento stats, search
│   │       └── CategoryDao.kt       # CRUD + default seed categories
│   ├── media/
│   │   └── MediaStorageHelper.kt    # Copy/save/delete files inside filesDir/stash_media/
│   ├── prefs/
│   │   └── ProfilePreferences.kt    # DataStore for user name & avatar path
│   └── repository/
│       └── StashRepository.kt       # Mediates DAOs, MediaStorageHelper, ProfilePreferences
│
├── ui/
│   ├── theme/
│   │   ├── Color.kt                 # Porcelain Light Glass + Electric Cobalt tokens
│   │   ├── Type.kt                  # Mona Sans + Geist Mono
│   │   └── Theme.kt                 # StashTheme wrapper
│   ├── components/
│   │   ├── AmbientMeshBackground.kt # Soft sky/teal/cobalt top glow canvas
│   │   ├── GlassCard.kt             # Reusable frosted glass surface + hairline border
│   │   ├── FloatingBottomBar.kt     # Pill nav (Home/Tasks/Notes/Profile) + detached '+' FAB
│   │   ├── BentoStatCard.kt         # 2x2 summary card with Hugeicons & Geist Mono count
│   │   ├── CobaltHeatmapStrip.kt    # 14-day/90-day Electric Cobalt squircle heatmap
│   │   ├── QuickCaptureSheet.kt     # Modal sheet for fast Note, Task, Audio, Photo/Video
│   │   └── DayDetailSheet.kt        # Bottom sheet on heatmap cell tap
│   ├── home/
│   │   ├── HomeViewModel.kt
│   │   └── HomeScreen.kt            # Header, 2x2 Bento, Cobalt Activity, Priority Sheet
│   ├── tasks/
│   │   ├── TasksViewModel.kt
│   │   └── TasksScreen.kt           # Category chips, Task list, Sub-tasks, Attachments
│   ├── notes/
│   │   ├── NotesViewModel.kt
│   │   └── NotesScreen.kt           # Notes & multi-media card feed (text/img/vid/audio)
│   ├── profile/
│   │   └── ProfileScreen.kt         # Avatar/name edit, 1-yr heatmap, category templates
│   └── MainActivity.kt              # Hosts Navigation + handles ACTION_SEND Share Intent
│
├── widget/
│   ├── TasksWidget.kt               # Jetpack Glance (4x2 light glass + 7d Cobalt strip)
│   ├── TasksWidgetReceiver.kt
│   └── ToggleTaskAction.kt          # Direct Home Screen checkbox action
│
├── worker/
│   ├── OverdueCheckWorker.kt        # Checks tasks >= 7 days old every 12h
│   └── NotificationHelper.kt        # Local notification + Done / Snooze 3d actions
│
└── StashApp.kt                      # Initializes AppContainer + periodic WorkManager
```
