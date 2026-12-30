# Lydicrest / Highline
## Continuation brief for the existing MagicPath project

Please continue the original Lydicrest Highline design in this conversation. The Android app has moved ahead of the original export. Use this update as the baseline for the next design pass. First reconcile the existing project with the changes below, then wait for my next design direction. Keep the previous revision available. Preserve unaffected interactions, animation and data semantics.

### How to use this package

1. Read the changes below before opening the original project. They supersede conflicting details from the original Highline export and all earlier design inventories.
2. Use the numbered PNGs in **screens/** for current native layouts. They are Android Compose renders from isolated Robolectric tests at 400 × 860 dp, 2× density, Android API 34. They use synthetic training records. System bars, elapsed times, dates and animation frames are illustrative. A “Sample” suffix identifies test records only.
3. Open **Demo.html** in a browser for interactive exploration. Start a workout, select Chest, add Weighted dips, open Compare sessions. Try Library → Chest → Edit target → Exercises. The browser uses its own example records and browser storage. It is a prototype. Android owns real persistence, timers, calculation rules, system back, file pickers and restore. Never import personal training files into the design prototype.
4. For precise values, see **native-ui/**. These are selected Kotlin UI sources for reference, not a standalone build. **Default-library.md** lists the original stored target names and exercise alternatives for realistic examples. Use the numbered headings below when displaying them. If only this brief is available, it contains the essential design and behavior requirements.

## Product in one minute

Lydicrest is a local-first strength training log. I built it around weekly minimums because a fixed split did not always fit my schedule or how recovered I felt. I decide which muscles feel ready and use the weekly totals to see what needs attention. The app tracks work. It does not calculate soreness, prescribe recovery or schedule a split.

A muscle group contains targets. Each target can have one exercise or several alternatives sharing one weekly minimum. For example, two sets of flat dumbbell press and two of machine press together complete one four-set target. The starting library has 9 groups, 32 targets, 43 exercises and 111 weekly sets. All values come from data. Weeks start Monday at local midnight. A valid completed set counts on its completion day. An unfinished input row contributes nothing.

## Changes since the original Highline design

| Area | Current behavior to carry forward |
| --- | --- |
| Home | Only Start workout sits between the mountain and Weekly targets. Bodyweight and Data & backup moved to Settings as ordinary settings rows. Back from either returns to Settings. Exports live under Data & backup. |
| Mountain | The moving sky extends beyond the visible frame before cropping so the upper-right light has no hard moving edge. Keep the original moon, ridge, trees, flag, glowing waypoint, dotted route and animated completed trail. |
| Percentage | Remove the outlined box. Below the waypoint, center a small two-tone peak emblem with a bold percentage. Keep the label clear of the circle at both ends. The marker stops at the summit. Real totals may exceed the goal. Show a dash for a zero goal. |
| All targets | **Every** category gets a number within its muscle group, even when it has several alternatives or a custom name. Chest has Target 1 · Anchor, Target 2, Target 3. Back restarts at Target 1 and includes Target 3 · Skill. Never renumber just the filtered results. |
| Naming | Use those labels on Home, Library, workout picker, exercise breadcrumb, session rows, report and target selector. Keep real exercise names on their own lines. Keep original category names editable and searchable and preserve historical snapshots. Numbers are presentation labels, never IDs. |
| Weekly bars | Use the same muted Glacier fill for every group and nested target, including completed and over-goal states. Only length changes. Retain the exact numeric count when over goal. |
| Progress | The top card now analyzes the selected month itself. Keep the same three columns, colors and daily chart. Replace previous-month heading and signed differences with Training overview · [month year], peak sets in one day, distinct workout days and mean minutes per workout. Previous-period context still belongs in the deeper Groups and Improved views. |
| History | Remove Sample tools and sample-management actions. Keep existing records. Each compact session card has a month/day tile, year and start time, muscle groups, sets, elapsed duration, View summary arrow and a separate delete control. This also applies to Previous within a workout. |
| Report | Show actual start and end time. Include both dates across midnight. Elapsed training time excludes pauses. Group results use anatomy art, saved-set count, weekly before → after, exercise labels and individual numbered set results. Show empty groups honestly. Preserve records, edit and delete. |
| Library | Expanded rows show exercises as text. Remove repeated Edit buttons and the standalone + Exercise under each target. **Edit target → Exercises** contains the existing exercise rows, each tappable to edit, plus + Exercise to add. Closing the exercise editor returns to the target editor. Keep target creation, flags, minimum, group, exercise reassignment and default format. No Archive control. |
| Exercise picker | Beneath the target progress bar show Picked last time. Identify the previous choice when alternatives exist. Keep a visible plus on every selectable exercise, including that previous choice. |
| Last session | Replace the inline string of sets everywhere with one shared panel. Title and previous date above ordered set tiles. Each tile has SET 01, SET 02, etc., exact load and result, and a short relative bar. Compare sessions opens below the tiles. Keep previous values read-only and separate from current saved sets. |

### Last session and mountain details

- Use the last prior session containing completed sets for that exercise. Preserve set order and recorded units. Example tiles show +27 kg × 10, +27 kg × 9 and +27 kg × 8. Their bars fill 100%, 90% and 80%. Bars encode reps or seconds relative to the largest value of that kind in that session. Never compare seconds with reps or use load as bar length.
- Use one to three columns depending on width and text scale. Wrap extra sets to further rows. Tile radius 12 dp, horizontal padding 8 dp, vertical padding 10 dp, 6 dp column gaps, 7 dp row gaps. Label 11/14 sp, result 13/18 sp semibold, rounded 4 dp bar. No previous sets shows a simple empty message. Expanded comparison retains best results and up to three recent sessions.
- Mountain baseline 400 × 270, scaled with the layout. Percentage row starts 16 dp below the marker center with a 17 × 14 dp peak, 4 dp gap and 16/19 sp bold text with subtle shadow. Keep it readable at 0%, partial, 100%, over goal and no target. See Atmosphere.kt and HighlineRidge.kt for paths and clipping.

## Screen and interaction map

**Main navigation** — Home, Progress, History, Library in that order. Preserve the indicator, selected icon and label, independent scroll positions and expanded state. Settings opens from Home. Detail screens use contextual Back. A workout has its own navigation.

**Home → New workout** — Show the date, crest, weekly mountain, set total and editable goal derived from the library. Expand a group using its chevron to see numbered targets and alternatives. Start workout leads to ordered multi-selection. Disable Start with no group selected. Reflect the selected count.

**Current / Previous → exercise** — Keep elapsed time, pause/resume, saved sets, completion count, exercise picker by group, search, Previous workout browsing and Finish workout confirmation. Opening an exercise gives it focus. Back returns to the exercise list. Keep Add first set, Add set, Repeat last set, edit, delete, change format confirmation, remove exercise and Complete exercise. A completed exercise can be revisited. Preserve an active workout across interruptions.

**Set inputs** — Weight + reps, added weight + reps, weight + time, pin/level + reps, pin/level + time, reps only and time only. Show applicable fields, machine label, numeric keyboard, unit selector and validation. Respect kg/lb per set. Protect entered values when changing format. Keep the focused field reachable above the keyboard.

**Progress** — Previous/next month and This month. Prevent navigation into future months. Show daily set volume for elapsed days in the current month or the full past month. Under the summary keep Days with training calendar, Groups with muscle coverage, Improved with like-for-like bests, exercise search and six-month trends, best logged and session detail. A day with a finished workout and a day with completed sets can differ. Handle zero data, no comparison and no search results.

**History → workout summary** — Allow opening, editing and deleting finished sessions. Confirm deletion, explain that associated sets are removed, and refresh affected totals. Preserve the original session times when correcting records. Keep the empty state and return path to the originating screen.

**Library** — Search exercise and target names, filter by group, expand muscle rows and keep exercise/target counts. Use the nested editing flow above. Add and edit remain real actions. Preserve dismissal, validation and long custom names.

**Settings** — Default kg/lb affects future entries. Bodyweight supports logging, review, editing and confirmed deletion. Data & backup offers full JSON backup, validated restore preview and explicit replacement confirmation, Excel workbook, workouts CSV and bodyweight CSV. Only JSON restores the full app. Keep the unencrypted-file warning, busy, cancel, success, error and retry states.

## Current design and motion

Retain Highline’s dark Glacier appearance. The old brown/green mountain photograph, handwritten screenshots, frosted pills and earlier dashboard layouts are obsolete. The current app uses a vector landscape, thin line anatomy, cool muted surfaces, clear numeric hierarchy and a bottom bar with a sliding indicator.

| Role | Values |
| --- | --- |
| Ground / surface / wash | #141618 / #1E2124 / #2B2F33 |
| Text / muted / action | #F3F6F9 / #BFC8CF / #C4D6E4 |
| Slate / blue / trail | #506478 / #9CB3C7 / #E0EDF5 |
| Rule / track / weekly fill | #3B4146 / #3C3E41 / #A6C1D6 |
| Workouts / minutes / destructive | #B6D5C4 / #D8BED5 / #FF9A8F |
| Type | Android sans-serif, tabular numbers, monospace eyebrows. Bold headings 36/39, 23/27 and 18/22 sp. Body 16/23, supporting 13/20, action 15/20 semibold, eyebrow 11/16 bold with 1.3 sp tracking. |
| Layout | 21 dp side gutters, 14 below 366 dp. 24 dp bottom content padding. Radius scale 13, 17, 24, 26 dp. Allow text expansion, system insets and 48 dp interaction targets. |

**Motion contract** — Default cubic Bézier (0.2, 0.8, 0.2, 1). Press to 97% over 55 ms and release over 180 ms. Expand from the top over 260 ms with 180 ms fade and 240 ms chevron rotation. Selection indicator travels for 260 ms. Menu enters over 180 ms with 9 dp travel, exits in 120 ms. Dialog content enters in 300 ms, scrim in 200 ms, dismisses in 150 ms. The ascent draws over 800 ms. Three sky layers reverse smoothly over 6, 5 and 4 seconds per direction while visible and resumed. The launch sweep takes 320 ms. Preserve reduced motion and immediate input during tab switches. Check Motion.kt, Atmosphere.kt and Glass.kt for exact behavior.

## Next MagicPath delivery

Keep working in the same project. Apply only the changes I request next. Carry shared changes through every instance, including secondary screens and dialogs. If a proposal changes a workflow or calculation, show it separately for approval. Keep existing alternatives, timestamps, measurements and destructive confirmations.

Return an interactive revision with named reusable components, state variants, motion specs and exportable vectors. Include a short change log against this baseline and a screen-to-component map for Kotlin / Jetpack Compose / Material 3, Android 8+ (API 26). Check compact phones, larger text, long labels, empty and populated screens, keyboard visibility, reduced motion and rapid tab switching. Keep Room and native storage behavior intact. Flag any unsupported effect before substituting it.
