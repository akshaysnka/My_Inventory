# Inventory

Personal Android grocery tracker: Enough / Low / Out / Use first, auto shopping list,
check dates, optional "quantity left", custom reminders, JSON backup/restore and a Markdown
export for AI tools. Kotlin + Jetpack Compose + Room. Design: `docs/superpowers/specs/`.
Bug log: `docs/bugs.md`. Ideas not built yet: `docs/suggestions.md`.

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
4. `git commit -am "Release vX.Y" && git tag -a vX.Y -m "vX.Y"`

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

- **`~/.android/debug.keystore`** signs the real app. If it is lost, updates can't be installed
  without uninstalling (losing data). Back it up.
- Build needs the Android Studio JDK; `gradle.properties` points Gradle at `/opt/android-studio/jbr`.
