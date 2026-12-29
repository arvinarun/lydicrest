# MagicPath · Lydicrest redesign brief

Design a premium, cohesive mobile experience for Lydicrest, an offline Android strength-training log. A person in the gym needs to start quickly, enter a set one-handed, check their previous performance and continue without losing context. Outside a session they review weekly workload, monthly changes and individual exercises. Prioritize that sequence over decorative effects.

## Reference priority

Use the four original screenshots for visual context. Follow APPLICATION_DESIGN_INVENTORY.md for all 14 views and INTERACTION_REFERENCE.md for the full behaviour contract. CURRENT_DESIGN_SYSTEM.md describes the existing native implementation. The nine muscle SVGs, crest and landscape are supplied. Use the default library for realistic text lengths. Ignore legacy screenshots when setting the current layout. Use fictional values in new mockups.

## What to deliver

1. An editable screen set keyed S01–S14. Keep Home about this week, Progress about change over time, History about finished sessions and Library about managing exercises. Keep the order of the four tabs. Show the top-left crest and Home Settings even though the long Home screenshot omits fixed UI. During training use Current/Previous instead of the main dock.
2. Prototype the six paths at the top of INTERACTION_REFERENCE.md. Cover all ten dialog sites, four dropdown locations and seven set formats. Include selected, focused, pressed, disabled, expanded, empty, populated, incomplete, busy, success, validation, failure and cancellation states where applicable. Preserve immediate saves, ordered selections, timer continuity, confirmation safeguards, unit conversion and historical editing. Keep sample controls debug-only. Use the native Android picker boundary.
3. Create reusable tokens and component variants. Refine charcoal and graphite, espresso depth, warm bronze details, cream typography and subtle glass. Keep the mountain, crest, anatomical line art and compact hierarchy recognizable. Make menus, touch targets, keyboard layouts, numeric inputs and over-target states easy to read. Avoid excessive stacking, strong glows and distracting motion.
4. Demonstrate press/release, interruptible expansion, active indicator travel, anchored popup and modal dismissal. Show a perceptible slow warm lighting pass with static reduced-motion fallback. Provide durations, curves, offsets, layering, cancellation and re-entry behaviour. Avoid costly live filters. Prioritize immediate input.
5. Provide exportable SVG and raster assets, editable components, state diagrams and handoff specs in dp/sp with light/opacity values. Include compact and wide phones, large type, accessible focus and 48 dp touch targets. Mark new ideas separately. Map proposed layouts back to screen IDs and controls so omissions are visible.

The existing Kotlin / Jetpack Compose project remains the implementation target. Any generated React, HTML or other code serves as a design reference. Export it where supported alongside framework-independent specs. Do not introduce accounts, payments, analytics integrations, new training features or changes to persistence.
