# Lydicrest · Application design inventory

Android 1.0.0-rc2 (18) · com.lydicrest.app · Kotlin, Compose Material 3, Room v3. One activity, local data. This describes the local project files. No login, server sync, subscription, onboarding, bottom sheets, swipe-to-delete or long-press commands were found.

## Screen map

Nine Page entries and five additional full-screen views or modes. Count each once, including embedded Previous and historical editing because their navigation and actions differ. Sheets, dialogs, loading and selected tabs within a view are excluded. The four linked references are owner-supplied. Other states are documented from source.

| ID | Destination and entry | Contents, state and exits |
|---|---|---|
| S01 | [Home](screenshots/01_Home_Weekly_Targets.png) · launch or dock | Crest and Settings, italic wordmark, weekday/date, weekly count, goal and dotted dial. Start workout → S02. Bodyweight → S12. Data & backup → S14. Scroll all nine muscle groups. Tap a header to show shared category targets, anchor/skill markers and read-only exercise alternatives. |
| S02 | New workout · Home | Choose muscle groups. Rows show current progress, checkboxes and selection order. Back returns Home. Start requires a selection and opens S03. |
| S03 | Active workout · start or restore | Current/Previous rail, elapsed time, Pause/Resume, Finish, valid set count and completed/total exercises. Groups in chosen order with weekly bars, + Exercise and zero or more open/done rows. S04 or S05. Finish → S10. No main dock. |
| S04 | Previous workouts · active session | Embedded History with Current/Previous, summary and delete actions. No sample controls. Open S10 in context. Current or Back restores S03. |
| S05 | Focused exercise · chooser or exercise row | Exercises return link, compact timer, category and exercise snapshots, completed count, earlier performance or no previous sets, comparison disclosure, set stack, Add, Repeat, Complete and Remove. Reused inside S11. |
| S06 | [Progress](screenshots/02_Progress_Training_Rhythm.png) · dock | Starts with Monthly totals. Period arrows, This month shortcut when browsing, comparison caption, Sets/Workouts/Minutes and deltas. Days, Groups and Improved select alternate analyses. Exercise trends search, ranked rows, list expansion → S07. |
| S07 | All sessions · exercise trend or improvement | Exercise name and completed count. Six selectable month bars, focused month and bests, Best logged across all time and set-by-set values with session date/time. No records and empty month are distinct. Back → S06. |
| S08 | [Library](screenshots/04_Library_All_Groups.png) · dock | Exercises & targets. Search, horizontal group chips, illustrated expandable sections showing matching exercise/target counts. Add/edit weekly targets and exercises. No archive or delete controls. |
| S09 | [History](screenshots/03_History_Populated.png) · dock | Session count, optional debug Sample tools, finished sessions by descending finish time. Start date/time, elapsed duration, sample label when applicable, View summary and Delete workout. Empty prompt on a fresh database. |
| S10 | Workout summary · finish or history row | Session details, Edit workout, Delete workout, date, sample marking, completed sets, duration, ordered groups, weekly before/after, conditional Personal records, exercise snapshots and numbered sets including incomplete drafts and empty exercises. Back → History or embedded Previous. |
| S11 | Edit workout · summary | Reuses S03 and S05 for a finished session, with recorded time, Done and the historical training week. No Current/Previous, pause or finish controls. Done or Back from the overview returns to S10. |
| S12 | Bodyweight · Home | Optional latest value and date, New measurement, inline feedback, empty prompt or newest-first history, expandable per-entry edit and inline deletion confirmation. Back → Home. |
| S13 | Settings · Home header | Preferences, Default weight unit kg/lb rail, explanation of existing records and local backup inclusion. Back → Home. |
| S14 | Data & backup · Home | Storage, full JSON save/restore, privacy notice, analysis-only XLSX and two CSV actions, system document picker, operation feedback and safety dialogs. Back → Home unless busy. |

## Surfaces outside the screen count

| Source | Modal and variants | Dismissal or result |
|---|---|---|
| WorkoutScreens | Group exercise chooser | Close, outside or Back leaves selection untouched. Pick → S05. |
| WorkoutScreens | Finish workout? | Empty, draft or normal copy. Keep training or Finish. |
| WorkoutScreens | Remove exercise and sets? | Shows affected set count. Cancel or Remove. |
| SetEditor | Shared confirmation, two modes | Remove set N? or Change set format? Cancel or commit. |
| WorkoutHistoryScreen | Delete this workout? | Shared by row and summary. Keep workout or permanently delete. |
| WorkoutHistoryScreen | Remove sample workouts? | Debug only. Keep samples or Remove samples. |
| LibraryManagerScreen | Add weekly target / Edit weekly target | Scrollable form with group dropdown. Cancel or Save. |
| LibraryManagerScreen | Add exercise / Edit exercise | Scrollable form with target and format dropdowns. Cancel or Save. |
| ExportScreen | Leave during transfer? | Stay or Leave with interruption warning. |
| ExportScreen | Replace all local data? | Validated counts, optional paused workout and replacement warning. Cancel or Replace data. |

Ten dialog sites. The four anchored popup sites are set format, target group, exercise target and exercise default format. Back/outside dismisses the top popup before the underlying editor. Bodyweight deletion is inline. The Android file picker and keyboard are system surfaces.

## Evidence map

Under app/src/main/java/com/lydicrest/app, MainActivity.kt owns startup, shell, routes and dashboard. Design.kt defines Page. WorkoutScreens.kt covers S02–05 and S11 with SetEditor.kt. ProgressScreen.kt owns S06–07. LibraryManagerScreen.kt owns S08. WorkoutHistoryScreen.kt owns S09–11. BodyweightScreen.kt, SettingsScreen.kt and ExportScreen.kt cover S12–14. TabData.kt supplies shared catalog state. Visual primitives live in Atmosphere, Design, Glass, Motion, SummitFinish, MuscleSection and ProgressIndicator.

The data package supplies the DAO, repositories, seed catalog, sample records, training week, unit conversion, performance and review calculations, set descriptions and file writers. [Default content](references/DEFAULT_LIBRARY.md) includes all original names, alternatives and minimums. Personal library edits can change them.
