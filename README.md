# Lydicrest

**A local-first Android workout tracker built around weekly set targets and how recovered you feel.**

## Why I built it

I wanted a plan for the week and the freedom to decide what to train when I got to the gym. A fixed split gave me structure, but the muscle group on the schedule wasn’t always the one I felt ready to train. And if I missed a day, I had to decide what to move, what to skip, and where to pick up again.

So I started planning by the week. I set a minimum number of sets for the movements I want to train, then build each workout around two questions.

- **What feels ready today?** I consider what’s still sore, how recovered I feel, and how much time I have.
- **What still needs work this week?** I check which targets I’ve met and where I have sets left.

That’s the idea behind Lydicrest. The app keeps track of the work. I decide what to train next.

This is what works best for me. I built the targets and exercise library to be editable so you can make the same approach fit your own goals, equipment, and schedule. You can also keep a split you already like and use Lydicrest to see how the week is adding up.

## How a week works

Each muscle group has one or more weekly targets. A target can belong to a single exercise or be shared by several alternatives. Here’s how chest training works in the starting library.

| Weekly target | Exercise options | Minimum |
| --- | --- | ---: |
| Weighted dips | Weighted dips | 4 sets |
| Upper chest | Incline Smith press, low-to-high cable fly, pec deck | 4 sets |
| Flat press | Flat dumbbell press, machine press | 4 sets |
| **Chest total** | | **12 sets** |

Say I do four sets of weighted dips and two sets of flat dumbbell press on Monday. On Wednesday, my chest still feels sore, so I check my remaining targets and choose back. By Friday, I feel ready to train chest again. The dumbbells are taken, so I do two sets on the chest press machine and four sets of incline Smith press.

The two dumbbell sets and two machine sets count toward **one four-set flat press target**. I’ve met all three chest targets without needing a dedicated chest day or the same equipment twice.

The example uses my own starting numbers. The default library totals **111 sets across nine muscle groups**. You can change the minimums in **Library** to suit your training. Lydicrest doesn’t estimate recovery or prescribe a workload.

## Using the app

1. **Open Home** to see your weekly total. Expand a muscle group to check individual targets and exercise alternatives. The week starts at midnight on Monday in your device’s local time.
2. **Start a workout** and select muscle groups in the order you want to train them. Choose an exercise to see your previous performance alongside the set editor.
3. **Log your sets.** Use **Add set** for a blank entry or **Repeat last set** to reuse the previous values. Only completed sets count toward weekly targets, on the day you complete them. **Complete exercise** takes you back to the workout.
4. **Finish and review.** The summary shows your session time, sets, weekly progress, and any personal records. You can pause the timer or check previous workouts during a session without ending it.

| Screen | What you can do |
| --- | --- |
| **Progress** | Compare monthly sets, workouts, and minutes. Explore training days, muscle group coverage, improved bests, and six-month exercise trends. |
| **History** | Revisit a workout, review its summary, correct entries, or delete the session and its sets. |
| **Library** | Search exercises, edit weekly targets, group alternatives, and choose how each exercise is measured. |
| **Settings** | Choose kg or lb, log bodyweight, and open **Data & backup** for backups and exports. Changing the default unit leaves earlier records in their original units. |

## Your data

Lydicrest works offline without an account. Training data stays on your device unless you export it.

- **Full JSON backups** include workouts, bodyweight, your library, and settings. Backup files are unencrypted, so store them privately. Restore validates the file and shows a preview before replacing local data.
- **CSV and Excel exports** are for analysis. They can’t restore your training log.

Before switching devices or uninstalling the app, save a full backup somewhere outside the app. For an in-place update, use an APK signed with the same key as your installed version. See the [signing and update guide](docs/SIGNING.md).

## Build and run

Lydicrest is a native Android app written in Kotlin with Jetpack Compose, Material 3, and Room. It supports Android 8.0 (API 26) and later.

Open the project in Android Studio with JDK 17, Android SDK 36, and Gradle 8.13. The repository has no Gradle wrapper, so use an installed Gradle distribution. From the project root, run the unit tests and build a debug APK with

```sh
gradle :app:testDebugUnitTest :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also tests and builds pushes to `main`. The workflow requires the configured signing secrets to publish an APK artifact.

Debug builds include optional sample workouts under **History → Sample tools**. These count toward reports until removed.

### Data compatibility

Keep the application ID `com.lydicrest.app` and database name `lydicrest.db` stable across updates. Room schema version 3 includes migrations from 1 to 2 and 2 to 3. Preserve seed IDs and historical exercise snapshots when changing the library. Use explicit migrations to protect existing records.

See the [release checklist](docs/V1_READINESS.md) and [project status](PROJECT_STATUS.md) for development notes.
