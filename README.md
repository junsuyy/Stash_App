# Stash

> **Your offline-first personal vault for notes, media, and tasks — built to replace messy WhatsApp self-chats.**

**Stash** is a native Android productivity app designed for zero-friction capture. It pairs a **Soft Porcelain Glassmorphism** UI and **Electric Cobalt** visual language with a local Room database, interactive home screen widget, 7-day overdue accountability alerts, and a custom activity heatmap.

---

## ✨ Key Features

- **Home Dashboard (Bento Grid)**
  - At-a-glance 2×2 frosted glass summary cards: **Notes**, **Active Tasks**, **Overdue 7d+**, and **Completed**.
  - Compact **Electric Cobalt Activity Heatmap** with streak tracking.
  - Priority tasks sheet highlighting urgent and overdue items.
- **Tasks & Accountability**
  - Custom & template category badges (`Urgent`, `Work`, `Kuliah`, `Personal`, plus user-created tags).
  - Sub-task checklists inside tasks.
  - **7-Day Overdue Notifications** powered by `WorkManager` with direct `Selesai` and `Tunda 3 Hari` actions.
- **Notes & Media Vault**
  - Fast, single-feed note capturing supporting **text, images, videos, and audio/voice notes**.
  - Native Android **Share Sheet (`ACTION_SEND`)** integration to stash content from any app without opening Stash first.
  - Isolated internal app storage (`filesDir/stash_media/`) so saved media stays organized without cluttering your main gallery.
- **Interactive Home Screen Widget**
  - Light glass `4×2` **Jetpack Glance** widget displaying active tasks with direct checkboxes and a 7-day mini Cobalt heatmap strip.
- **Profile & Insights**
  - Local user profile customization (name & avatar via DataStore).
  - Full 1-year Cobalt contribution heatmap and category template management.

---

## 🛠️ Tech Stack

| Layer                  | Technology                                                        |
| :--------------------- | :---------------------------------------------------------------- |
| **Language**           | Kotlin (Coroutines + `Flow`)                                      |
| **UI Framework**       | Jetpack Compose (Material 3 + custom Glassmorphism tokens)        |
| **Architecture**       | MVVM + Unidirectional Data Flow (UDF)                             |
| **Local Database**     | Room (SQLite)                                                     |
| **Preferences**        | Jetpack DataStore                                                 |
| **Home Screen Widget** | Jetpack Glance (`glance-appwidget`)                               |
| **Background Work**    | WorkManager                                                       |
| **Storage**            | App-specific Internal Storage (`context.filesDir`)                |
| **Typography**         | Mona Sans (UI & Body) + Geist Mono (Numbers, Streaks, Timestamps) |
| **Iconography**        | Hugeicons (Stroke Rounded `1.5.dp`, Vector XML)                   |

---

## 📂 Project Structure

```text
Stash/
├── AGENTS.md                  # AI coding agent guardrails & anti-slop rules
├── Documents/                 # Product & technical specifications
│   ├── PRD.md                 # Product Requirement Document
│   ├── DESIGN.md              # Color tokens, typography, spacing & UI specs
│   ├── ARCHITECTURE.md        # MVVM, Room schema, package layout & data flows
│   └── IMPLEMENTATION_PLAN.md # Phased development roadmap & verify commands
├── app/
│   └── src/main/
│       ├── java/com/stash/app/
│       │   ├── data/          # Room entities, DAOs, media helper, DataStore, repository
│       │   ├── ui/            # Theme, reusable glass components & screens
│       │   ├── widget/        # Jetpack Glance home screen widget
│       │   ├── worker/        # WorkManager 7-day overdue checker & notifications
│       │   └── StashApp.kt    # AppContainer & periodic worker initialization
│       └── res/
│           ├── drawable/      # Hugeicons Vector XML drawables
│           └── font/          # Mona Sans & Geist Mono font files
└── gradle/
    └── libs.versions.toml     # Centralized dependency catalog
```
