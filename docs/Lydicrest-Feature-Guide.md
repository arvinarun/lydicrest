# Lydicrest · Feature field guide

The most useful question Lydicrest can answer is “What can I train today that will be harder to fit in later?” Start with the weekly targets you already have. Add only the context needed for the next decision, such as equipment access, time and what feels ready. Keep every recommendation optional and explain it in one sentence.

## Where I’d start

These rankings reflect fit with flexible weekly training, recurring usefulness, effort for the lifter and the risk of misleading them.

### 1. Where did my sets go? (#25)

Tap a percentage to see a receipt of completed sets, credited sets, surplus, excluded drafts and the exact cap applied. Start here. It uses records the app already owns and makes every planning recommendation easier to trust.

**Test**  Show a week with six upper-chest sets, two lower and none overall. Can someone explain 8 logged, 6 credited and 6 remaining without help?

### 2. Last chance this week (#1)

Show which targets have only one realistic opportunity left based on remaining gym days, available equipment and your own exclusions. Let the user leave them unfinished. The clearest reason to choose Lydicrest over a fixed split. Rank options by scarcity of future opportunities and let readiness veto them.

**Test**  Give someone two gym visits, one with cables. Does the recommendation protect the cable-only option without insisting on it?

### 3. Station occupied (#37)

Park an exercise, choose a same-target alternative or reorder the next two movements. Remember the original station and any saved sets. A frequent real-world interruption becomes one reversible action. Link directly to alternatives already in the Library.

**Test**  Block a station after two sets. Confirm those sets survive a switch and no weight carries across an incompatible machine.

### 4. Two-layer anatomy (#13)

Switch between weekly completion and the last readiness you personally reported. Use distinct patterns, timestamps and an unknown state. The Alpine map becomes a decision surface. A complete muscle can still feel ready and an incomplete one can feel sore.

**Test**  Ask a user to find one under-target region they marked ready. Check that they can distinguish unknown from recovered.

### 5. Two versions of today (#2)

Preview a short and a full session side by side. Show the weekly gaps each leaves behind before starting either. A small choice is easier to evaluate than a generated program. Let the user see exactly what each version covers.

**Test**  Compare 25 and 50 minutes. Keep one pinned exercise and explain the first item dropped.

### 6. Leave by 7:15 (#49)

Show likely finish time using recent set durations, rests and station changes. If time slips, offer a shorter plan for approval. A leave-by time reflects the actual constraint. Start from a user estimate and show a range until enough sessions exist.

**Test**  Compare predicted and actual finish times for ten sessions. Report median error and the worst miss.

### 7. Gym passports (#38)

Save seat, pin, handle, stack numbering, units and an optional photo per machine. Recall the correct setup when you return. Remembering the right settings can save attention before every working set. Pair with separate records when machines differ.

**Test**  Use two cable stacks with identical printed numbers. Check recall at each gym and verify that records remain distinct.

### 8. A separate Skills trail (#85)

Track dragon flags, muscle-ups and other skills outside the weekly set denominator. Link optional supporting exercises without auto-credit. Gives dragon flags and muscle-up practice a home without distorting the weekly minimum system.

**Test**  Log three attempts and a supporting pull exercise. Only the explicitly logged strength sets should affect Home.

### 9. Matched workouts (#73)

Find past sessions with the same key exercises and similar order. Explain matches so a shorter session never looks like a failed longer one. Make History answer whether this session was actually comparable. Begin with exact exercise and equipment matches.

**Test**  Mix two machines and two exercise orders. Explain why each candidate was included or excluded.

### 10. Backup rehearsal (#121)

Validate an export by loading it into isolated temporary storage. Compare workouts, sets and relationships without touching the live database. For a local-first product, confidence in recovery of records is part of the product experience.

**Test**  Test a good backup, a truncated copy and a file with missing relationships. The live database must remain unchanged throughout.

## One Thursday at the gym

