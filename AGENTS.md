
---

### Dokumen 4 dari 5: `AGENTS.md`

```markdown
# AI Coding Agent Rules — Stash (AGENTS.md)

You are building **Stash**, a native Android productivity app (Kotlin, Jetpack Compose, Room, Jetpack Glance, WorkManager).
Before writing any code, **strictly obey** these rules:

## 1. Source of Truth
- Product behavior: `PRD.md`
- Colors, spacing, glassmorphism, typography, icons: `DESIGN.md`
- Folder layout, Room schema, data flow: `ARCHITECTURE.md`
- Current step/scope: `IMPLEMENTATION_PLAN.md`

## 2. Anti-Hallucination & Build Safety
- **ALWAYS** inspect `gradle/libs.versions.toml` and `app/build.gradle.kts` before adding imports or dependencies. Never invent library versions.
- Do **NOT** use Material Icons (`Icons.Default.*`) for primary navigation or Bento cards. Use Vector XML drawables from Hugeicons (Stroke Rounded `1.5.dp`) in `res/drawable/`.
- Never store external `content://` URIs in Room. Always copy media files to `context.filesDir/stash_media/`.

## 3. Anti-Slop & Minimalism Rules
- Implement **only** the file(s) requested for the current phase. Do not touch unrelated screens or refactor working code.
- **No placeholder slop:** Do not leave empty lambdas, fake mock data inside production ViewModels, or `// TODO: implement later` comments without stating it explicitly.
- Keep Composables clean and modular. Reusable glass surfaces and cards belong in `ui/components/`.

## 4. Strict Visual Compliance (`DESIGN.md`)
- Background: Soft Porcelain `#F4F6F9` with subtle top ambient mesh gradient (`#D4E5F7`, `#DCEEF0`, `#E3EAFF`).
- Accent: **Electric Cobalt (`#2563EB`)**. Do NOT revert to dark mode or green GitHub heatmap colors.
- Fonts: `Mona Sans` for UI/body, `Geist Mono` for Bento numbers, streak badges, timestamps, and day counters.
- Corner Radii: `20.dp` (Bento cards), `28.dp` (bottom sheet top), `16.dp` (task cards), `6.dp` (squircle checkboxes & heatmap cells).

## 5. Verification Protocol
- After finishing each phase or editing Kotlin files, run `./gradlew compileDebugKotlin` (or `./gradlew assembleDebug`) to verify zero compiler errors before reporting completion.
