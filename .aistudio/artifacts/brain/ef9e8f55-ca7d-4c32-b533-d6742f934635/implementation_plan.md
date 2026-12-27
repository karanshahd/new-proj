# Dayleaf Studio Upgrade: Colourful Yearly Dashboard, Expressive Activity Visuals, Privacy Lock, Widgets, Diary & S-Pen Ink

A comprehensive upgrade to Dayleaf that brings every tracked activity to life with colourful, interactive custom visuals (like a filling water bottle, moon-to-sun sleep arc, and footsteps trail), transforms the Dashboard into vivid clickable cards with 31×12 yearly heatmaps, protects personal entries with PIN and Biometric Privacy Lock, adds two live Home Screen Widgets, and introduces a dedicated Free-Write Daily Diary paired with a pressure-sensitive S-Pen / Stylus Ink Pad.

## User Review & Critical Decisions

> [!IMPORTANT]
> The plan now includes your requested custom colourful activity icons and interactive micro-visuals across both the Journal and Dashboard. Review the updates below and click **Proceed** to start building.

- **Expressive Colourful Activity Visuals (Added)**: Custom illustrated, state-reactive visuals across Journal cards and Dashboard tiles—including a **filling Water Bottle/Glass** with liquid level & bubbles, a **Moon-to-Sun Sleep Arc**, a **Footsteps Trail** for steps, expressive **Mood Faces**, a **Phone Screen Gauge**, an **Open Book progress icon**, a **₹ Coin/Wallet meter**, **Time-of-Day Medicine Capsules**, and a **Cycle Phase Ring**.
- **S-Pen & Stylus Input (Confirmed)**: Dedicated **Freehand Ink Drawing & Handwriting Pad** inside the Diary & Notes experience—supporting pressure-sensitive strokes, S-Pen hardware eraser detection, Android 13+ palm rejection, and an optional Stylus-Only Ink toggle.
- **Home Screen Widgets with Privacy Lock (Confirmed)**: Both Home Screen Widgets remain live and **always show dashboard stats and quick-log actions** on your home screen, while opening the app itself prompts for your PIN or Biometric unlock when Privacy Lock is turned on.
- **Selected Polish Extras (Confirmed)**:
  - **Full-Screen Distraction-Free Diary Mode** with a seamless toggle between free typing and the S-Pen Ink Pad.
  - **Recent Apps Privacy Shield** (`FLAG_SECURE`) automatically hides Dayleaf's screen preview in the Android app switcher whenever Privacy Lock is enabled.
- **Yearly Grid Cell Inspection (Default)**: Tapping any day cell in the 31×12 yearly matrix highlights the date and displays its exact logged value in an inline detail bar, with an optional button to edit that day.

---

## 1. Overview & Core Concept