Imagine Thursday with 28 minutes free. Upper chest is 6/4, lower chest 2/4 and overall chest 0/4. That is 8 sets logged and 6 of 12 credited. The user marks chest ready, has access to dip bars today and expects only a flat bench on Saturday. Their Library has no lower-chest alternative available Saturday. Lydicrest could say “Two lower-chest sets fit today. Your next gym has a flat bench for the remaining four overall sets.” If the bars are busy, offer the configured high-to-low fly if the cable is available. If the user marks chest sore, remove that suggestion and show the shortfall without a warning or catch-up demand. The numbers illustrate the user’s plan, not a prescribed dose.

## Design boundaries

### What already works

Keep the Alpine mountain, anatomy map and list, configurable weekly minimums, alternative exercises, previous and best sessions, set logging, history, trends, bodyweight, export and restore. These are the baseline. Each numbered proposal adds a decision, capability or safeguard. Some ideas are alternatives to each other.

### First test the arithmetic

Try #25 and #26 on paper with a real week. Every credited set belongs to one active muscle. Show surplus and inactive work separately. Keep indirect exposure (#28) informational. Changing a view must never edit the log.

### Then test one gym visit

Try #37 with one occupied station and #13 with one muscle marked unavailable. Let the lifter undo either choice. Only ask for gym profiles (#38) if people repeatedly choose the same substitutions. No GPS is needed.

### Then test the week

Combine #1 and #2 after the user has entered future gym windows. For each unfinished muscle, find the windows with at least one suitable exercise. Flag zero or one opportunity. If several muscles compete for the same ten minutes, show the conflict. Without a schedule, offer today’s options and skip predictions.

### Keep the gym fast

The default path to save a set should require no new taps. Prefer optional controls in existing surfaces. Keep timers and logging available offline. Calculate comparisons outside animation frames and refresh on relevant edits. Benchmark on the same phone with a long history before accepting added visual work.

### Avoid false precision

Keep recorded sets, self-reports and estimates visually distinct. Missing feedback means unknown. Never turn soreness, a wearable score or a camera angle into medical clearance. A comparison needs its sample size, matching conditions and an option to inspect the original sessions.

### Protect the record

Treat plans as drafts and old workouts as facts. Preview every bulk change. Try #121 before any future import or migration work. Use copies for tests. Camera, microphone, watch and sharing proposals are opt-in experiments with a usable offline fallback.

### What I would leave out

Skip mandatory streaks, public strength rankings, default cloud uploads and an always-on AI coach. They add pressure, privacy costs or latency without helping the lifter choose the next useful set. The 144 ideas are a menu, not a backlog commitment.

## 144 proposals

A = shortlist · B = useful extension · C = experiment. S / M / L indicate relative implementation effort.

### Planning a week without a split

- **#1 Last chance this week** (A / M) — Show which targets have only one realistic opportunity left based on remaining gym days, available equipment and your own exclusions. Let the user leave them unfinished.
- **#2 Two versions of today** (A / M) — Preview a short and a full session side by side. Show the weekly gaps each leaves behind before starting either.
- **#3 Plan backwards from Friday** (B / M) — Reserve an exercise you want to do later. Show which choices today overlap that reservation without locking either day.
- **#4 What if I miss a day?** (A / M) — Remove one future gym window in a sandbox and see the smallest change that restores coverage, or an honest shortfall.
- **#5 A week with slack** (B / S) — Highlight goals that still have several workable slots so one missed session feels manageable.
- **#6 Protected priorities** (B / S) — Pin one personal priority for the next four weeks. Put it ahead of low-priority catch-up work when time is scarce.
- **#7 Time budget for a target** (A / M) — Before raising a minimum in Library, estimate the extra weekly minutes using your own comparable sessions and show the sample size.
- **#8 Floor, preferred, optional** (B / M) — Separate the minimum you count from a preferred range and optional extras. Preserve the current mountain summit at the minimum.
- **#9 Travel week overlay** (B / M) — Borrow a different gym and schedule for a date range. Automatically return to your regular settings afterward.
- **#10 Two plans, one history** (B / M) — Compare a proposed plan against the last six weeks without rewriting old targets or percentages.
- **#11 Week bridge** (B / S) — On Monday show recent work from the previous seven days alongside the reset. Carry context across the boundary without carrying set debt.
- **#12 Plan by constraints** (C / L) — Let users specify hard rules like two stations maximum, no floor work and a 30-minute exit. Explain exactly which rule prevented a fit.

