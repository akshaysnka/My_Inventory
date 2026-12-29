# Bug log

Every bug found while building and testing since v1.1, how it was found, and the fix.
Status is **Fixed** only once the fix has been re-tested.

| # | Found by | Bug | Impact | Fix | Status |
|---|----------|-----|--------|-----|--------|
| 1 | Code review while writing import | Reading the backup file used `InputStream.readNBytes`, which only exists on Android 13+. | Import would crash on Android 8–12 phones. | Replaced with a manual chunked read loop that also enforces the 5 MB limit. | Fixed (import tests pass) |
| 2 | Edge-case review | New 60-character name limit. v1.0 had no limit, so importing or editing an item with a longer name would silently cut it. | Data loss on restore for unusually long names. | Raised the limit to 100 characters for both typing and import. | Fixed (unit tests pass) |
| 3 | Edge-case review | "Share as Markdown" passes the whole document to the share sheet. Android caps that at about 1 MB. | A very large list (thousands of items) could crash the app when shared. | Lists over 200,000 characters show "too long to share directly, use Save Markdown file"; share errors are caught. | Fixed (4,000-item device test passes) |
| 4 | Device tests, Pixel 6a | Confirmation messages ("Backup saved", "Imported 5 items", "too long to share") never appeared. The app cleared the message before showing it, which restarted the screen effect and cancelled the snackbar instantly. | You'd get no feedback that an export or import worked. | Show the snackbar first, then clear only that message. Messages carry an id so the same text twice still shows. | Fixed (backup tests pass 4 runs in a row) |
| 5 | Upgrading the Pixel 9a: the screen-read copy of the list disagreed with the real export | Check dates showed only day and month ("Check 1 Aug"), so dates in 2027 and 2028 looked like this year's. Present since v1.0. | A far-off or mistyped check date can't be told apart from one this year. | Dates outside the current year now show the year ("Check 1 Aug 2028"), in the list, the attention section and the editor. | Fixed (unit test passes) |
| 6 | Device tests on the Pixel 9a (8 failures), then reproduced by hand | In the Add/Edit item sheet, once the keyboard opens the sheet fills the screen and **Save and Cancel are hidden behind the keyboard**. The keyboard's ✓ key did nothing either: the code read the focus and keyboard handles from the main screen instead of the sheet's own window. Showed on the 9a, not on the 6a. | Adding an item meant closing the keyboard or scrolling just to find Save. | Save moved into the sheet header next to the title, where the keyboard can't cover it. ✓ now closes the keyboard (handles read inside the sheet). New test `keyboardDoneLeavesTheField`. | Fixed (real ✓ key checked on the 9a) |
| 7 | v1.3 hands-on check of a fresh install (Pixel 6a) | With the new empty start, the Inventory header said **"All stocked up"** and Shopping said "Everything's stocked." for an empty list. (Already true after *Delete all items*; it now shows to every new user.) | Misleading first impression: nothing is tracked, yet it claims everything is stocked. | Empty list now says "No items yet" in the header, and Shopping says "No items yet. Add groceries in Inventory…". Unit and UI tests updated. | Fixed (re-tested on the 6a) |
| 8 | v1.4 redesign, looking at the screens (Pixel 6a). All but two device tests had passed. | Titles, item names and tile counts were **black on black**. The redesign removed the Material Scaffold, which had been setting the default text colour. | Unreadable app. | The theme now sets the default text colour itself. New test `titlesAndNamesAreLightOnDark` checks actual pixels on every tab. | Fixed (checked by eye and by test) |
| 9 | v1.4 hands-on check at the largest font size | "Enough", "Spice rack" and "Use first" were cut off in the edit sheet, tile labels and item details were truncated, and the Shopping badge was squashed. | Hard to use with a large system font. | The choices switch to two rows when they'd be too narrow, text may wrap at large sizes, and the badge has a fixed size. | Fixed (checked at 1.0, 1.3 and 2.0) |
| 10 | v1.4 device test `addEditAndDeleteItem`, then seen by eye | In the Add/Edit sheet, scrolling down to the check date with the keyboard open took **Save and Cancel** off the top. | Had to scroll back up to save. | The header is pinned above the scrolling form. New test `saveStaysVisibleWhenTheFormScrolls`. | Fixed (checked by eye and by test) |
| 11 | Code review while writing Undo (v1.4, before any release) | An Undo message still on screen after the same item was edited, or the list replaced, would have overwritten the newer change. | Lost edits. | Saving, importing, loading the sample and deleting all withdraw an older Undo. New test `savingAnEditWithdrawsAnOlderUndo`. | Fixed (test passes) |
| 12 | Reported by the user after v1.4 | Names longer than about 17 letters ended in "…" on Inventory, because the four dots take half the row. Details ("200 g left · Check due…") were cut the same way. | Couldn't tell similar items apart. | Names and details wrap and the row grows, on Inventory, Needs attention and Shopping. New test `longNamesAndDetailsWrapInsteadOfBeingCutOff`, confirmed to fail on the old code. | Fixed (checked by eye and by test) |

## Test-harness problems (not app bugs)