- **What It Does**:
  1. **Expressive Colourful Activity Visuals**: Replaces plain monochrome icons and generic progress bars with intuitive, animated, state-driven visual illustrations tailored to each habit and metric:
     - **Hydration**: A sleek **Water Bottle / Glass** whose animated aqua liquid rises with every glass logged (with gentle wave & celebratory sparkle bubbles at 100%). Tapping the glass directly logs `+1 glass`.
     - **Sleep**: A **Moon & Sun Arc** transitioning from a starry indigo crescent on short nights to a glowing dawn horizon with moon & rising sun when you hit your sleep goal.
     - **Steps & Movement**: A **Footsteps Trail** of staggered left/right footprints that light up progressively in vibrant teal toward your step goal, plus distinct colourful badges for Run, Walk, Yoga, Cycling, Strength, and Swim.
     - **Mood, Energy & Calm**: Expressive **colourful Mood Faces**, a charging **Energy Bolt meter**, and concentric **Calm Ripple rings**.
     - **Reading, Screen Time, Spending & Care**: An **Open Book progress badge**, color-shifting **Screen Time Phone Gauge** (green → amber → rose), **₹ Coin/Wallet badge** with colourful category icons, **Time-of-Day Medicine Pills**, a **Botanical Cycle Ring**, and a **Fountain Pen & Bookmark** emblem for the Daily Diary.
  2. **Colourful Card-Style Dashboard**: Elevates each tracked pillar into a vibrant, color-coded tile featuring its custom expressive visual, distinct semantic accent palette, subtle tonal depth, and clear tap affordance.
  3. **Clickable Yearly Matrix ("Year in Pixels")**: Clicking any Dashboard metric tile opens a full-year calendar matrix with **31 rows (Days 1–31)** and **12 columns (Jan–Dec)**, color-filled per day using a metric-specific scale, a clear color **Legend**, year switcher (`< 2026 >`), and metric switcher chips.
  4. **Privacy Lock (PIN + Biometrics)**: Protects the app behind a customizable 4–6 digit PIN (stored locally as a salted SHA-256 hash) with optional Fingerprint/Face Biometric unlock, configurable auto-lock timeout, safe device-credential recovery, and Recent Apps preview shielding (`FLAG_SECURE`).
  5. **Two Home Screen Widgets**:
     - **Dayleaf Quick-Log Widget**: Log Mood (1–5), tap `+1 Water`, add a quick `₹100` expense, or launch straight into Today's Diary directly from the Android home screen.
     - **Dayleaf Dashboard Widget**: Displays today's Streak, Mood, Sleep, Steps, ₹ Spending vs. daily pace, and Goal completion at a glance, refreshing automatically whenever you log in the app or via the Quick-Log widget.
  6. **Free-Write Daily Diary & S-Pen Ink Studio**: Adds a dedicated open diary section per day (independent of the structured evening prompt) with optional entry title, word count, a distraction-free full-screen mode, and a pressure-sensitive S-Pen / Stylus Ink Pad.
- **Target Audience**: Daily personal journalers and Samsung S-Pen / Android phone & tablet users who want tactile, immediately intuitive visuals, strong privacy, zero-friction home screen logging, and freedom to write or handwrite thoughts organically.
- **Key Value**: Makes logging feel rewarding and glanceable at every level—from a filling glass of water on today's page to a full 365-day visual tapestry on the dashboard.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Intuitive Activity Logging in the Journal**:
   - Open the **Journal** tab to see colourful chapter badges and live interactive visuals: tap the **Water Glass** directly to watch the water level rise with spring physics, drag the **Sleep Slider** to watch the **Moon-to-Sun Arc** brighten toward sunrise, tap step presets to light up the **Footsteps Trail**, and pick expressive colourful **Mood Faces**.
2. **Dashboard → Yearly Matrix Drill-Down**:
   - Open the **Dashboard** tab to see vivid, color-coded metric tiles—each showcasing its custom visual (mini filling water glass, moon-sun sleep icon, footsteps badge, wallet gauge, open book, phone screen meter, cycle ring, flame streak).
   - Tap any metric tile to open its **Yearly Matrix View** with the **Legend** at the top, **31 rows × 12 month columns** (invalid dates like Feb 30 blanked cleanly), year switcher (`< 2026 >`), and top metric chips.
   - Tap any colored cell to inspect that day's exact reading in the footer strip, with an optional button to open that date in the Journal.
3. **Privacy Lock Setup & Unlock Flow**:
   - In **Routines**, open **Privacy Lock** to create a 4–6 digit PIN, toggle **Biometric Unlock**, toggle **Hide in Recent Apps**, and set auto-lock timing (*Immediately*, *1 minute*, or *5 minutes*).
   - Returning to Dayleaf after timeout presents a calm **Lock Gate** with numeric keypad, PIN dots, Biometric prompt, and *"Forgot PIN? Use Device Lock"* recovery.
4. **Home Screen Widgets**:
   - Add **Dayleaf Quick Log** and/or **Dayleaf Dashboard** from the Android widget picker; quick-log taps update Room immediately and refresh both widgets live.
5. **Daily Diary & S-Pen Freehand Ink Studio**:
   - Scroll to **Prompt 08 • Daily Diary** for open free-write thoughts (title + body + word count) and inline **S-Pen Ink** preview, or tap **Expand Studio** for full-screen distraction-free writing and pressure-sensitive ink drawing.