### Readiness and personal feedback

- **#13 Two-layer anatomy** (A / M) — Switch between weekly completion and the last readiness you personally reported. Use distinct patterns, timestamps and an unknown state.
- **#14 Check only what matters** (A / S) — Ask about the two or three muscles relevant to a proposed session. Leave every other region unknown.
- **#15 Warm-up checkpoint** (A / M) — Let one familiar warm-up feel easier, normal or harder. Offer keep, change or skip without adding a working set.
- **#16 Last time I felt like this** (B / M) — Retrieve sessions with similar self-reported energy and local soreness. Show what you chose and how it went.
- **#17 How did that choice age?** (B / S) — At your next visit, ask one optional question about a previous exercise choice. Surface repeated regrets privately.
- **#18 Readiness expires** (B / S) — Fade old check-ins to unknown after a user-selected period. Never quietly convert elapsed time into a ready label.
- **#19 Separate motivation from fatigue** (B / S) — Offer different choices for low enthusiasm, low time and feeling physically tired. Avoid combining them into a single score.
- **#20 Movement veto** (B / S) — Temporarily hide a movement or grip across suggestions while keeping it in history. Let the user decide when it returns.
- **#21 Recovery diary** (B / M) — Plot reported soreness and return to usual performance on different tracks so their disagreement stays visible.
- **#22 Calibration journal** (C / M) — Occasionally compare pre-session predictions with post-session reactions to see where your own judgment is most useful.
- **#23 A reason to stop** (B / S) — Allow done for today with an optional private reason. Close the workout without prompting users to chase remaining sets.
- **#24 Outside workload** (C / M) — Log climbing, sport or manual work as context on the map without inventing strength-training set credits.

### Weekly accounting and anatomy

- **#25 Where did my sets go?** (A / S) — Tap a percentage to see a receipt of completed sets, credited sets, surplus, excluded drafts and the exact cap applied.
- **#26 Preview the next set** (A / S) — Preview both actual and credited totals before choosing an exercise. A seventh upper-chest set can be valuable while adding zero weekly credit.
- **#27 Unfinished anatomy only** (B / S) — Dim complete regions and keep the remaining labels in their familiar positions. Offer the same filter in List.
- **#28 Indirect exposure overlay** (A / M) — Show secondary involvement from compound lifts as a separate optional layer with editable links. Never silently double-count sets.
- **#29 Overlap before selection** (B / M) — Highlight shared secondary muscles between selected movements, such as dips and pushdowns, before confirming the session.
- **#30 Week replay** (B / M) — Scrub from Monday to Sunday and watch the body fill as sessions happened. Tap a change to open its workout.
- **#31 See inside a region** (B / M) — Zoom the chest silhouette into upper, lower and overall target cards. Use explicit labels where anatomical borders would imply false precision.
- **#32 Plan change receipt** (B / M) — When a minimum changes midweek, preview the effect on the numerator and denominator and offer next-week activation.
- **#33 Coverage history** (B / L) — View earlier weeks under their original plan. Mark weeks with unavailable historical targets rather than reconstructing them as fact.
- **#34 Side-by-side limbs** (B / M) — Track left and right reps separately with an explicit rule for how a pair counts. Preserve old bilateral entries unchanged.
- **#35 One-tap audit** (B / M) — Find completed workouts with unassigned sets, missing targets or exercises moved to a different muscle after logging.
- **#36 Custom map labels** (C / M) — Give unmapped custom regions a linked text callout and List entry, with an optional user-placed pin instead of guessing anatomy.

### Working around a busy gym

