# Lydicrest / Highline Switchback
## Continuation brief for the original MagicPath chat

Lydicrest is a local-first Android workout tracker. The user chooses what feels recovered and trains toward weekly minimums. There is no prescribed split or frequency. The question Home should answer is “Where do I still have work left this week?”

**Keep the existing project and preserve the previous revision.** Read this package and wait for the owner's next direction. The anatomy map is the current proposal. Its artwork, callout routing and optional List switch are open for refinement.

## Which files to use

| File | Purpose |
|---|---|
| screens/01-home.png | Current Android Home, rendered with test data. This is the visual baseline. |
| Anatomy-demo.html | Proposed Home. Open locally, scroll below Start workout, try Map and List, then tap a region. |
| anatomy/Weekly-map.svg | Scalable reference drawn from the prototype paths, with illustrative labels. The demo governs interaction and type. |
| anatomy/Anatomy.js and Map.css | Editable React component and styling extract. Pass the active region names, credited count and goal functions, and openRegion callback. |
| List-demo.html | Prior browser baseline with the latest Library controls. |
| Default-library.md | All 37 muscle targets and 53 exercise choices, including inactive entries. |
| native-ui/ | Current Kotlin / Jetpack Compose source excerpts. Use for exact styling and behavior. These files are not a standalone build. |
| screens/ | Additional native test renders of exercise logging and progress. |

The demos are self-contained browser simulations with independent sample storage. Their sample dates and totals can differ from the Android test renders. Never use the demos to store real workouts or import a phone backup. Android is authoritative for persistence, calculations, timers, backup, export and any conflicting behavior.

## Home proposal

1. Retain the crest, date, Settings, animated mountain, weekly count, percentage and Start workout. Keep the four-tab dock. Replace only the long default list below Weekly targets with a front and back figure presented side by side.
2. Show the ten active regions at a glance. On the left, Neck, Chest, Biceps, Core and Lower body point to the front figure. On the right, Traps, Shoulders, Back, Triceps and Forearms point to the rear. A region can shade both figures but gets one label. Check arrow endpoints against anatomy, especially Back, Triceps and Forearms. Keep lines away from letters, percentages and other arrows.
3. Use cool muted graphite at zero, shifting toward Glacier blue as completion increases. Keep percentages readable at 0%, 9%, 99% and 100%. Colour represents credited weekly sets only. It does not represent recovery, pain, readiness or injury.
4. Tapping either a label or its highlighted muscle opens one bottom sheet. Include the region, credited sets / goal, percent, active muscle names, actual sets per muscle, uniform progress bars and exercise options. Close or Back returns to the same position. Reuse the existing sheet and motion. Keep the map uncluttered by showing individual exercises only on demand.
5. Keep Map / List available in the exploration so both versions can be compared. Inactive muscles remain trainable in Library and workout selection. Hide inactive targets on Home. Hide region callouts with no active targets. For an empty plan, direct the user to Library.
6. Use the existing tap, focus and reduced-motion patterns. Aim for 48 dp tap areas and spoken labels with region, percentage and set count. Avoid overlap at 320, 360, 390 and 430 dp and with large text. If necessary propose an accessible fallback without changing the default layout silently.

## Data contract

Weeks start Monday at local midnight. A completed set is credited on its completion date. A muscle's weekly goal is the sum of its assigned exercise allocations. Any exercise for that muscle can fulfill it. Alternatives add zero to the goal. A disabled muscle contributes neither goal nor credit. There is no cross-credit.

For each active muscle use the lesser of actual and goal as credit. Sum those credits for each region and the mountain. Divide by the corresponding active goal and round down to the whole percent. Avoid division by zero. Show raw completed sets in muscle details, History and Progress.

**Example** — Upper chest 6/4, lower chest 6/4, overall chest 0/4 yields Chest 8/12 or 66%. The two extra sets in each completed area cannot cover overall chest. If both views are enabled, the same data must drive both. The SVG illustrates 47/118, including Lower body 11/21 and Traps 4/4.

## Changes since the earlier design handoff

- Library now organizes regions → named muscles → exercise choices. The preset has 118 sets in 30 active targets across 10 regions. Traps are separate. Core and Lower body contain individual targets. Glutes, abductors and other optional entries start inactive. Dedicated Skills is deferred.
- Each configured muscle has a checkbox with its weekly set count. For an unconfigured muscle, Set weekly minimum opens the exercise editor. Keep Anchor and repeated On Home labels out of the UI. Inside Edit target, keep Add muscle type and + Exercise. Avoid duplicate add buttons elsewhere. Choose Alternative or Count toward weekly minimum. The latter requires a positive set count.
- New workout allows ordered region selection and individual muscle checkboxes. No All muscles row. Keep search, picked-last-time hints and the add action. Keep the current workout, previous workouts, timers, pause, resume and finish confirmation.
- Exercise logging retains the last format per exercise. Keep set numbers visually separate from loads, preserve edit, remove and repeat actions, and put session comparisons below set entry. Show Last session and Best session only. Combine as Last & best session when identical. Best uses the strongest comparable set in the latest measurement format, then presents the winning session.
- Progress keeps monthly analytics, training days, group coverage with muscle totals, improvements and exercise trends. History retains session summaries, start and end times, editing and confirmed deletion. Bodyweight and Data & backup stay in Settings alongside units. Preserve all existing data flows.

## Native delivery when requested

Use the dark Glacier palette and type scale in Design.kt. See Motion.kt for timing, Atmosphere.kt and HighlineRidge.kt for the mountain, MainActivity.kt for Home and MuscleSection.kt for existing muscle rows. Use shared components and support Android 8+ with Compose and Material 3. Preserve reduced motion. Avoid animating layout or redrawing the entire screen for one muscle.

Return an editable interactive revision, individually named front and rear muscle paths with stable region IDs, scalable callout anchors, selected and idle states, sheet specs, motion timings, compact and large-text examples, and a short change list. Separate optional alternatives from requested changes. Keep the Android data model, workout history, units and persistence untouched.