### Visual Identity & Theme

- **Aesthetic Direction**: Warm Botanical Studio — preserving Dayleaf's Linen Paper (`#FAF7F2`) and Midnight Ink (`#161512`) canvas while enriching every activity and Dashboard card with vibrant jewel-toned semantic palettes and custom vector/Canvas art that stay crisp in both Light and Dark themes.
- **Color Palette & Activity Visual System**:
  - *Water & Hydration*: Aqua Sky (`#0284C7`) & Ice Wash (`#DCF2FD`) — Animated **Filling Water Glass/Bottle**.
  - *Sleep & Rest*: Deep Indigo (`#4B4FA6`) + Warm Sunrise Gold (`#F59E0B`) on Lavender Wash (`#E7E8FA`) — **Moon-to-Sun Horizon Arc**.
  - *Steps & Movement*: Vibrant Teal (`#0E7C7B`) on Seafoam Wash (`#D6F1EE`) — **Progressive Footsteps Trail**.
  - *Mood & Energy*: Warm Coral → Ochre → Emerald spectrum on Peach/Sage Wash — **Expressive Mood Faces & Energy Bolt**.
  - *Reading & Focus*: Cobalt Blue (`#2B5EA7`) on Sky Wash (`#DCE9FA`) — **Open Book & Focus Ring**.
  - *Screen Time*: Emerald → Amber → Berry Rose (`#B83B64`) on Blush Wash (`#FADCE6`) — **Phone Usage Gauge**.
  - *Habits & Care*: Forest Sage (`#2F6B4F`) on Mint Wash (`#D9EDE2`) — **Botanical Leaf Check & Time-of-Day Capsules**.
  - *Recurring Goals*: Warm Amber (`#C27803`) on Honey Wash (`#FBECC9`) — **Goal Ring & Flag Trophy**.
  - *₹ Spending*: Terracotta Clay (`#C4552D`) on Apricot Wash (`#FCE1D6`) — **₹ Wallet Meter & Colourful Category Badges**.
  - *Cycle & Flow*: Plum Rose (`#9B3B6E`) on Rose Wash (`#F6DCEB`) — **Cycle Phase Petal Ring**.
- **Typography & Hierarchy**: Existing bundled Google Fonts pairing (editorial Serif headers, clean Sans body, and `JetBrains Mono` tabular figures for metrics, PIN dots, and matrix dates).
- **Interactive Feedback & Motion**: Spring-animated water level fill (`animateFloatAsState`), smooth sleep arc glow transition, ripple feedback on every metric tile, `48.dp` minimum touch targets on all interactive visuals, keypad keys, and pen controls, and safe edge-to-edge inset padding throughout.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Custom Compose `Canvas` Activity Micro-Visuals**
  - *Chosen Approach*: Craft lightweight, resolution-independent Compose `Canvas` components (filling water glass with meniscus wave, moon-to-sun sleep arc, staggered footsteps pair trail, expressive mood faces, screen gauge, wallet meter) that react smoothly to real user values in real time.
  - *Why*: Infinite crispness across any screen density, instant dynamic animation as the user logs values (impossible with static PNG icons), tiny APK footprint, and seamless light/dark theme harmony.
  - *Alternatives Considered*: Static bitmap illustrations (cannot dynamically fill or morph with progress) or external Lottie files (adds extra library weight and fixed color palettes).

- **Decision 2: Native Android `AppWidgetProvider` + `RemoteViews` for Both Home Screen Widgets**
  - *Chosen Approach*: Implement both widgets using standard Android `AppWidgetProvider`, XML `RemoteViews` layouts with custom Material 3 rounded vector drawables, and `PendingIntent` broadcast actions that update Room off the main thread (`goAsync()`).
  - *Why*: Zero dependency/compiler version friction with the project's Kotlin 2.4 + Compose BOM toolchain, minimal APK footprint, instant compatibility across API 24–37+, and reliable direct Room updates from home screen taps.
  - *Alternatives Considered*: Jetpack Glance (`glance-appwidget`), which adds heavy transitive Compose runtime dependencies and can introduce compiler mismatches with newer Kotlin versions.

