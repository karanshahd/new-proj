# Dayleaf — screen-by-screen redesign plan and implementation map

Design direction: Botanical Minimalism + Editorial Lifestyle. Keep the product calm and personal, but retain strong data legibility in finance, health and analytics. The pass is intentionally behavior-preserving: no database schema, navigation route, permission, integration or business-rule changes.

## Shared visual system
- Standardized the explicit rounded-rectangle radius scale across screen and component Kotlin sources; updated Material shape tokens to 14 / 20 / 26 / 32 dp.
- Added `DayleafScreenKit.kt`: reusable page headers, section headers, inset surfaces, quiet status pills and empty states.
- Applied shared page/section headers to Explore, You/Profile and Monthly Comparison.
- Updated Global Search copy and search field shape.
- Retained the user's existing theme presets, font selection, wallpaper support, dark mode and accessibility scaling choices.

## Primary destinations

### 1. Today — `HomeDashboardScreen.kt`
- Keep the editorial daily hero as the visual anchor.
- Prioritize the day score, three most important actions, agenda and quick actions above secondary analytics.
- Keep Safe-to-Spend visible but compact; make the amount and budget state scannable.
- Keep card order/visibility customization discoverable and preserve saved layout preferences.
- On narrow devices, avoid multi-column metric cards that truncate labels; use stacked cards or horizontal carousels for secondary content.

### 2. Memories — `TodayJournalScreen.kt`, `CalendarArchiveScreen.kt`
- Today Journal: retain the daily check-in and tile model; make date navigation, save state and completion progress the first visual tier. Group health, routine, money and reflection tiles into clear sections.
- Calendar Archive: distinguish calendar and photo views; keep the selected day preview persistent and make delete actions secondary with confirmation.
- Journal editor: use paper-like surfaces only inside writing areas; maintain high contrast and avoid texture behind long-form text.

### 3. Explore — `ExploreHubScreen.kt`
- Group tools into Learn & Care, Money & Organization, Create & Connect, Grow & Collect.
- Use a two-column directory for compact modules, with clear titles, short descriptions and contextual activity metadata.
- Keep search at the top and preserve every existing module callback/test tag.

### 4. Insights — dashboard and report screens
- Dashboard analytics: lead with a small number of actionable insights; move detailed charts below the summary.
- Monthly Comparison: introduce an editorial report header, retain month/domain controls and keep PDF export visible but secondary.
- Yearly Matrix: use the year as the anchor, with month navigation and a compact activity heatmap legend.
- Life Score: show score, trend and contributing dimensions separately; do not imply medical or causal conclusions.

### 5. You — `ProfileHubScreen.kt`, `SettingsScreen.kt`
- Profile hub: make identity, privacy, reminders and settings shortcuts distinct sections.
- Settings: group by purpose (Appearance, Reminders, Data & Backup, Privacy, Integrations, About); explain permission value before Android permission prompts.
- Keep dangerous actions (delete, reset, disconnect) visually separated and confirmed.

## Specialist screens

| Screen | Redesign focus |
|---|---|
| Global Search | Search-first layout, recent queries, category chips, readable result grouping and useful no-results state. |
| Nutrition Journal | Daily calorie/macro summary first; meal timeline second; scanner and manual entry as equally discoverable actions; avoid dense nutrition data on the first viewport. |
| Daily Languages | One clear daily lesson CTA, streak/progress as secondary context, compact lesson history and accessible audio controls. |
| Subscriptions & Receipts | Upcoming renewals and monthly recurring total first; subscription list next; receipt scan and manual add actions always visible. |
| Personal Challenges | Active challenge progress first, clear start/join affordance, milestones and history separated. |
| Friend Circle | Privacy and sharing controls before rankings; distinguish personal progress from social comparisons; empty state explains invite options. |
| Life Spaces | Present each space as a purposeful workspace; keep recent activity and next action visible; avoid overloading each card with metadata. |
| Life Lists | List categories and progress summaries first; make adding an item one-step; keep completed/archive items accessible but visually quieter. |
| Scrapbook Editor | Keep canvas dominant; group tools by add, arrange, decorate and page settings; preserve undo/redo and avoid hidden destructive actions. |
| Yearbook | Lead with the year and preview; separate generated highlights from editable content; make export/share clear. |
| Setup Routines | Use a guided setup flow with progress, sensible defaults and a skip path; avoid presenting every setting at once. |
| App Tutorial | Short, contextual steps; allow skip/replay; never block access to core features. |
| Guided Check-in | One question/group at a time where appropriate; clear progress and save/exit affordance; preserve optional fields. |
| Diary Studio | Writing-first canvas, clear title/body hierarchy, discreet formatting controls and visible save state. |
| Voice memo | Recording state, duration, pause/stop and discard actions must be unmistakable and accessible. |
| Settings customization cards | Preview before applying; label reset behavior; show the active choice clearly. |
| Backup and restore dialogs | Explain source, destination, last backup and restore consequences before confirmation. |

## Validation checklist for the tester
1. Verify all five primary destinations and every Explore module route.
2. Verify small-phone width, large text, landscape and tablet/foldable layouts.
3. Test light, dark and every theme preset; verify text contrast on custom wallpaper.
4. Test all form fields with the keyboard open and confirm no primary action is obscured.
5. Verify empty, loading, offline, permission-denied and error states.
6. Verify create/edit/delete/undo paths for journal, expenses, subscriptions, nutrition, lists, challenges and scrapbook pages.
7. Verify calendar, Health Connect, camera/scanner, location, reminders, widgets and backup/restore integrations.
8. Verify app process death and restart preserve existing data and dashboard customization.

## Explicitly not added in this visual pass
- No fake Automation Centre or AI assistant screen: the project does not currently expose a complete rules/agent execution layer.
- No background automation or additional sensitive-data collection.
- No new finance, health or location permissions.
- No database migration.

## Build status
The environment used for this source pass has no configured Android SDK and no cached Gradle 9.3.1 distribution. Run `./gradlew :app:assembleDebug` in Android Studio with the required SDK installed. The APK is not claimed as compiled or runtime-verified.
