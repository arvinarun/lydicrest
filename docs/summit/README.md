# Lydicrest · Summit interaction handoff

Target 1.0.0-rc2 · Android 26+ · Jetpack Compose / Material 3 · existing Kotlin package com.lydicrest.app

[Editable file](https://www.figma.com/design/HBvqh3W8ELsep0HR6uX5AH) · [Home flow](https://www.figma.com/proto/HBvqh3W8ELsep0HR6uX5AH?node-id=3-834&starting-point-node-id=3%3A834) · [Exercise flow](https://www.figma.com/proto/HBvqh3W8ELsep0HR6uX5AH?node-id=3-1475&starting-point-node-id=3%3A1475)

## Scope and walkthrough

The requested scope covers finish, legibility, feedback and continuity. The Summit components are integrated into the app. Device verification and visual sign-off are pending. The existing storage schema is unchanged. No new functionality, dependencies, permissions or migrations are needed. The app remains authoritative for copy, order, actions, scrolling, calculations and every data state. Sample dates, sets, counts and names are illustrative.

- Start at 01. Watch the warm light move across the existing ridge once. Press Start workout and release to open 07. Back returns to Home. Tap Chest to reveal the first target, then tap the header again. Switch between all four dock destinations. Scroll the Progress calendar inside its viewport.
- Start at 08 for a separate saved exercise. Tap Weight + reps. Tap the current choice or the area outside to dismiss. Choose Reps only to open Change set format. Cancel restores saved values. Change format previews an empty draft with completion disabled. Restart the flow to replay.
- These are focused prototypes. Other rows, data entry, real scrolling outside Progress, timers, settings, destructive actions and other menu choices are visual context. The expanded Chest example shows the first target only. Keep every target and the full library in code.
- The two starting points, 11 screen states and 3 press states are editable. Figma uses ease-out, smart animation and dissolves as approximations. The native timings below take precedence. Do not implement duplicate screens, press navigation, delayed data changes or whole-tab crossfades.

## Visual specification

The mountain supplies depth. Keep the reading plane matte. Use a cool translucent panel to separate muscle diagrams from charcoal, a warmer floating dock with a recessed active tab and a fine top reflection. Keep the selected check and the destructive warning visible independently of colour.

| Role | sRGB or dimensions | Application |
|---|---|---|
| Ink / graphite | #131416 / #1B1C1F | Canvas and fallback surface |
| Oat / Mist | #E1D2C2 / #C9BEB6 | Main and supporting text |
| Cream / Latte | #FFF5E9 / #E8CDB1 | CTA, crest / captions and secondary actions |
| Amber / bronze | #E4B88C / #C69C78 | Progress, active icons / rail accent |
| Panel | #343437 at 65% → #242426 at 48% | Vertical, radius 24, rim 10.5%, flat |
| Dock | #413D3B at 96.5% → #2C2929 at 98% | Radius 20, rim 19%, inset 4, selection #1D1A19 radius 16, accent 28 × 2 |
| Primary | #746458 → #68594F | Minimum 52 high on Home, pill, rim 21%, Cream text |
| Menu | #29282B / #40352E | Radius 20, rim 18%, 8 inset, selected row radius 13, checkmark and label, 48 minimum row |
| Dialog | #343031 → #242326 | Radius 28, rim 17%, 24 padding, platform modal dim, Figma scrim #08090A at 70% |
| Input | Ink at 65%, Mist label | Radius 14, 1 dp outline, 2 dp Amber focus, native error colours and supporting text |
| Elevation | 0 dp panel, CTA and dock | Native popup and dialog shadow only. No extra blur, tonal wash or nested shadows |

Rim = inside 1 dp vertical Cream stroke. Multiply the listed opacity by 1, .42 and .22 at positions 0, .5 and 1. Keep the disabled Material container and content colours. Clip ripple to the same shape. Give keyboard focus a visible 2 dp Amber outline on dark surfaces and Cream on Mocha. Keep labels visible when filled. No static sample values as placeholders for user input.

Use Design.kt typeScale and forms. Default platform sans (Roboto in Figma), italic platform serif for the wordmark (PT Serif Italic in Figma because Noto Serif Italic was unavailable). No font download. Sizes in sp, line heights included. Wordmark 39/46 tracking −1.35, weekly count 50/54 tracking −2, page 29/36 tracking −.6, section 21/28 medium, title 17/23 medium, body 16/24 and 14/21, detail 13/19, action 15/20 semibold, caption 11/16 medium tracking 1, dock 12/16 medium. Preserve system font scaling. 

390 × 844 is a reference viewport at 1×. Use dp and actual system insets. Spacing scale 4, 8, 12, 16, 20, 22, 24, 32. Home gutter 22, other pages 20, row gap 8–12, major sections 16–24. Keep content max 720, dock max 600 with 12 horizontal and 8 bottom padding plus navigation inset, session rail max 420. Maintain 48 dp minimum hit areas, allow wrapping and vertical growth. Let menus flip above the anchor when the IME limits space. Keep Scaffold and lazy scrolling.

## Interaction contract

Use Motion.kt glide = cubic-bezier(.2,.72,.26,1). Timings in ms. Start on the event, retarget from the rendered value on interruption, never await animation before dispatching an action.

| Component | In | Out / interrupt |
|---|---|---|
| Fluid buttons | 45 to scale .982 × .975, y +.8 dp | 120 back to 1 and 0. Cancel on drag. Hover depth −.24 times pressed depth. Keep ripple |
| Dock / SessionTabs | 155 translate one slot per index delta, RTL aware. Press .975 for 45 | 105 release. Keep sharedPosition for session. Active tab tap stays put |
| Page | Swap content immediately. Header opacity 175, Home 1, secondary .32 | No horizontal slide or stacked outgoing list. Preserve SaveableStateProvider |
| MuscleSection | Top-anchored expand 180 + fade 95, chevron 0→180° over 155 | Shrink 140 + fade 65, reverse rotation. Keep expanded semantics |
| Menu | Native anchored popup, target 130 fade and .97→1 from anchor | 90 fade. Restore trigger focus. No second entrance wrapper |
| Dialog | Native modal, target 110 fade, optional scale .985→1 | 100 fade. Back and outside follow current dismiss rules. No delayed confirm |
| Input / row | Immediate focus, 90 colour response. Material indication on selectable row | 120 settle. No scaling the entire editable form |
| Data | Keep startup placeholder threshold 140, weekly dial 285, monthly rings 320 | Reserve chart bounds while waiting. Never blank existing data for animation |

Native popup and dialog durations can differ by Android version. Retain platform transitions when exact timing would require rebuilding those controls. Respect system duration scale through Compose animation APIs. With motion disabled, use final states immediately, stationary photograph, constant light at phase .5 and no parallax. Leave focus, ripple or equivalent static feedback, TalkBack state and error cues intact.

## Integration order

All paths below are relative to app/src/main/java/com/lydicrest/app. [Production SummitFinish.kt](../../app/src/main/java/com/lydicrest/app/SummitFinish.kt) supersedes the original sample in this directory. Do not copy the sample over it. It uses existing internal colours. No new rendering library.

1. **Atmosphere.kt**. Keep the IO decode, Crop and the clipped 310 dp container. Use the existing R.drawable.summit and R.drawable.crest. Add SummitLight(Modifier.align(AbsoluteAlignment.TopLeft)) { if (motion) glide.transform(drift.value) else .5f } as the last child of the photo container above the mask and below all controls. Keep physical top-left alignment even in RTL. Mask stops at 0/.25/.52/.95 with Ink opacity .69/.12/.79/1. Light is a single 340 × 208 dp ellipse at y 4, x −106 → −34, #FFBF84 at 19% centre fading to transparent. It follows the existing 8500 ms glide once. Figma uses a 250 ms start delay for inspection only. Do not start another timer. Keep the scaled photo at 1.055, existing slight drift and scroll attenuation over 110 dp, capped at −32 dp and 76% attenuation. Freeze progress off Home, when the activity pauses or the header is offscreen. Resume for remaining duration only. Use lifecycle and a derived visibility Boolean, never scroll pixels as effect keys. Read phase inside graphicsLayer. Keep the light on the left, behind the crest and away from body text. If contrast fails, darken the local mask first.
2. **Design.kt / MuscleSection.kt**. Replace only Panel's background with Modifier.fillMaxWidth().summitSurface(SummitFinish.panel). Retain cached paths, ratio overflow, list keys and click semantics. Preserve all category children. Keep LedgerRow flat. Reuse in Progress, Home and Library. Retain History durations and the seven-column calendar. The desktop proof crops long lists.
3. **Glass.kt / MainActivity.kt**. Change the dock branch to Modifier.summitSurface(SummitFinish.dock, 20, .19f) after clip and before padding. Retain the existing rail for units and session tabs, role, interaction sources, hit boxes and selection calculations. Change only the drawn indicator and tint. Use the existing crest and Canvas glyphs. Keep state holders above the page switch.
4. **Motion.kt**. Reuse pressDepth. For enabled primary buttons apply summitSurface(SummitFinish.primary, 999, .21f) after pressDepth, set the enabled Material container transparent and preserve Material disabled colours. The pill radius clamps to half height. If the resulting ripple clips incorrectly, retain the solid Mocha button. Keep outlined and text buttons flat.
5. **SetEditor.kt / LibraryManagerScreen.kt**. Keep DropdownMenu, DropdownMenuItem and selected check. Set containerColor, shape and border, plus selected-row background. Preserve every option and pending confirmation. Compare sessions in WorkoutScreens.kt can use the same AnimatedVisibility timings as MuscleSection for the read-only block. Do not animate disposal of live draft fields.
6. **WorkoutScreens.kt / WorkoutHistoryScreen.kt / ExportScreen.kt**. Keep AlertDialog, focus containment, Material error colour and existing handlers. Apply the dark high surface and radius. A solid #302B2A is the approved-scope fallback where the native API accepts only Color. Preserve transfer guards. Apply shared button and surface refinements to BodyweightScreen.kt and SettingsScreen.kt without route changes.

## Alternatives and verification

Preferred treatment is a one-pass localized light plus a shaded rim. A static midpoint light with the same mask is the low-power alternative. A solid #363230 dock with the same selection is the fallback for compromised contrast. Continuous loops, live blur, new gestures, fonts, haptics, custom modal hosts and new screen transitions are outside scope and require separate review.

The proof uses a downsampled copy of the existing summit, imported crest and muscle paths, dock glyphs and reusable header, primary and dock item components. Use the original Android assets at runtime. No cloud image URLs. The history, calendar and exercise data are design fixtures only.

Verified in authoring: frame and interaction counts, text family check on initial screens and selected Figma renders including Home, open Chest, menu, dialog, updated Progress, pressed button and draft. Figma Starter quota interrupted final screenshot review. No live playback or Android performance result is implied.

Before merging, run assembleDebug, lintDebug, testDebugUnitTest and connectedDebugAndroidTest with the project's supported Gradle/JDK/SDK. Check at widths 320, 390 and 600 dp, 1× and 2× font, RTL, keyboard open, TalkBack and animation scales 0 and 1. Rapidly alternate tabs, drag off buttons, toggle groups mid-transition, rotate a draft, dismiss a popup, cancel then confirm a format change using test data. Verify scroll restoration, previous sessions, validation, delete confirmation and backup flows. Compare frame timings on the same physical device and release-like build before and after. Inspect 10 tab cycles and a long list fling. Reject regressions in missed-frame rate or p95 frame time. Verify idle rendering settles after the light ends and no ambient work runs in background. Check normal text contrast ≥4.5:1, large text and controls ≥3:1 at both light endpoints. If needed disable the light before changing the workflow.
