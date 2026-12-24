<div align="center">

<img src="docs/images/icon.svg" width="96" height="96" alt="Inventory app icon">

# Inventory

**Know what's in your kitchen at a glance.**<br>
A minimalist, offline grocery tracker for Android.

[![Latest release](https://img.shields.io/github/v/release/akshaysnka/My_Inventory?label=release&color=3FB950)](https://github.com/akshaysnka/My_Inventory/releases/latest)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#install)
[![Kotlin · Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-A371F7?logo=kotlin&logoColor=white)](docs/DEVELOPMENT.md)
[![License: MIT](https://img.shields.io/badge/License-MIT-D29922)](LICENSE)

[![Download APK](https://img.shields.io/badge/Download-Inventory.apk-000000?style=for-the-badge&logo=android&logoColor=3DDC84)](https://github.com/akshaysnka/My_Inventory/releases/latest/download/Inventory.apk)

</div>

## TL;DR

- **What:** a grocery app that tracks *whether* you have something, not exact amounts.
  Each item is 🟢 Enough, 🟡 Low, 🔴 Out or 🟣 Use first.
- **Why:** Low and Out items go on your shopping list automatically, so you never
  write a list again. Keeping it up to date takes under a minute a day.
- **Private:** works fully offline. No account, no ads, no internet permission.
- **Get it:** [download the APK](https://github.com/akshaysnka/My_Inventory/releases/latest/download/Inventory.apk)
  on an Android 8.0+ phone and install it. [Steps below](#install).

## Screenshots

<table>
  <tr>
    <td align="center"><a href="docs/screenshots/inventory.png"><img src="docs/screenshots/inventory.png" width="200" alt="Inventory screen"></a></td>
    <td align="center"><a href="docs/screenshots/shopping.png"><img src="docs/screenshots/shopping.png" width="200" alt="Shopping list"></a></td>
    <td align="center"><a href="docs/screenshots/edit-item.png"><img src="docs/screenshots/edit-item.png" width="200" alt="Editing an item"></a></td>
    <td align="center"><a href="docs/screenshots/routine.png"><img src="docs/screenshots/routine.png" width="200" alt="Routine and reminders"></a></td>
  </tr>
  <tr>
    <td align="center"><b>Inventory</b><br><sub>Everything, grouped by where it's kept</sub></td>
    <td align="center"><b>Shopping</b><br><sub>Built from your Low and Out items</sub></td>
    <td align="center"><b>Edit item</b><br><sub>Status, quantity left, check date</sub></td>
    <td align="center"><b>Routine</b><br><sub>Your own reminders</sub></td>
  </tr>
</table>

<sub>Screenshots show example data. To try the same list, load
[`docs/sample-backup.json`](docs/sample-backup.json) with **Import backup**.</sub>

## Features

- **Four simple statuses.** Tap a coloured dot on any item to set it to Enough, Low,
  Out or Use first. No counting, no weighing.
- **Automatic shopping list.** Anything Low or Out appears on the Shopping tab. Tick
  items off with **Mark bought**, or **Mark all as bought** after a big shop, and share
  the list with anyone.
- **Organised by storage.** Items are grouped into Fridge, Pantry, Freezer and Spice rack,
  with a **Needs attention** section at the top for Use first items and due check dates.
- **Check dates.** Set a date on perishables (in 2 days, in a week, or any date) and the
  item is flagged when that day comes.
- **Optional quantity left.** Add a note like "500 g" or "half jar" when it helps. It's
  cleared automatically when the item runs out or you buy more.
- **Reminders on your schedule.** Pick the days and time for each reminder, for example
  "Check the shopping list" every Saturday at 9:30.
- **Search and filter.** Find an item by name or show only one status.
- **Backup and restore.** Export your list and reminders to a file, and import it again
  on a new phone or after reinstalling.
- **Markdown export.** Share or save the whole list as Markdown to paste into notes or
  an AI chat ("what can I cook with this?").
- **Ready to use.** Starts with 44 common Indian groceries. Edit them, add your own, or
  clear the list and start fresh.
- **Black, minimal design.** Easy on the eyes and on OLED batteries.

## How it works

| Status | Meaning | On the shopping list? |
|--------|---------|:---:|
| 🟢 **Enough** | Enough for your next meal prep | – |
| 🟡 **Low** | Less than one batch left | ✓ |
| 🔴 **Out** | Completely finished | ✓ |
| 🟣 **Use first** | Needs to be used soon | – (shown under *Needs attention*) |

A suggested routine, also shown in the app:

| When | What | Time |
|------|------|------|
| After grocery shopping | Update purchased items | 1 min |
| After meal prepping | Mark depleted ingredients | 30 sec |
| Before shopping | Check your shopping list | 15 sec |
| Every Sunday | Review fridge and pantry | 3 min |

## Install

> [!NOTE]
> Inventory isn't on the Play Store. You install it directly from this page, which
> Android calls "sideloading". It needs **Android 8.0 or newer**. There's no iPhone version.

1. On your Android phone, open
   **[Download Inventory.apk](https://github.com/akshaysnka/My_Inventory/releases/latest/download/Inventory.apk)**.
2. Open the downloaded file, from the notification or the Files app.
3. If Android says your browser or Files app isn't allowed to install apps, tap
   **Settings**, turn on **Allow from this source**, then go back.
4. Tap **Install**. Google Play Protect may warn about an unknown developer because the
   app isn't on the Play Store. Tap **More details → Install anyway**.
5. Open **Inventory**, and allow notifications if you want reminders.

### Updating

The app doesn't update itself. To get a new version, download `Inventory.apk` again and
install it over the old one. **Your list is kept.** For extra safety, first save a
backup under **Routine → Backup & export → Export backup**.

Release notes for every version are on the [releases page](https://github.com/akshaysnka/My_Inventory/releases).

### Verifying the download (optional)

Every release is signed with the same key. To check a download with
[apksigner](https://developer.android.com/tools/apksigner):

```bash
apksigner verify --print-certs Inventory.apk
```

The certificate's SHA-256 digest should be:

```
0924c6e54177d9ffcf935884f4e6495412227ba9c82d7b7ac00cc461810631cd
```

## Privacy

Your list never leaves your phone unless you export or share it yourself.

- **No internet permission:** the app can't send data anywhere.
- **No account, no ads, no analytics.**
- **What it asks for:** notifications and alarms (for your reminders), and starting
  after a restart (so reminders survive a reboot).

> [!WARNING]
> Uninstalling the app deletes your list. Export a backup first if you want to keep it.

## FAQ

<details>
<summary><b>Can I use it on two phones, or share a list with someone?</b></summary>

Not live: there's no sync. You can move a list between phones with **Export backup** and
**Import backup**. Import replaces the list on the receiving phone.
</details>

<details>
<summary><b>Why does it track "Low" instead of exact amounts?</b></summary>

Exact counts go out of date after every meal and take effort to keep right. "Enough /
Low / Out" is quick to update and is what you actually need to know when shopping.
For the times a number helps, there's the optional **quantity left** note.
</details>

<details>
<summary><b>Can I change the starting grocery list?</b></summary>

Yes. Edit or delete any item, add your own with **+**, or clear everything under
**Routine → Danger zone → Delete all items**. **Reset groceries to defaults** brings the
original list back.
</details>

<details>
<summary><b>Is there an iPhone version?</b></summary>

No. Inventory is a native Android app.
</details>

## Building from source

```bash
git clone https://github.com/akshaysnka/My_Inventory.git
cd My_Inventory
./gradlew assembleRelease     # APK in app/build/outputs/apk/release/
./gradlew testDebugUnitTest   # unit tests
```

Built with Kotlin, Jetpack Compose and Room. See the **[development guide](docs/DEVELOPMENT.md)**
for requirements, project layout, device tests and the release process.

## Feedback

Found a bug or have an idea? [Open an issue](https://github.com/akshaysnka/My_Inventory/issues).
Planned ideas are collected in [docs/suggestions.md](docs/suggestions.md).

## License

Released under the [MIT License](LICENSE). © 2026 Akshay