- **#37 Station occupied** (A / M) — Park an exercise, choose a same-target alternative or reorder the next two movements. Remember the original station and any saved sets.
- **#38 Gym passports** (A / M) — Save seat, pin, handle, stack numbering, units and an optional photo per machine. Recall the correct setup when you return.
- **#39 Separate machine records** (A / M) — Keep one exercise toward the weekly target but separate personal bests by gym and machine. Offer a deliberate merge for equivalent setups.
- **#40 Available right here** (B / S) — Choose a bench, rack or cable station and show all unfinished targets reachable from it.
- **#41 Single-station finish** (B / S) — When time is low, suggest a small remaining block using only equipment already in reach.
- **#42 Equipment outage** (B / S) — Mark a machine unavailable until a date. Filter suggestions while keeping old entries and PRs searchable.
- **#43 Minimum setup route** (B / M) — Order chosen exercises to reduce bench, attachment and station changes, while respecting pinned first lifts.
- **#44 Anchor with a fallback** (B / S) — Attach a fallback to each planned station. One tap swaps it in without changing the target or copying an incompatible weight.
- **#45 Local crowd memory** (C / M) — Record a station as busy or free with one tap. Show your own past observations by weekday and time with their sample size.
- **#46 Borrowed gym scan** (B / S) — Pick three pieces of equipment at a new gym and get a temporary filtered Library with uncovered muscles clearly identified.
- **#47 NFC station shortcut** (C / M) — Scan a personal tag to open a machine setup. Require confirmation before recording anything. Offer QR or text as a fallback.
- **#48 Smallest plate change** (B / M) — Calculate a valid next load and the fewest plate swaps using the actual bar, plates and inventory at this gym.

### Session flow and time

- **#49 Leave by 7:15** (A / M) — Show likely finish time using recent set durations, rests and station changes. If time slips, offer a shorter plan for approval.
- **#50 Two clocks** (B / S) — Keep the session timer visible alongside a separate deadline. Pausing the workout should never pause the real-world deadline.
- **#51 Rest by exercise** (B / M) — Run independent rest timers for alternating movements and show which one is ready first. Support a silent vibration on completion.
- **#52 Interruption recovery** (B / M) — After an unexpectedly long gap, offer to exclude downtime, resume as logged or split the workout. Preview both timestamps.
- **#53 Flexible paired sets** (B / M) — Link two exercises for alternating sets and let one finish early. Keep separate histories and make the extra effort visible.
- **#54 One-handed lane** (B / M) — Keep the current set, previous result, repeat and undo within thumb reach. Place less frequent actions behind a deliberate gesture.
- **#55 One-tap rescue** (A / M) — Undo a mistaken repeat, completion or reorder from a short-lived action history, including its effect on weekly totals.
- **#56 Keep my place** (B / M) — Return from Settings, the lock screen or a call to the same exercise, draft field and visible set, with duplicate-entry protection.
- **#57 Training order replay** (B / S) — After a workout, show planned versus actual order and where equipment or time forced changes.
- **#58 Rest-time cue** (B / S) — Show the next setup detail during rest. Stop the cue immediately when the user begins logging.
- **#59 Partner lane** (C / L) — Alternate two lifters on one station with independent timers and loads. Keep the guest’s sets out of personal history and backups.
- **#60 Low-distraction finish** (B / S) — In the final minutes collapse completed work and show just the next action, exit time and a persistent Finish button.

### Better records with less typing

- **#61 Same conditions comparison** (A / M) — Compare two performances only after matching unit, load type, machine, range of motion and assistance. Explain any excluded mismatch.
- **#62 My rep ladder** (B / M) — For a chosen exercise, show best comparable loads at each recorded rep count and highlight gaps you have never tested.
- **#63 Progress without a heavier weight** (B / M) — Show when the same load and reps required less reported effort, a longer pause or greater range. Keep these as separate achievements.
- **#64 First working set benchmark** (B / S) — Compare the first matching working set over time so changing workout volume does not obscure early-session performance.
- **#65 Machine ceiling mode** (B / M) — When the stack ends, let the user choose a rep, pause or tempo goal and start a distinct comparable record series.
- **#66 Assistance inversion** (B / M) — Track assistance settings and bodyweight separately. Label less assistance clearly and avoid equating different bands or machines.
- **#67 Bodyweight context** (B / M) — For weighted dips and pull-ups show added load and the nearest dated bodyweight separately. Flag missing or stale weigh-ins.
- **#68 Carry and hold records** (B / M) — Track distance, duration, load per hand and grip for carries. Compare matching distances or durations instead of one universal score.
- **#69 Cluster and drop sets** (B / L) — Group multiple efforts under one parent with explicit weekly credit. Preserve the component weights, reps and rest periods.
- **#70 Technique change marker** (B / S) — Mark when you changed grip, tempo or execution. Draw a break in the trend and let the user compare either side.
- **#71 Suspicious entry check** (B / S) — Flag a sudden unit switch, improbable decimal or repeated tap with an undo option. Always allow an intentional result.
- **#72 Confidence in reserve** (C / S) — Record a range when unsure how many reps remained. Do not force false precision or ask users to reach failure to calibrate.

