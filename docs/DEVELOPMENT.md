# Development guide

Notes for building, testing and releasing Inventory. For what the app does, see the
[README](../README.md).

## Tech stack

| Part | What |
|------|------|
| Language | Kotlin 2.5 |
| UI | Jetpack Compose, Material 3, a custom black theme |
| Storage | Room (SQLite), schema snapshots in `app/schemas/` |
| Backup format | JSON via kotlinx.serialization (`domain/Backup.kt`) |
| Reminders | AlarmManager exact alarms, rescheduled after reboot |
| Build | Gradle 9, Android Gradle Plugin 9, compileSdk 37, minSdk 26 (Android 8.0) |

## Project layout

```
app/src/main/java/com/myinventory/app/
├── domain/      Plain Kotlin: model, rules (shopping list, check dates), backup, Markdown
├── data/        Room database, repository, file reading/writing
├── ui/          Compose screens: Inventory, Shopping, Routine, item editor
└── reminders/   Alarm scheduling, notifications, boot receiver
app/src/test/          Unit tests for the domain rules (run on the computer)
app/src/androidTest/   UI, database and migration tests (run on a phone)
docs/                  Design spec, bug log, suggestions, screenshots
tools/                 adb helper scripts (screen reading for old versions)
```

## Requirements

- Android Studio's bundled JDK. `gradle.properties` points Gradle at `/opt/android-studio/jbr`;
  change `org.gradle.java.home` if yours is elsewhere, or remove it to use `JAVA_HOME`.
- Android SDK with platform 37.
- A phone with USB debugging for the device tests.

Other docs: [design spec](superpowers/specs/), [bug log](bugs.md),
[ideas not built yet](suggestions.md).


## Backing up before an update

Routine tab → **Backup & export → Export backup** saves `inventory-backup-<date>.json`
(items, statuses, quantities, check dates, reminders). **Import backup** loads it back and
replaces the current list after a confirmation. Do this before any risky update.

## Two apps on the phone

| App on phone      | Package                   | Built by                     | Data              |
|-------------------|---------------------------|------------------------------|-------------------|
| **Inventory**     | `com.myinventory.app`       | `./gradlew assembleRelease`  | your real list    |
| **Inventory dev** | `com.myinventory.app.debug` | `./gradlew installDebug`     | separate test list |

Try new features in **Inventory dev**; your real list is never touched until you release.

## Everyday commands

```bash
./gradlew testDebugUnitTest            # logic tests on the computer
./gradlew connectedDebugAndroidTest    # UI + database tests on the phone (USB)
./gradlew installDebug                 # put "Inventory dev" on the phone to try things by hand
```

## Adding a feature

```bash
git switch -c feature/<name>           # work on a branch, commit as you go
# ...build, test, try it in Inventory dev...
git switch main && git merge feature/<name>   # happy with it
git switch main && git branch -D feature/<name>  # or throw it away
```

## Releasing (vX.Y)

1. In `app/build.gradle.kts` raise `versionCode` by 1 and set `versionName = "X.Y"`.
2. Run both test commands above.
3. Build and install over the real app (keeps your data):
   ```bash
   ./gradlew assembleRelease
   cp app/build/outputs/apk/release/app-release.apk releases/Inventory-vX.Y.apk
   adb install -r releases/Inventory-vX.Y.apk
   ```
4. `git commit -am "Release vX.Y" && git tag -a vX.Y -m "vX.Y" && git push origin main vX.Y`
5. Publish it for download. The file must be named `Inventory.apk` so the
   "latest" link in this README keeps working:
   ```bash
   cp releases/Inventory-vX.Y.apk /tmp/Inventory.apk
   gh release create vX.Y /tmp/Inventory.apk --title "Inventory X.Y" --notes "What changed"
   ```

## Rolling back a broken release

Android refuses to install a lower `versionCode` over a higher one unless you uninstall,
and uninstalling deletes your list. So roll back *forward*:

```bash
git revert <commit-or-merge>           # or: git checkout vX.Y -- app   (restore an old release's code)
```

Then raise `versionCode` above the broken release and follow **Releasing**.

**Careful with database changes.** If a release changed the Room database (its `version`
in `data/Db.kt` went up; schema snapshots live in `app/schemas/`), older code cannot open the
newer database. Rolling back past such a change needs a migration, not just a revert.

## Keep safe

- **`~/.android/debug.keystore`** signs every released APK, including the ones friends install.
  If it is lost, nobody can install an update over the top without uninstalling (losing their
  list). A copy is in `~/personal_files/Projects/My_Inventory-signing-key/`; keep one off this
  laptop too. Never commit it: the repo is public.
- Build needs the Android Studio JDK; `gradle.properties` points Gradle at `/opt/android-studio/jbr`.
