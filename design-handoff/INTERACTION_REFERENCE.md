# Lydicrest · Interaction reference

Read alongside [the screen map](APPLICATION_DESIGN_INVENTORY.md). Source behaviour, not a runtime test report. The register groups repeatable controls by purpose. Each row counts once, including paired decisions and grouped options.

## Prototype these paths first

1. Home → Start workout → select Chest then Back (the muscle group) → start → add Weighted dips → enter additional weight and reps → repeat → complete exercise → Previous → return to Current → finish → summary.
2. Open a saved set → switch to Reps only → cancel → reopen and confirm → show the empty draft → complete reps. Try finishing with an incomplete set and with no sets.
3. History → summary → Edit workout → change an older set → Done → summary → cancel deletion. Repeat inside an active session without losing its timer or group order.
4. Progress → earlier month → Days, Groups, Improved → exercise → select a bar → return → This month. Also reach an exercise with no records via search.
5. Library → select a group → edit weekly target → switch group → cancel. Add an exercise and choose a default format. Verify shared targets on Home.
6. Settings → change unit → Bodyweight → invalid date → corrected save → inline edit → Keep entry. Data & backup → check file → cancel replacement. Show export, interruption and failure separately.

## Rules that affect what appears

- Start resolves the active workout and default unit together. A live session takes precedence over page state. One active session at a time. Normal resume retains the stored running/paused state. Timer refreshes on second boundaries, mm:ss or h:mm:ss. Pausing controls elapsed time only.
- Room stores accepted set edits immediately. Draft → saved when all required values are present. Clearing a requirement reverses it. Changes to a completed exercise reopen it. Existing valid completion times persist. Newly completed historical sets use workout finish time. Repetition checks for intervening edits. Historical exercise names and assignments use recorded snapshots.
- Weekly targets reset at local Monday midnight. Multiple alternatives contribute to one minimum. A zero minimum shows only sets. Positive goals use integer percentages. Overflow stays visible. Date refresh uses local midnight.
- Review counts finished sessions and elapsed time by start date. Sets follow completion date. Current month compares through today against equal days capped at previous month length. Past months compare whole months. Minutes truncate. Deltas show plus, Same or minus. Ring denominators are elapsed calendar days, total groups and distinct comparable exercises. Zero denominator shows a dash.
- A personal record is a first compatible best or a strict improvement against earlier sessions. Compare within format and weight unit, or trimmed machine label (case insensitive) plus trimmed value. Compare weight first then reps or seconds. Other modes compare reps or seconds. Improved counts an exercise once even across modes. All-time history remains separate from the six-month window. Summary compares weekly counts before start and through finish, capped to start week.
- kg/lb conversion uses 2.2046226218 and rounds to two decimals. A bodyweight of zero is invalid. Zero additional load is valid.
- Menu tap opens an anchored Material popup. Selected option has a check and selected semantics. Choice closes the menu. Outside or system Back dismisses without choosing. Dialog cancellation never commits the pending destructive action. No custom drag or swipe navigation.
- File transfers scroll feedback to the top, show a linear indicator, disable other operations and announce status. Failures expose a reason or file-access hint. JSON format v1 is unencrypted with a 50,000,000-byte limit. Validation checks IDs, references, formats, timestamps, units and at most one active session. Preview lists workouts, completed sets, bodyweight entries, exercises and paused session status. Replacement consumes the checked snapshot, including library and preference. A backed-up running workout becomes paused. CSV and XLSX cannot restore data.

## Seven set formats

| Menu label | Required inputs | Display example |
|---|---|---|
| Weight + reps | Weight and reps | 24 kg × 10 |
| Added weight + reps | Additional weight and reps | +15 kg × 8 |
| Weight + time | Weight and seconds | 22 kg × 45s |
| Pin / level + reps | Machine value and reps, optional label | Pin 5 × 10 |
| Pin / level + time | Machine value and seconds, optional label | Level 3 × 30s |
| Reps only | Reps | 12 reps |
| Time only | Seconds | 45s |