### Learning from your own training

- **#73 Matched workouts** (A / M) — Find past sessions with the same key exercises and similar order. Explain matches so a shorter session never looks like a failed longer one.
- **#74 Why did progress change?** (A / M) — Annotate a trend with equipment switches, changed goals, exercise order and missing sessions. Show coincidences without claiming causes.
- **#75 Order effect** (B / M) — Compare the same lift when performed first versus later. Show matched sample counts, loads and ranges.
- **#76 What worked in 30 minutes?** (B / M) — Find short workouts you actually completed that covered today’s gaps. Reuse the structure without copying old loads.
- **#77 The forgotten target** (B / S) — Identify a muscle repeatedly postponed despite enough total gym time. Offer to move it earlier once.
- **#78 Weekly friction report** (B / M) — Summarize what repeatedly disrupted workouts, such as queues, missing attachments or time. Suggest one fix for next week.
- **#79 Time per credited set** (B / M) — Show typical session minutes per credited set alongside actual volume. Leave it out of rankings to avoid rewarding rushed training.
- **#80 Rest versus performance** (B / M) — Plot observed rest intervals against later reps at matched loads. Exclude interruptions and sessions with missing timestamps.
- **#81 Plateau or missing data?** (B / M) — Distinguish repeated comparable outcomes from infrequent logging, changed formats and equipment switches.
- **#82 Personal experiment** (B / M) — Choose one change and one outcome for a few comparable sessions. Freeze the question in advance and report missing observations.
- **#83 Alternative comparison** (C / M) — Compare exercises for the same target by completion, setup time, enjoyment and next-day feedback. Avoid converting their loads into each other.
- **#84 Consistency without streaks** (B / S) — Show how often you met your chosen floor in eligible weeks, with planned breaks visibly excluded.

### Skills and abilities beyond set counts

- **#85 A separate Skills trail** (A / M) — Track dragon flags, muscle-ups and other skills outside the weekly set denominator. Link optional supporting exercises without auto-credit.
- **#86 Branching skill paths** (B / L) — Make prerequisites editable. Allow different routes to the same skill and let users record a successful attempt without clearing a tree.
- **#87 Phase-by-phase attempts** (B / M) — Track pull, transition and support separately for a muscle-up, or lowering and return for a dragon flag.
- **#88 Clean attempts** (B / S) — Show successful attempts out of total tries with a user-defined quality standard and an optional best example.
- **#89 Hold quality clock** (B / M) — Record both total seconds and seconds meeting your own position standard. Keep the timer usable without a camera.
- **#90 Assistance history** (B / M) — Track band, height, leverage and contact points as progression variables, with photos or notes explaining the setup.
- **#91 Skill practice pockets** (B / S) — Offer an optional brief practice slot in a user-chosen time window. Never add it automatically to a workout.
- **#92 Unlock by evidence** (B / M) — When the user’s own success criteria are met across sessions, invite them to try a new variation or stay where they are.
- **#93 Side-by-side clips** (C / L) — Align two locally stored attempts at a chosen moment and scrub them together. Provide manual markers when tracking fails.
- **#94 Metronome test** (C / M) — Play a chosen tempo and record completed cycles. Use audio or haptics with the screen off where the device allows.
- **#95 Personal movement dictionary** (C / S) — Save one sentence or a short audio cue explaining what helped the movement click, searchable by skill and phase.
- **#96 Practice confidence map** (C / M) — Show how recently a skill was demonstrated at each progression and how repeatable it was, without declaring it lost after a break.

### Motivation that respects recovery

