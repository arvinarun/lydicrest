# Lydicrest · Current design system

The four phone captures show a misty mountain header, a warm italic wordmark, cream lettering, dark illustrated cards and a floating coffee-grey dock. The screenshots show handwriting-like text. The Android source requests system families and contains no custom font asset. Device font substitution is possible. Use the photos for mood and the code values below for implementation. The long Home capture excludes the fixed crest, Settings and dock.

## Native tokens

| Role | Current value |
|---|---|
| Base | Ink #131416, surface #1B1C1F, variant #39393B |
| Containers lowest → highest | #131416, #211F20, #262629, #302B2A, #393332 |
| Text | Oat #E1D2C2, secondary Mist #C9BEB6, Cream #FFF5E9 |
| Accent | Amber #E4B88C, Latte #E8CDB1, Mocha #68594F, tertiary #E49E73 |
| Containers | Primary #58351F, secondary #4D3A30, tertiary #482C23. Foreground Cream |
| Outline | #9C8F84 and #39383A. Ledger divider Cream 9.5%. Destructive actions inherit Material dark error |
| Panel | Vertical #343437 at 65% → #242426 at 48%, radius 24, rim 10.5% |
| Primary | #746458 → #68594F, pill, rim 21%, Cream label. Home action minimum height 52 |
| Settings | #39383A at 95% → #222225 at 93%, radius 24, rim 16% |
| Dock | #413D3B at 96.5% → #2C2929 at 98%, radius 20, rim 19%. Recess #1D1A19 radius 16 with bronze #C69C78 stripe 28 × 2 |
| Session and unit rails | #0C0D0F, transparent selected fill, Amber stripe, Latte active text. Mist inactive |
| Menu and dialog | #29282B radius 20 rim 18%, selected #40352E radius 13 with check. Dialog #302B2A radius 28 rim 17%. Native shadow and dimming, zero tonal elevation |
| Rings | Days Amber, Groups Latte, Improved #C9A298. Track #484445, 5 dp stroke, round cap, up to 94 dp, 22 × 2 selection line |

Each rim is a 1 dp vertical Cream stroke at the listed strength, then 42% and 22% of it. Glass depth comes from translucent fills, edge lighting and the photo. There is no continuous live blur. Generic theme radii 14/14/20/24/28 dp. Outlined inputs use Material focus, labels, error and supporting text.

## Type and layout

Type in sp as size/line height. Wordmark serif italic 39/46 with −1.35 tracking. Weekly count 50/54 at −2. Regular sans headlines 34/41, 29/36 and 24/31 at −1, −0.6 and −0.4. Titles 21 medium and 17/23. Body Material large/24, medium/21, small 13/19. Label 12/16, actions 15 semibold, uppercase captions 11 at +1. Timer monospace, compact in Amber.

- Respect system bars and IME. Top crest 30 in a 48 dp bar with 20 dp side padding. Content caps at 720 dp. Home has 22 horizontal, 14 vertical, 8 item gap. Other lists typically use 20 padding, 12–16 gaps. Subsections use 4–8 gaps.
- Dock max 600, side inset 12, bottom 8 plus navigation inset. Rail padding 4, equal tabs min 48 tall, glyphs 22, gap 4. Session rail max 420. Crest is Home. Progress is bars, History a clock and Library three strokes. Direction mirrors for RTL.
- Muscle header padding 14, gap 12, 52 × 80 mirrored line figure with Amber focus. Chevron 22. Read-only rows min 42, actionable min 52, radius 13. Weekly tracks 5 dp with Latte overflow. Home dial 106, 60 ticks, inner overflow marks, percentage or dash. Calendar cells min 30, trend bars min 48 with horizontal scrolling.

## Current motion

Shared glide cubic-bezier(.2,.72,.26,1). Durations in ms. Main page swaps are immediate. Native Material menus and alerts use platform transitions. No fixed custom menu or dialog timing.

- Press 45 to scale .982/.975 and move down .8 dp, release 120. Hover uses −.24 of pressure. Focus rim 2. Tab press .975 over 45, release 105, tint 120, selector translation 155. Keep interaction targets stationary.
- Chevron 155, content expands from top 180 with 95 fade, closes 140 with 65 fade. Shared by muscle sections, comparison and weight editing. Sample tools and result-list toggles are conditional. Weekly bar 255, dial 285, monthly arcs 320.
- Existing summit.png is cropped into 310 dp, scaled 1.055. Ink mask at 0/25/52/95% height with 69/12/79/100% opacity. Header visibility 175 to full on Home or 32% elsewhere. Scroll through 110 dp reduces alpha by up to 76% and lifts the header up to 32 dp.
- One 8.5 second phase drives photo drift and a 340 × 208 light from x −106 to −34 at y 4, #FFBF84 at 19% fading to clear. Pauses off Home, past the visible threshold and outside resumed lifecycle. With animations disabled, keep the light centered in its travel and suppress drift and parallax. No endless wallpaper loop.

## Opportunities for the next design

Keep the mountain silhouette, crest, muscle illustrations, dark base and restrained warmth. Improve numeral clarity under custom system fonts, dense set editing with a keyboard, visibility of secondary states, and contrast at the brightest part of the photo. Show overflow, long names and empty rings explicitly. Make motion perceptible without delaying taps. These are future design goals.