## Control register

### Shell

| ID | Control | Response and constraints |
|---|---|---|
| C01 | Startup retry | Seeding SQL failure shows Couldn’t open training data · Retry. Retry repeats initialization. During seed and initial session/unit lookup the placeholder appears only after 140 ms. |
| C02 | Main dock | Home, Progress, History, Library. Active tab tap does nothing. Switch immediately, retain per-tab saveable state and Home list position. Only visible on these pages without an active workout. |
| C03 | System Back | Pop the top dialog or nested view first. Ordinary non-Home pages return Home, standalone summary returns History. At active root no discard handler is supplied. Leaving does not finish the workout. |

### Home

| ID | Control | Response and constraints |
|---|---|---|
| C04 | Settings | Only in the Home top bar without an active workout. Opens S13. Crest is decorative. |
| C05 | Start workout | Opens ordered group selection. Does not start the clock yet. |
| C06 | Bodyweight | Opens the measurement form and history. |
| C07 | Data & backup | Opens the transfer page. |
| C08 | Group disclosure | Whole header toggles independently. Reveal category bars and exercise names. A single identical exercise/category name can suppress a redundant heading. No row logging from Home. |

### Training

| ID | Control | Response and constraints |
|---|---|---|
| C09 | Group checkbox row | Toggle anywhere in row. Order numbers follow tap order. Deselect closes the gap and reselect appends. |
| C10 | Selection Back | Returns Home without starting. |
| C11 | Start selected | Disabled at zero. Shows selected count when enabled. Start records order and starts timer. An existing active workout is reused. |
| C12 | Current / Previous | Switch between editor overview and finished history. Previous does not pause the timer. Previous summary Back → Previous → Current. |
| C13 | Pause / Resume | Accumulate elapsed time, freeze display, resume from stored time. Logging remains available. Running time survives leaving the UI. |
| C14 | Finish | Opens the appropriate warning. Empty sessions can still be kept. Drafts remain in history and do not count. |
| C15 | Finish / Keep training | Commit ends the clock, persists finish and opens summary. Keep training dismisses. |
| C16 | + Exercise | Open chooser scoped to that group. Group rows are already visible. No library content shows Add exercises in Library. |
| C17 | Chooser search / Clear | Case-insensitive trimmed exercise or category match, grouped results with weekly progress. Clear restores options. No matches has separate feedback. |
| C18 | Chooser option | Picked last time marks the most recent earlier choice per category. Tap adds a snapshot and opens focused entry. |
| C19 | Chooser Close | Returns to the current group list without adding. |
| C20 | Exercise row | Open or check-marked Done row reopens S05 with set count and category. |
| C21 | Exercises return | Return to the overview without completing or losing persisted drafts. |
| C22 | Compare sessions | Only with earlier sets. Last session shown first. Toggle up to three best entries and three earlier dated sessions. Hide comparison reverses. |
| C23 | Add first set / Add set | Append draft using catalog default, fallback Weight + reps. Guard simultaneous adds. New mutations reopen a done exercise. |
| C24 | Repeat last set | Available only for a valid saved last set. Copies values into a new saved row. Rechecks last row and shows a notice if stale. |
| C25 | Compact saved row / Edit | Tap a saved non-last row to edit. Last set and drafts stay expanded. |
| C26 | Done editing | Collapse an older saved row. Field changes have already been written. |
| C27 | Format dropdown | Selected option is checked. Same choice closes. Different format immediately resets an empty draft. Any weight, reps, time or machine value prompts first. |
| C28 | Change format / Cancel | Confirm clears incompatible fields, restores default unit and resets completion. Cancel preserves preceding values. |
| C29 | Weight field | Weight or Additional weight with current unit. Decimal comma normalized. Blank allowed as draft. Reject malformed, negative and nonfinite values. Zero valid. |
| C30 | Set unit | Tap kg/lb to convert entered weight and save the new unit. Does not change global preference. |
| C31 | Load label | Free text, initially Pin. May be blank. Part of comparison identity. |
| C32 | Pin / level value | Free text required for pin modes. Supports non-numeric settings. |
| C33 | Reps | Whole number. Empty draft, zero shows Enter at least one rep, positive valid. Invalid or negative input rejected. |
| C34 | Seconds | Same integer handling. Zero shows Enter at least one second. |
| C35 | Remove set | Requests confirmation even for draft rows. |
| C36 | Remove / Cancel set | Confirm removes that set, reopening the parent if done. Cancel leaves values alone. |
| C37 | Complete exercise | Disabled while adding, empty or with invalid/unsaved sets. Draft helper prompts completion. Success returns to overview and marks Done. |
| C38 | Remove exercise | No sets removes immediately. Otherwise show affected count. |
| C39 | Remove / Cancel exercise | Remove deletes the exercise and sets then returns. Cancel stays focused. |