- **#97 Mountain trail replay** (B / M) — Turn a completed week into a short optional replay of how the ascent unfolded. Use a still summary when motion is reduced.
- **#98 Celebrate a good adjustment** (B / S) — Let the user mark a substitution, shortened workout or rest decision as a good call. Keep these moments outside volume scores.
- **#99 A week in three sentences** (B / M) — Generate a private offline recap of what changed, what was left and one open question. Link each statement to its source session.
- **#100 Return after a break** (B / S) — Offer to start fresh, review a former plan or create a temporary lighter goal. Never load missed sets into the next week.
- **#101 Proof of consistency** (B / S) — Reveal milestones such as returning after travel or completing ten different 25-minute sessions. No public leaderboard required.
- **#102 Personal time capsule** (B / S) — On a milestone, reopen an earlier note alongside a matched workout and invite a short reflection.
- **#103 A trail of firsts** (C / M) — Build a private route through first exercises, first confident skill attempts and first workouts at new gyms.
- **#104 Pause the scoreboard** (B / S) — Hide targets and record prompts for an intentional period while continuing to log and preserve history.
- **#105 End-of-block postcard** (C / M) — Create a locally exportable Alpine card with user-selected stats, optional notes and a preview of exactly what will be shared.
- **#106 Future-me reminder** (B / S) — Attach a cue to the next encounter with an exercise instead of a clock-based notification.
- **#107 What made it enjoyable?** (B / S) — Collect a single optional tag at finish. Use repeated preferences to break ties between equivalent exercise choices.
- **#108 Narrated milestone** (C / M) — Generate a short on-device spoken summary for headphones after a workout, with a text equivalent and no forced playback.

### Accessibility and Android opportunities

- **#109 Pocket logging** (A / M) — A private ongoing notification shows only the current exercise and a confirmable repeat action. Protect against accidental double taps.
- **#110 Wear OS set remote** (B / L) — Start with repeat, adjust reps and undo on the watch. Handle reconnection using unique events so sets never duplicate.
- **#111 Voice scratchpad** (B / M) — Parse a phrase like “fifteen each side for eight” into a visible draft. Require confirmation for units, sides and exercise identity.
- **#112 Distinct vibration patterns** (B / S) — Use different signals for rest ending, saved set and invalid entry. Include a preview and independent opt-out.
- **#113 High-glare gym mode** (B / S) — Boost contrast and digit size in logging screens only. Preserve the Alpine palette elsewhere.
- **#114 Nonvisual map tour** (B / S) — Let screen readers jump directly to incomplete regions in a stable order with names, credit, goals and remaining sets.
- **#115 Left-handed controls** (B / S) — Mirror the main logging actions while keeping numeric fields, time and progress direction consistent.
- **#116 Private home widget** (B / M) — Offer a small local widget showing time available or remaining regions. Hide sensitive numbers by default.
- **#117 Optional Health Connect bridge** (C / L) — Export finished workouts with stable IDs. Preview import duplicates, handle revocation and leave Lydicrest authoritative for target credit.
- **#118 On-device video bookmarks** (C / L) — Use pose landmarks to propose timestamps for repetitions. Let users correct markers and avoid automatic technique or injury judgments.
- **#119 Bar-speed experiment** (C / L) — Validate one device, lift and camera setup against a reference before showing any velocity trend. Suppress unreliable captures.
- **#120 Battery-conscious workout mode** (B / S) — Keep logging and timers intact while optionally suppressing background effects during long sessions. Respect the system motion preference.

### Privacy, resilience and ownership

