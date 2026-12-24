# Inventory

A simple Android app for tracking which groceries you have at home. Each item is
**Enough**, **Low**, **Out** or **Use first**; anything Low or Out goes on the shopping list
automatically. You can add check dates for perishables, an optional "quantity left", and
reminders on the days and times you choose. Black, minimal design.

## Download (Android)

**[Download the latest Inventory.apk](https://github.com/akshaysnka/My_Inventory/releases/latest/download/Inventory.apk)**
· [all releases and what changed](https://github.com/akshaysnka/My_Inventory/releases)

Needs Android 8.0 or newer. There's no iPhone version.

### Installing

1. Open the download link above **on your Android phone** and download `Inventory.apk`.
2. Open the downloaded file (from the notification or the Files app).
3. If Android says your browser or Files app isn't allowed to install apps, tap
   **Settings**, turn on **Allow from this source**, then go back.
4. Tap **Install**. Google Play Protect may warn that the app is from an unknown developer,
   since it isn't on the Play Store; tap **More details → Install anyway**.
5. Open **Inventory**. Allow notifications if you want reminders.

The app starts with a sample list of Indian groceries. Edit it, or clear it under
**Routine → Danger zone → Delete all items** and add your own.

### Updating

Download the latest `Inventory.apk` again and install it over the old one. Your list is kept.
To be safe, first save a backup: **Routine → Backup & export → Export backup**.

### Your data

Your list stays on your phone. The app has no internet permission, no account and no ads,
and nothing is ever sent anywhere. Uninstalling the app deletes the list, so export a backup
first if you want to keep it. **Import backup** loads it back, also on a new phone.

Permissions: notifications and alarms (for your reminders), and starting after a restart
(so reminders survive a reboot).

---

## Development notes

Kotlin + Jetpack Compose + Room. Design: `docs/superpowers/specs/`.
Bug log: `docs/bugs.md`. Ideas not built yet: `docs/suggestions.md`.

### Backing up before an update

Routine tab → **Backup & export → Export backup** saves `inventory-backup-<date>.json`
(items, statuses, quantities, check dates, reminders). **Import backup** loads it back and
replaces the current list after a confirmation. Do this before any risky update.

### Two apps on the phone

| App on phone      | Package                   | Built by                     | Data              |
|-------------------|---------------------------|------------------------------|-------------------|
| **Inventory**     | `com.myinventory.app`       | `./gradlew assembleRelease`  | your real list    |
| **Inventory dev** | `com.myinventory.app.debug` | `./gradlew installDebug`     | separate test list |

Try new features in **Inventory dev**; your real list is never touched until you release.

### Everyday commands

```bash
./gradlew testDebugUnitTest            # logic tests on the computer
./gradlew connectedDebugAndroidTest    # UI + database tests on the phone (USB)
./gradlew installDebug                 # put "Inventory dev" on the phone to try things by hand
```

### Adding a feature

```bash
git switch -c feature/<name>           # work on a branch, commit as you go
# ...build, test, try it in Inventory dev...
git switch main && git merge feature/<name>   # happy with it
git switch main && git branch -D feature/<name>  # or throw it away
```

### Releasing (vX.Y)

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

### Rolling back a broken release

Android refuses to install a lower `versionCode` over a higher one unless you uninstall,
and uninstalling deletes your list. So roll back *forward*:

```bash
git revert <commit-or-merge>           # or: git checkout vX.Y -- app   (restore an old release's code)
```

Then raise `versionCode` above the broken release and follow **Releasing**.

**Careful with database changes.** If a release changed the Room database (its `version`
in `data/Db.kt` went up; schema snapshots live in `app/schemas/`), older code cannot open the
newer database. Rolling back past such a change needs a migration, not just a revert.

### Keep safe

- **`~/.android/debug.keystore`** signs every released APK, including the ones friends install.
  If it is lost, nobody can install an update over the top without uninstalling (losing their
  list). A copy is in `~/personal_files/Projects/My_Inventory-signing-key/`; keep one off this
  laptop too. Never commit it: the repo is public.
- Build needs the Android Studio JDK; `gradle.properties` points Gradle at `/opt/android-studio/jbr`.