### Progress

| ID | Control | Response and constraints |
|---|---|---|
| C40 | Previous / Next | Change month one step. Next is disabled at current month. Pending report shows a spinner in a reserved 220 dp area. |
| C41 | This month | Visible for earlier months only. Resets period offset. |
| C42 | Days ring | Training rhythm with duration, Monday-first calendar, dim future dates, filled trained dates or first-workout guidance. Dates are read-only. |
| C43 | Groups ring | Coverage plus descending distribution, counts, truncated shares and missing prior-period groups. Zero sets has its own message. |
| C44 | Improved ring | Higher comparable bests with before/after values. Distinguish no common measurements from no higher results. |
| C45 | Improvement row | Opens all-session exercise detail only when the exercise resolves in the catalog. |
| C46 | Exercise search / Clear | Match exercise names, sorted by monthly frequency. Show monthly count or All time. No matching exercises on misses. |
| C47 | All exercises / Show fewer | Toggle first four versus all when more than four choices and search is blank. A query automatically exposes all matches. |
| C48 | Exercise result | Opens S07 even with no completed sets. Empty state explains where records will appear. |
| C49 | Month bar | Select one of six months ending at overview month. Initially last. Show focused month bests or No sets this month. Horizontal scroll if narrow. |
| C50 | Detail Back | Return to period, search and overview list. Best logged and chronological entries below the chart span all sessions. |

### Library

| ID | Control | Response and constraints |
|---|---|---|
| C51 | Search / Clear | Find exercise or target by trimmed substring within any chip filter. A matching target retains its exercise rows. No matches suggests clearing filters. |
| C52 | Group chips | Horizontal All plus each group. Single selection. Filter or search auto-reveals matching groups. All clears group restriction. |
| C53 | Group disclosure | Shows exercise and target counts. Expand target details, weekly minimums, actions and editable rows. |
| C54 | Add / Edit target | Start with current group, zero minimum and flags off or populate existing data. |
| C55 | Category name | Trim on save. Nonblank required. |
| C56 | Weekly minimum | Nonnegative integer including zero. Invalid input shows hint and disables Save. |
| C57 | Group dropdown | Choose group, checked option reflects draft. Moving appends in destination order. |
| C58 | Anchor checkbox | Independent target flag. Home displays the anchor qualifier unless skill takes priority. |
| C59 | Skill work checkbox | Independent flag. Included in weekly totals. |
| C60 | Target Save / Cancel | Valid Save closes and writes. Cancel discards draft. No explicit success toast. |
| C61 | Add exercise / row Edit | Starts at current target with Weight + reps or loads existing values. |
| C62 | Exercise name | Trimmed nonblank name required. |
| C63 | Target dropdown | Group · target options across groups. Moving changes future assignment. |
| C64 | Default format dropdown | Choose any of the seven modes. Existing saved measurements keep their original format. |
| C65 | Exercise Save / Cancel | Save requires valid target and name. Cancel closes unchanged. |

### History

