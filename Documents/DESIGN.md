# Design System & UI Specification (DESIGN.md)

**Project Name:** Stash **Aesthetic Direction:** Modern Minimalist Light Glassmorphism (Taskdoo-Inspired) **Signature Color:** Electric Cobalt (`#2563EB`) over Soft Porcelain Mist (`#F4F6F9`) **Iconography:** Hugeicons — Stroke Rounded (`1.5.dp`) + Soft Duotone for Active States

---

## 1. Color Tokens & Ambient Gradient

### Canvas & Ambient Mesh Glow

* **Base Canvas:** `#F4F6F9` (Soft Porcelain)
* **Top Ambient Mesh Gradient (fades smoothly into `#F4F6F9` at \~45% screen height):**
  * Misty Sky Blue: `#D4E5F7`
  * Pale Glacial Teal: `#DCEEF0`
  * Soft Cobalt Tint: `#E3EAFF`

### Core Surface & Accent Tokens

| Token Name | Hex / Value | Usage |
| :--- | :--- | :--- |
| `Canvas` | `#F4F6F9` | Latar utama layar |
| `SurfaceSolid` | `#FFFFFF` | Bottom Priority Sheet, kartu utama di Notes/Tasks |
| `SurfaceGlass` | `rgba(255,255,255,0.62)` | 2×2 Bento Cards & Activity Strip (`backdrop blur`) |
| `SurfaceGlassStrong` | `rgba(255,255,255,0.82)` | Floating Pill Bottom Navbar & tombol header |
| `SurfaceMuted` | `#F6F7F9` | Kartu task di dalam sheet putih |
| `BorderGlass` | `rgba(255,255,255,0.85)` | `1.dp` hairline inner border pada elemen kaca |
| `BorderSubtle` | `#E5E7EB` | Divider halus & border non-glass |
| `AccentPrimary` | `#2563EB` | Electric Cobalt — tombol aktif, checkbox, highlight |
| `AccentSoftBg` | `#EFF6FF` | Background pill tab aktif di Navbar |
| `FabObsidian` | `#0F172A` | Tombol `+` Quick Capture terpisah di kanan bawah |
| `TextPrimary` | `#0F172A` | Angka besar Bento, judul task, header |
| `TextSecondary` | `#64748B` | Label kartu, deskripsi, ikon inaktif |
| `StatusOverdue` | `#EF4444` | Task `>= 7 hari`, dot notifikasi, badge `Urgent` |
| `StatusWarning` | `#F59E0B` | Peringatan task umur 5–6 hari |

### Activity Heatmap Scale (Electric Cobalt)

* `Level 0` (0 task): `#E8EEF5`
* `Level 1` (1–2 task): `#BFDBFE`
* `Level 2` (3–4 task): `#60A5FA`
* `Level 3` (5–6 task): `#2563EB`
* `Level 4` (7+ task): `#1D4ED8`

### Dark Mode Option (Settings Toggle — Deep Slate × Electric Cobalt)

* **Default Theme:** Light (`#F4F6F9`). Pengguna dapat memilih **System / Light / Dark** di Settings (`ProfileScreen`).
* `Canvas`: `#0B1120` | Top Ambient Glow: `#13233F`, `#112833`, `#18244A`
* `SurfaceSolid`: `#111827` | `SurfaceMuted`: `#1E293B` | `SurfaceGlass`: `rgba(17,24,39,0.72)` | `BorderSubtle`: `#1F2937`
* `TextPrimary`: `#F8FAFC` | `TextSecondary`: `#94A3B8`
* `AccentPrimary`: `#60A5FA` (teks/ikon di Dark) / `#2563EB` (tombol solid) | `AccentSoftBg`: `#1E3A8A`
* `StatusOverdueText`: `#F87171` | `StatusWarningText`: `#FBBF24`
* `Heatmap Level 0` (0 task): `#1E293B` (Level 1–4 tetap skala Electric Cobalt).

---

## 2. Typography

* **Primary UI Font:** `Mona Sans` (Clean, geometric, legibilitas tinggi di Light Mode)
* **Monospace Accent Font:** `Geist Mono` (Eksklusif untuk angka besar Bento, streak badge, umur task `7d`, dan timestamp `14:20`)