- **#121 Backup rehearsal** (A / M) — Validate an export by loading it into isolated temporary storage. Compare workouts, sets and relationships without touching the live database.
- **#122 Restore difference report** (A / M) — Before replacing anything, show which sessions, edits and targets would disappear, appear or conflict, with an option to save the current state.
- **#123 Restore a single workout** (B / L) — Recover one missing session from an older backup. Preview ID collisions and changed exercise mappings before committing.
- **#124 Time-travel history** (B / L) — Keep a short local revision history for accidental edits, group moves and deletions. Include a permanent erase option.
- **#125 Backup age in workouts** (B / S) — Show “four sessions since your last verified export” instead of a generic overdue warning. Let users silence reminders.
- **#126 Portable plan only** (B / M) — Share a scrubbed Library containing targets, alternatives and rules without bodyweight, history, media or private notes.
- **#127 Private support bundle** (B / M) — Generate a previewable diagnostic file containing app version, screen timings and counts without workout contents or identifiers.
- **#128 Workout integrity scan** (B / M) — Detect orphan records, unfinished drafts and unusual timestamps. Offer explicit repairs with previews and rollback.
- **#129 Travel time-zone policy** (B / M) — Show which week receives a set around midnight or after a flight. Preserve original timestamps and let users inspect local-time conversions.
- **#130 Encrypted portable vault** (C / L) — Offer optional password-protected backups using established platform libraries, with recovery guidance and an independent restore test.
- **#131 Private mode in the gym** (B / S) — Hide bodyweight, notes and personal records when showing a session to someone else. Provide a quick return to normal.
- **#132 Coach review packet** (C / L) — Export selected sessions with stable references. Import proposed notes separately and require approval for every plan change.

### Experiments from outside fitness

- **#133 Session dry run** (A / M) — Move through a proposed session without saving it and watch the projected map update. Show uncovered regions at the exit screen.
- **#134 Borrow from version control** (B / L) — Fork a plan for a month, compare changes and merge only chosen targets back into the original Library.
- **#135 Borrow from flashcards** (C / S) — Resurface forgotten technique cues at the next relevant exercise, with a user-controlled “I know this” dismissal.
- **#136 Borrow from publishing** (B / S) — Generate a shareable screenshot with editable redactions, including dates, gym names, loads and personal notes. Preview before export.
- **#137 Borrow from music production** (C / M) — Build a reusable session from blocks that can be muted or reordered. Show how each block changes the weekly map.
- **#138 Borrow from flight simulators** (C / M) — Practice logging a complete workout, correcting mistakes and restoring a backup in a disposable sandbox with no access to real records.
- **#139 Borrow from live sound** (C / M) — Give trainers a silent cue board of large symbols for tempo, rest and switch sides. A local device can display it without a shared account.
- **#140 Borrow from cooperative games** (C / L) — Two friends choose independent private goals and share a joint mountain based on personal completion. No shared raw loads.
- **#141 Borrow from race pacing** (B / M) — Replay a previous comparable workout against today’s elapsed time at each exercise. Keep it optional and avoid prompting shorter rests.
- **#142 Borrow from chess analysis** (C / M) — Review a single turning point after a workout and explore what a different exercise order would have left unfinished.
- **#143 Borrow from field notebooks** (C / M) — Create a searchable trail of equipment observations, cues and experiments across gyms. Attach information to places without collecting GPS.
- **#144 Borrow from museum audio guides** (C / M) — Let a coach attach a short optional setup recording to a machine tag. Store the file locally and show its transcript as a fallback.

## Research notes

This is a curated web scan of product documentation, a community request, published research abstracts and Android capabilities. Some sources were available as indexed excerpts only. No product trials or user studies were conducted. Sizes assume the current native app. S means a localized change, M spans several screens or rules, and L involves substantial new data, hardware or integration work.