Found while running the device suite on the Pixel 6a. Fixed in the tests only, and listed so
real bugs and test flakiness aren't confused.

| Problem | Cause | Fix |
|---------|-------|-----|
| 18 of 36 tests failed in one run | The 6a's screen turns off after 60 s. Automated taps don't count as activity, so the screen slept mid-run and the app went to the background. | Tests wake the phone before each test and keep the screen on while the app is open (test-only). |
| Quantity text not found | Text inside a tappable row is merged into the row in Compose's default semantics tree. | Tests search the unmerged tree. |
| Taps right after a message missed | The snackbar covers the bottom of the screen for ~4 s (normal Android behaviour). | Tests wait for the snackbar to go away before the next tap. |
| v1.3 rotation test failed: "no parent with a Scroll action" | My test scrolled to the guide's checkbox and Continue button, which are pinned below the scrolling text on purpose. | Test checks they're displayed instead of scrolling. |
| Occasional missed tab or Delete tap | Tapped while the keyboard was still closing and the layout was moving. Checked by hand on the 6a: the editor opens correctly with Delete and Save visible. | Tests close the keyboard and wait before tapping. |

## Hands-on checks of the release build (Pixel 6a, Android 16)

The minified release APK, using the real system file picker and share menu rather than test stubs.

| Check | Result |
|-------|--------|
| Fresh install, default list, editor with quantity ("500 g left" shown) | Pass |
| Export backup through the real picker into Downloads; file pulled to the laptop and parsed | Pass: 44 items, statuses, quantity, reminder |
| Delete all, then Import backup from Downloads, confirm Replace | Pass: "Imported 44 items and 1 reminder", list identical |
| Save Markdown file, pulled to the laptop | Pass |
| Share as Markdown opens the real share menu with the text and "Copy text" | Pass |
| Import a plain .txt that isn't a backup | Pass: "This isn't an Inventory backup file", list unchanged |
| **Upgrade rehearsal:** v1.0 with changed statuses, a check date, a new item and a disabled reminder, then v1.1 installed over it with `adb install -r` | Pass: all 45 items and the reminder identical before and after |
| v1.1 export from the upgraded app vs the screen-read copy of the v1.0 list | Identical |
| Importing the screen-read copy (`tools/scrape_list.py` output) | Identical list restored |

While doing these I also hit two of my own mistakes, neither an app bug. Mis-aimed scripted taps
switched on the "Low" filter, which correctly showed "No items match". The first version of the
screen-reading script read section headers wrongly while scrolling; it now checks its counts
against the app's own header counts and stops if they differ.

## Test runs

| Run | Device | Result |
|-----|--------|--------|
| Unit tests | Laptop (JVM) | 36/36 pass (earlier written here as 42, which was a miscount); 37/37 after bug 5 |
| Device suite, after fixes, three consecutive runs | Pixel 6a, Android 16 | 36/36, 36/36, 36/36 |
| Release build, hands-on checks above | Pixel 6a, Android 16 | all pass |

| Device suite after bug 5, first run on the Pixel 9a (Android 17) | Pixel 9a | 28/36: the 8 failures were bug 6 |
| Final code, three consecutive runs (37 tests incl. new keyboard test) | Pixel 9a, Android 17 | 37/37, 37/37, 37/37 |
| Final unit tests | Laptop (JVM) | 37/37 |
| Final release installed over your list with `adb install -r` | Pixel 9a | 40 items + 2 reminders identical to the export; years shown |

| v1.3 (empty start, quick start guide): unit tests | Laptop (JVM) | 40/40 |
| v1.3 device suite (43 tests incl. 5 new quick start tests) | Pixel 6a, Android 16 | 43/43 after fixing bug 7 |
| v1.3 release: update over v1.2 with a 44-item list | Pixel 6a | List and reminder identical; guide not shown |
| v1.3 release: fresh install | Pixel 6a | Guide once, then notification prompt; empty list; guide gone after restart; Import works |
| v1.4 (redesign): unit tests | Laptop (JVM) | 41/41 |
| v1.4 device suite, first two runs | Pixel 6a, Android 16 | 56/58, then 58/59: led to bug 10, plus one outdated text check in a test |
| v1.4 device suite, final code, three consecutive runs | Pixel 6a, Android 16 | 60/60, 60/60, 60/60 |
| v1.4 by eye: every screen, landscape, font sizes 1.3 and 2.0, animations off | Pixel 6a | Pass after fixing bugs 8 and 9 |
| v1.4 release: update over v1.3 with a 44-item list, then export | Pixel 6a | List and reminder identical; Undo works |
| v1.4 release: update over v1.3 with a real list, exported before and after | Pixel 9a, Android 17 | 45 items and 2 reminders identical; Save and Cancel visible with the keyboard open |
| v1.4.1 (long names wrap): unit tests and device suite | Laptop (JVM); emulator, Android 16 | 41/41 and 61/61 |
| v1.4.1 release: update over v1.4 with 44 items, exported before and after | Emulator, Android 16 | Items and reminders identical; long names wrap |

**Open bugs: none.** The v1.4 device suite ran on the Pixel 6a, with a hands-on check on the 9a. v1.4.1 was
tested on an emulator only.