- **Decision 3: Custom Compose Pressure-Sensitive Ink Engine (with Native Stylus & Palm Rejection)**
  - *Chosen Approach*: Build a dedicated Compose `Canvas` ink surface inspecting `PointerType.Stylus`, `PointerType.Eraser`, `change.pressure`, and Android 13+ `MotionEvent.FLAG_CANCELED` / `ACTION_CANCEL` for hardware palm rejection, storing strokes as compact normalized coordinates (`0.0..1.0`) in JSON.
  - *Why*: Works seamlessly on Samsung S-Pen, USI styluses, and finger fallback without heavy native rendering dependencies; normalized coordinates preserve ink layout cleanly across phone portrait, landscape, foldables, and tablets.

- **Decision 4: Salted SHA-256 PIN Storage + `FragmentActivity` for AndroidX `BiometricPrompt`**
  - *Chosen Approach*: Upgrade the main activity superclass from `ComponentActivity` to `FragmentActivity` (fully Compose-compatible) to host standard `androidx.biometric:biometric` prompts, store the PIN only as a random-salt SHA-256 hash in DataStore Preferences, and apply `FLAG_SECURE` when the Recents shield is enabled.
  - *Why*: Never stores plaintext PINs, supports both fingerprint and face unlock across Android versions, and provides a safe system Device Credential recovery path so users cannot permanently lock themselves out of local-only data.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Hierarchy

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                        Android Home Screen (Launcher)                      │
│  ┌────────────────────────────────┐  ┌──────────────────────────────────┐  │
│  │   Dayleaf Quick-Log Widget     │  │   Dayleaf Dashboard Widget       │  │
│  │  (Mood 1-5, +1 Water, +₹100,   │  │  (Streak, Mood, Sleep, Steps,    │  │
│  │   Open Diary PendingIntents)   │  │   ₹ Spend Pace, Goals Done)      │  │
│  └───────────────┬────────────────┘  └────────────────▲─────────────────┘  │
└──────────────────┼────────────────────────────────────┼────────────────────┘
                   │ Broadcast + goAsync()              │ Widget Refresh
                   ▼                                    │
┌────────────────────────────────────────────────────────────────────────────┐
│                   Room Database (v5) & Preferences Store                   │
│  • DailyEntryEntity (+ diaryTitle, diaryText, inkStrokesJson)              │
│  • PrivacyLockPrefs (enabled, pinHash, pinSalt, biometric, hideRecents,    │
│                      autoLockTimeoutSec)                                   │
└──────────────────┬────────────────────────────────────┬────────────────────┘
                   │ Flow<T>                            │ Security State
                   ▼                                    ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                   MainActivity (FragmentActivity)                          │
│  • Applies FLAG_SECURE when hideRecents & lock enabled                     │
│  • Tracks background timestamp on lifecycle ON_STOP / ON_START             │
│  • Hosts BiometricPrompt + PrivacyLockGate overlay                         │
│  • Handles widget deep-link intents (open Journal / Diary / Dashboard)     │
│                                                                            │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │              Expressive Activity Visuals Library (Canvas)            │  │
│  │  FillingWaterGlass • MoonSunSleepArc • FootstepsTrail • MoodFace     │  │
│  │  ScreenTimeGauge • OpenBookBadge • WalletCoinMeter • CyclePhaseRing  │  │
│  └──────────────────┬─────────────────────────────┬─────────────────────┘  │
│                     ▼                             ▼                        │
│  ┌──────────────────────────────┐   ┌───────────────────────────────────┐  │
│  │     TodayJournalScreen       │   │         DashboardScreen           │  │
│  │  • Animated Water Glass tap  │   │  • Colourful Semantic Metric      │  │
│  │  • Moon-Sun Sleep & Steps    │   │    Card Tiles w/ custom visuals   │  │
│  │  • NEW Chapter 08:           │   │  • Opens YearlyMatrixScreen:      │  │
│  │    Free-Write Daily Diary    │   │    31 rows (days) × 12 cols (mo)  │  │
│  │    + S-Pen Ink Pad preview   │   │    + Legend + Year/Metric Switch  │  │
│  │  • Full-Screen Diary & Ink   │   │                                   │  │
│  │    Studio Overlay            │   │                                   │  │
│  └──────────────────────────────┘   └───────────────────────────────────┘  │
│  ┌──────────────────────────────┐                                          │
│  │     SetupRoutinesScreen      │                                          │
│  │  • NEW Privacy Lock Settings │                                          │
│  │    (PIN, Biometric, Recents, │                                          │
│  │     Auto-Lock Delay)         │                                          │
│  └──────────────────────────────┘                                          │
└────────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State