- [Fitbod muscle recovery](https://help.fitbod.me/hc/en-us/articles/360006269014-Muscle-Recovery) — Fitbod estimates recovery from logged work. For #13 and #18, let the lifter supply readiness and keep the measurable target layer separate.

- [MacroFactor Smart Progressions](https://help.macrofactorapp.com/en/articles/305-understanding-and-using-smart-progressions) — History and target ranges guide suggested loads and reps. #62 and #65 should expose equipment limits and allow the previous values to win.

- [RP Hypertrophy progressions](https://help.rpstrength.com/hc/en-us/articles/43864744488599-Hypertrophy-App-Progressions) — Feedback influences later recommendations. #14 and #17 ask only when an answer changes the next decision.

- [Alpha Progression feature sheet](https://alphaprogression.com/en/fact-sheet) — Personalized weight and rep suggestions already exist. #39 and #61 focus on deciding when two records can be compared.

- [Liftosaur](https://www.liftosaur.com/) — Configurable training rules can be powerful. #62 keeps one simple rule visible and #134 lets the user trial a variation.

- [Calistree skill trees](https://calistree.com/features/skill-trees/) — Skill paths and requirements suggest #85–92. Dragon flags could have multiple branches with evidence for each step.

- [Crimpd](https://www.crimpd.com/) — Climbing workouts combine workload tracking and skill templates. #87–89 could distinguish attempts, clean execution and time held.

- [Hevy watch logging](https://www.hevyapp.com/) — Wearable logging is established. Test #110 against the narrower problem of confirming a set while the phone stays in a bag.

- [Community request for gym-specific records](https://www.reddit.com/r/Hevy/comments/1wgxesa/feature_requests/) — One multi-gym lifter explicitly describes incompatible equipment. That is a useful interview prompt for #38–39, with no estimate of how common it is.

- [Weekly volume and frequency meta-regression](https://pubmed.ncbi.nlm.nih.gov/41343037/) — The authors compared several ways to count indirect sets. #28 can explore secondary exposure separately. A population model cannot specify the exact credit for your set.

- [Training frequency and hypertrophy review](https://pubmed.ncbi.nlm.nih.gov/30558493/) — When weekly volume was equated, this analysis found no significant growth difference by frequency. Keep #1–5 flexible. This result does not settle strength, preference or recovery for an individual.

- [Athlete self-report review](https://pubmed.ncbi.nlm.nih.gov/26423706/) — Self-reports reflected changes in training load across studies. That supports asking about readiness in #13–18. It does not validate a muscle recovery percentage.

- [Predicting repetitions to failure review](https://pubmed.ncbi.nlm.nih.gov/34542869/) — Prediction errors varied substantially. If #72 asks for reps in reserve, include an unsure option and avoid automatic increases based on a single estimate.

- [Inter-set rest interval review](https://pubmed.ncbi.nlm.nih.gov/39205815/) — Estimates for different rest intervals overlapped considerably. #49 and #51 should accommodate the lifter’s rest choices. Avoid shaving rest to force a schedule.

- [Exercise variation review](https://pubmed.ncbi.nlm.nih.gov/35438660/) — The review favors purposeful variation over constant rotation. #37 should prioritize user-selected alternatives and keep their records distinct.

- [Strava matched runs](https://support.strava.com/en-us/articles/15401981-viewing-activities) — Comparing similar runs inspired #73. For lifting, equipment, exercise order and assistance can define a match.

- [TrainerRoad TrainNow](https://www.trainerroad.com/train-now) — Flexible duration choices in cycling inspired #2. The lifting version would also show the weekly consequences of the shorter option.

- [Anki filtered decks](https://docs.ankiweb.net/manual/filtered-decks) — Temporary study sets preserve links to the originals. #40 and #135 could pull just the relevant exercises or cues without duplicating Library records.

- [Todoist Karma](https://www.todoist.com/help/todoist/features/introduction-to-karma-OgWkWy) — Break days and vacation mode inspired #104. Let someone pause progress pressure while keeping their history accessible.

- [Android NFC guide](https://developer.android.com/develop/connectivity/nfc/nfc) — Tag dispatch makes #47 plausible. Only open a known local station for confirmation. Require permission from the facility before placing tags.

- [Android Glance widget actions](https://developer.android.com/develop/ui/compose/glance/user-interaction) — Widgets can invoke actions. For #116, link straight to an existing workout and keep sensitive stats off the home screen by default.

- [Android SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer) — Android can check for an on-device recognition service. For #111, disable voice capture when unavailable and keep manual entry.

- [Health Connect ExerciseSegment](https://developer.android.com/reference/androidx/health/connect/client/records/ExerciseSegment) — The API describes exercise segments and optional metrics. For #117 check supported versions and fields, reconcile duplicates and keep custom weekly rules local.

- [MediaPipe Pose Landmarker](https://developers.google.com/edge/mediapipe/solutions/vision/pose_landmarker) — Landmarks could help mark video moments for #118. They do not establish accurate bar velocity or safe technique. Validate #119 independently before showing numbers.
