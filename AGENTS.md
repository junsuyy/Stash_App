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
- Default theme: **Porcelain Light** (`#F4F6F9`) with subtle top ambient mesh gradient (`#D4E5F7`, `#DCEEF0`, `#E3EAFF`), plus optional **Dark Slate** mode (`#0B1120`) configurable in Settings.
- Accent: **Electric Cobalt (`#2563EB`)** (and `#60A5FA` highlight in Dark mode). Do NOT revert to green GitHub heatmap colors.
- Fonts: `Mona Sans` for UI/body, `Geist Mono` for Bento numbers, streak badges, timestamps, and day counters.
- Corner Radii: `20.dp` (Bento cards), `28.dp` (bottom sheet top), `16.dp` (task cards), `6.dp` (squircle checkboxes & heatmap cells).

## 5. Verification Protocol
- After finishing each phase or editing Kotlin files, run `./gradlew compileDebugKotlin` (or `./gradlew assembleDebug`) to verify zero compiler errors before reporting completion.

<!-- antislop:start -->
## antislop
For UI, copy, people, mobile layout, or code comments work, read these installed skill files directly (use these paths even if a same-named global skill exists):
- Core filter, always on: `antislop`: `.agents/skills/antislop/SKILL.md`
- UI / visual: `antislop-ui`: `.agents/skills/antislop-ui/SKILL.md`
- Copy & text: `antislop-copywriting`: `.agents/skills/antislop-copywriting/SKILL.md`
- People: `antislop-human`: `.agents/skills/antislop-human/SKILL.md`
- Mobile / responsive: `antislop-layoutmobile`: `.agents/skills/antislop-layoutmobile/SKILL.md`
- Code comments: `antislop-code`: `.agents/skills/antislop-code/SKILL.md`
Before starting, follow the core's "Two Usage Modes" section in strict order: explicit session instruction first, then global preference, then ask. A session instruction always wins. For a resolved mode, say `antislop active: <mode> (session override).` or `antislop active: <mode> (global preference).` once before presenting findings or making edits, using the actual mode and source. Acknowledging the user's request without naming the source does not replace this notice.
Only an explicit choice of antislop during or after selects a session mode. A request to review, audit, or avoid file edits does not select a mode; read the global preference in that case. Another skill's mode does not select antislop's mode.
If the mode is unresolved, ask during/after and end the response; wait for the answer before any UI review, planning, or concept. For read-only tasks, put the active-mode notice only at the start of the final answer, never in progress messages. For editing tasks, announce before the first edit and omit it from the final answer.
To update antislop later: `npx antislop-ai --update`, or run `npx antislop-ai` and pick Overwrite them.
<!-- antislop:end -->