- **Room Database Migration (`v4 → v5`)**:
  - Adds three non-null columns with safe empty defaults to `daily_entries`:
    - `diaryTitle: String` (default `""`)
    - `diaryText: String` (default `""`)
    - `inkStrokesJson: String` (default `""`) — compact JSON array of strokes (tool type, ARGB color, base width, and normalized `(x, y, pressure)` points).
  - Existing user entries migrate seamlessly without data loss; backup serializer bumps to schema v5 while preserving backward compatibility for older JSON/Drive backups.
- **Privacy Lock Preferences (DataStore)**:
  - Stores `lockEnabled`, `pinHash`, `pinSalt`, `biometricEnabled`, `hideInRecents`, and `autoLockDelaySeconds`.
  - Managed via a dedicated `PrivacyLockController` state holder observed by the root activity so locking/unlocking is instantaneous and lifecycle-aware.
- **Yearly Matrix Computation Engine**:
  - Pure deterministic `YearlyMatrixEngine` taking `(entries, goals, profile, metric, year)` and building a 31×12 grid of typed `YearlyCellData` plus an ordered `List<MatrixLegendItem>` (color level + label) for all 11 dashboard metrics (`MOOD`, `ENERGY`, `SLEEP`, `STEPS`, `WATER`, `EXERCISE`, `SPENDING`, `GOALS`, `HABITS`, `READING`, `SCREEN_TIME`, `CYCLE`).

### Interactive Component & State Mapping

| Interactive Surface | Trigger / Event | State Mutation & Persistence |
|---|---|---|
| **Activity Visual Controls** | Tap Filling Water Glass (`+1`), adjust Sleep Slider (Moon-Sun Arc), tap Steps presets (Footsteps Trail), pick Mood Face | Immediately animates custom visual & updates `DailyEntry` draft with debounced Room save + widget refresh |
| **Dashboard Metric Card** | Tap any colourful metric card tile | Opens `YearlyMatrixScreen` focused on that metric & active year |
| **Yearly Matrix Controls** | `< / >` Year buttons, Metric chips, or Tap cell | Recomputes 31×12 matrix + legend; highlights tapped day with exact metric readout & optional "Open in Journal" button |
| **Diary & Ink Studio** | Free-write typing, S-Pen/finger stroke, Undo/Redo, Tool/Color/Paper toggle, Stylus-only toggle | Debounced auto-save updates `DailyEntry` (`diaryTitle`, `diaryText`, `inkStrokesJson`) in Room and refreshes widgets |
| **Privacy Lock Settings** | Set/Change PIN, Toggle Biometric, Toggle Hide in Recents, Pick Auto-Lock | Persists salted SHA-256 hash & flags in DataStore; immediately toggles `FLAG_SECURE` on active window |
| **Privacy Lock Gate** | Keypad PIN entry, Biometric button, or Forgot PIN (Device Lock) | Verifies hash or system biometric callback → unlocks session; re-locks automatically when app resumes after configured background delay |
| **Quick-Log Widget** | Tap Mood 1–5, `+1 Water`, `+₹100`, or `Diary` | Broadcast receiver updates today's `DailyEntry` in Room off-main-thread and broadcasts refresh to both Home Screen Widgets |
| **Dashboard Widget** | Automatic on any Journal/Widget save, or Tap card | Displays live today metrics from Room; tapping launches Dayleaf directly to the Dashboard tab |