| ID | Control | Response and constraints |
|---|---|---|
| C66 | Session row / View summary | Open summary for the tapped ID. Most recently finished first. Empty history directs user to finish a session. |
| C67 | Delete workout | Separate row and summary actions use the same dialog. Only finished workouts can be deleted. |
| C68 | Delete / Keep workout | Permanent cascade of selected workout, group links, exercise snapshots and sets. Return from deleted detail and recompute totals. Library, settings and weight logs remain. |
| C69 | Sample tools | Debug standalone History only. Reveal sample controls and notice that samples affect progress. |
| C70 | Add sample workouts | Attempts three predefined sessions 2, 7 and 14 days back. Reports count, already present or error. |
| C71 | Remove sample workouts | Shown when samples exist. Opens dedicated removal warning. |
| C72 | Remove samples / Keep samples | Remove predefined samples and show count or dismiss. Sample tags also appear in summaries. |
| C73 | Summary Back | Return to initiating list. After finishing normally, return to standalone History. |
| C74 | Edit workout | Enter historical editor for loaded session. Reuse exercise chooser, comparisons and set controls. No new active clock. |
| C75 | Done / editing Back | Leave historical editing for refreshed summary. This does not undo edits. |

### Measurements and settings

| ID | Control | Response and constraints |
|---|---|---|
| C76 | Default kg / lb | Settings persists immediately. Use kg when unset. Future entries use preference. Old records retain unit. Included in backup. |
| C77 | Bodyweight field | Positive finite decimal only. Accept comma as decimal point. Invalid nonblank value shows above-zero helper. |
| C78 | Measurement unit | Tap to switch kg/lb, converting a valid existing value. |
| C79 | Measurement date | Typed YYYY-MM-DD. Defaults today. Parse as local date from 1971 through today. Invalid dates have helper text. |
| C80 | Log bodyweight | Valid weight and date required. Saving… prevents duplicate submit. Record at local midnight. Clear unchanged input and show Saved with value and unit. |
| C81 | Edit / Cancel entry | Inline row expansion preloads current values. Cancel exits editing. |
| C82 | Edit weight / unit / date | Same constraints and conversion. Invalid edit weight gets error styling. Invalid date gets format and range hint. |
| C83 | Save entry | Preserve timestamp on unchanged date or use changed day start. Show Measurement updated. |
| C84 | Delete entry | In edit mode opens inline Delete this bodyweight entry? |
| C85 | Confirm delete / Keep entry | Delete removes one entry and shows Entry removed. Keep dismisses prompt. Last deletion reveals empty guidance. |
| C86 | Utility Back | Settings and Bodyweight return Home. Data & backup checks busy state first. |

### Data and backup

| ID | Control | Response and constraints |
|---|---|---|
| C87 | Create full backup | System create-document picker for lydicrest-full-backup.json. Creating backup… → Full backup saved or Backup failed. |
| C88 | Restore backup | Open JSON or text document. Checking backup… → validated preview or Could not open backup. |
| C89 | Replace data / Cancel | Review counts and paused-session warning. Cancel discards preview. Replace restores validated snapshot transactionally. Restoring backup… → Backup restored or Restore failed. |
| C90 | Excel workbook | Create lydicrest-history.xlsx. Exporting workbook… → Excel workbook saved. Sheets are Workouts, Sets, Bodyweight and Targets. |
| C91 | Workouts CSV | Create lydicrest-workouts.csv. Exporting workouts… → Workout CSV saved. |
| C92 | Bodyweight CSV | Create lydicrest-bodyweight.csv. Exporting bodyweight… → Bodyweight CSV saved. |
| C93 | System picker | Choose location/file or cancel without starting operation. Android controls provider layout. Spreadsheet errors use Export failed. |
| C94 | Back during transfer | Back button or system Back opens interruption dialog. Leaving can interrupt a transfer. |
| C95 | Leave / Stay | Leave returns Home and can leave an incomplete file. Stay dismisses. Ending operation clears warning and enables controls. |