| Style | Font | Weight | Size / Line Height | Tracking | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `BentoNumber` | Geist Mono | Bold | `34.sp` / `38.sp` | `-0.5.sp` | Angka ringkasan di 4 kartu Bento |
| `ScreenTitle` | Mona Sans | SemiBold | `20.sp` / `28.sp` | `-0.2.sp` | Judul halaman & greeting header |
| `TaskTitle` | Mona Sans | Medium | `15.sp` / `20.sp` | `0.sp` | Judul kartu task |
| `BodyText` | Mona Sans | Regular | `14.sp` / `21.sp` | `0.sp` | Isi catatan, deskripsi task |
| `LabelMuted` | Mona Sans | Medium | `12.sp` / `16.sp` | `0.sp` | Label kartu Bento & subtitle |
| `MonoMeta` | Geist Mono | Medium | `11.sp` / `14.sp` | `0.2.sp` | Badge `saved`, `7d overdue`, `12d streak` |

---

## 3. Spacing & Layout Grid (`4.dp` / `8.dp` System)

* **Horizontal Screen Margin:** `20.dp`
* **Bento Grid Gap:** `12.dp` (horizontal & vertikal)
* **Card Internal Padding:** `14.dp` – `16.dp`
* **Spacing Between Task Rows:** `10.dp`
* **Floating Navbar Bottom Offset:** `16.dp` dari edge bawah / navigation bar

---

## 4. Border Radius (Crisp & Restrained)

* **Bottom Priority Sheet (Top corners):** `28.dp`
* **Bento Summary Cards:** `20.dp`
* **Activity Strip Card:** `18.dp`
* **Task / Note Cards:** `16.dp`
* **Filter Chips & Category Badges:** `8.dp`
* **Task Checkbox (Squircle):** `6.dp`
* **Heatmap Cell (Squircle):** `6.dp` (gap `5.dp`)
* **Floating Navbar Pill:** `999.dp` (Capsule) | **FAB `+`:** `Circle` (`56.dp`)

---

## 5. Iconography Rules (No Slop)

* **Single Family Only:** **Hugeicons — Stroke Rounded** (`strokeWidth = 1.5.dp`).
* **DO NOT** mix with Material `Icons.Default.*`.
* **Import Strategy:** Export only needed icons as SVG → convert to Android Vector Drawable XML under `res/drawable/ic_*.xml`.
* **Core Mapping:**
  * `Home`: `ic_home_rounded` (Duotone Cobalt when active)
  * `Tasks`: `ic_check_square_rounded`
  * `Notes`: `ic_folder_note_rounded`
  * `Profile`: `ic_user_circle_rounded`
  * `Overdue 7d+`: `ic_hourglass_rounded` (`#EF4444`)
  * `Search`: `ic_search_rounded`
  * `Notification`: `ic_bell_rounded`
  * `Add (+)`: `ic_plus_rounded` (`2.dp` white stroke inside `#0F172A` circle)

---

## 6. Component & Interaction Specs

* **2×2 Bento Card Layout:**
  * Top-left: `28.dp` circular frosted badge berisi `16.dp` icon.
  * Top-right: `MonoMeta` micro-status (`saved`, `pending`, `urgent`, `out of 58`).
  * Middle-left: `LabelMuted` (`Notes`, `Active Tasks`, dll.).
  * Bottom-left: `BentoNumber` (`34.sp` bold `Geist Mono`).
* **Unique Floating Glass Navbar:**
  * Kiri (\~75% lebar): capsule kaca berisi 4 ikon Hugeicons. Tab aktif dibungkus *pill* `#EFF6FF` dengan ikon Duotone `#2563EB` + label teks pendek.
  * Kanan: tombol bulat obsidian `#0F172A` (`56.dp`) terpisah dengan jarak `12.dp`.
* **Home Screen Widget (`4×2`):**
  * Frosted white `rgba(255,255,255,0.92)`, radius `18.dp`, padding `14.dp`.
  * Header: `Stash` / `Tasks` di kiri + 7 kotak Electric Cobalt mini-heatmap di kanan.
  * Isi: 3 baris task aktif dengan checkbox squircle `6.dp`, dot warna kategori, dan badge umur `Geist Mono`.