<p align="center">
  <img src="Documents/assets/stash-logo.svg" alt="Stash Logo" width="88" height="88" />
</p>

<h1 align="center">Stash</h1>

<p align="center">
  <strong>Your offline-first personal vault for notes, media, and tasks — built to replace messy self-chats.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-2563EB?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-1D4ED8?style=flat-square" alt="Kotlin 2.2.10" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-2026.02.01-3B82F6?style=flat-square" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Room-2.8.5%20(v3)-0F172A?style=flat-square" alt="Room v3" />
</p>

**Stash** is a native Android productivity app designed for fast, zero-friction capture. It pairs a **Porcelain Light** & **Dark Slate** glassmorphism UI with **Electric Cobalt** accents, a Room SQLite database (v3), multi-media capture (camera, gallery, audio, file manager), task deadlines with H-1 reminders, a completed history timeline, and a reactive **Jetpack Glance** home screen widget.

---

## Features

- **Home Dashboard (Bento Grid)**
  - 2x2 summary cards: **Notes**, **Active Tasks**, **Overdue 7d+**, and **Completed**.
  - **Electric Cobalt Activity Heatmap** (14-day compact on Home, 1-year on Profile) with streak tracking and tap-to-inspect `DayDetailSheet`.
  - **Clickable Global Search** — jump directly to `Tasks` or open `NoteDetailDialog` from results.
  - **Alert Bell** — shows both **near/past deadlines** (today, tomorrow, overdue) and **7-day+ pending tasks** with quick `Done` and `Snooze 3d` actions.
  - Priority tasks sheet keeping completed items visible for 24 hours before auto-clearing from the active view.

- **Tasks & Deadlines**
  - Date-based deadlines (`None`, `Today`, `Tomorrow`, or `DatePickerDialog` restricted to `>= today`).
  - **Tap-to-Edit** on task cards (reuses `QuickCaptureSheet` while preserving existing sub-task check states and resetting deadline alert flags when dates change).
  - **Completed Time Timeline** — dedicated history dialog grouping completed tasks by date (`yyyy/MM/dd`) with an Electric Cobalt rail, restore-to-pending toggle, and clear-history confirmation.
  - Custom & default category badges (`Urgent`, `Work`, `Kuliah`, `Personal`) with an HSV custom color picker.
  - **WorkManager Reminders** for both **7-day+ overdue tasks** and **H-1 / due-today deadline alerts**.

- **Notes & Multi-Media Vault**
  - Up to **5 attachments per note/task** stored internally under `filesDir/stash_media/` (never storing external `content://` URIs).
  - **Native Capture & Pickers** — `FileProvider`-backed system camera (`TakePicture` / `CaptureVideo`), gallery multi-pick, in-app voice recording (`MediaRecorder`), and audio file manager picker (`OpenMultipleDocuments`).
  - **Adaptive Media Layout** — single media clipped cleanly inside cards, flex grid for 2–5 items in the feed, and a **`HorizontalPager` with dot indicators** inside `NoteDetailDialog`.
  - **Bounded Previews** — full-resolution `ImagePreviewDialog` and aspect-ratio-aware `VideoPlayerDialog` constrained within viewport bounds so controls always stay visible.
  - Native Android **Share Sheet (`ACTION_SEND`)** integration for text, images, videos, and audio.

- **Reactive Home Screen Widget**
  - `4x2` **Jetpack Glance** widget with `[Logo] Tasks` header, quick-add `+` button, `Refresh` button, and a 7-day mini Cobalt heatmap strip.
  - Unlimited scrollable `LazyColumn`, 2-way checkbox toggle, deadline/age badges, `< 24h` completed section, and centered empty state.

- **Personalization & Performance**
  - **Theme Switcher:** Porcelain Light, Dark Slate, or Follow System.
  - **Language Switcher:** English (default) and Bahasa Indonesia (`EN` / `ID`).
  - **Performance:** `SharedPreferences` cold-start cache for theme/language, 24 MB in-memory `LruCache` for sampled bitmaps, `HorizontalPager` tab state retention, animated spring splash overlay, and R8 minified/shrunk release builds (~3.7 MB).

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` (Coroutines + `Flow`) |
| **UI Framework** | Jetpack Compose (BOM `2026.02.01`, Material 3) |
| **Architecture** | MVVM + Unidirectional Data Flow (UDF) |
| **Local Database** | Room `2.8.5` (SQLite, schema v3 with migrations) + KSP `2.3.8` |
| **Preferences** | Jetpack DataStore `1.3.0` + `SharedPreferences` cold-start cache |
| **Widget** | Jetpack Glance `1.2.0` (`glance-appwidget`) |
| **Background Work** | WorkManager `2.12.0` |
| **Storage & Camera** | `context.filesDir/stash_media/` + `FileProvider` |
| **Typography** | Mona Sans (UI/body) + Geist Mono (numbers, streaks, timestamps) |
| **Iconography** | Hugeicons Stroke Rounded `1.5.dp` (Vector XML) |
| **SDK Targets** | `minSdk 26` · `compileSdk 37` · `targetSdk 37` |

---

## Project Structure

```text
Stash/
├── AGENTS.md                  # AI coding agent guardrails & anti-slop rules
├── Documents/                 # Product & technical specifications
│   ├── PRD.md                 # Product Requirement Document
│   ├── DESIGN.md              # Color tokens, typography, spacing & UI specs
│   ├── ARCHITECTURE.md        # MVVM, Room schema, package layout & data flows
│   └── IMPLEMENTATION_PLAN.md # Phased development roadmap & verify commands
├── app/
│   ├── build.gradle.kts       # Dependencies & R8 release optimization config
│   ├── proguard-rules.pro     # Custom R8 keep rules
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/stash/app/
│       │   │   ├── data/      # Room DB (v3), entities, DAOs, media helper, prefs, repository
│       │   │   ├── ui/        # Theme, Strings (EN/ID), glass components, Home/Tasks/Notes/Profile
│       │   │   ├── widget/    # Jetpack Glance widget, receiver & toggle action
│       │   │   ├── worker/    # Overdue & H-1 deadline WorkManager + notification receiver
│       │   │   ├── MainActivity.kt
│       │   │   └── StashApp.kt
│       │   └── res/
│       │       ├── drawable/  # Vector XML icons, empty states & adaptive launcher icon
│       │       ├── font/      # Mona Sans & Geist Mono font files
│       │       ├── values/    # Default (EN) strings & themes
│       │       ├── values-in/ # Bahasa Indonesia widget/app strings
│       │       └── xml/       # FileProvider paths, backup rules & widget metadata
│       └── test/              # JVM unit tests (DataLayerLogicTest)
└── gradle/
    └── libs.versions.toml     # Centralized dependency catalog
```

---

## Build & Verify

```bash
# Run unit tests, debug build, and Android Lint
./gradlew assembleDebug testDebugUnitTest lintDebug --no-daemon

# Build optimized release APK (R8 minified + resource shrinking, ~3.7 MB)
./gradlew assembleRelease --no-daemon
```

> Release output: `app/build/outputs/apk/release/app-release.apk` (currently signed with the debug keystore for local sideloading).
