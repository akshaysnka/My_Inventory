# Grocery Inventory Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A sideloadable Android APK that tracks grocery availability (4 statuses), derives a shopping list, flags Use-first / due check dates, and fires user-configured reminders.

**Architecture:** Single-activity Compose app. Room holds `items` and `reminders`; a `Repository` exposes Flows; one `AppViewModel` maps them to UI state through pure functions in `domain/Rules.kt`. Reminders use AlarmManager exact alarms, rescheduled after each fire and on boot.

**Tech Stack:** Kotlin 2.5.0 (AGP 9.5.3 built-in Kotlin), Gradle 9.9.4, Compose BOM 2026.12.00, Material 3, Room 2.8.5 + KSP 2.3.16, JUnit4, Compose UI test.

## Global Constraints
- minSdk 26, targetSdk 36, applicationId `com.myinventory.app`, app label "Inventory".
- Dark-only theme: background #000000, surfaces #111111/#1A1A1A, dividers #222222, text #EDEDED/#8A8A8A.
- Status colors: Enough #3FB950, Low #D29922, Out #F85149, Use first #A371F7.
- Shopping list = LOW or OUT. Attention = USE_FIRST or checkDate <= today.
- No network permission. All data local.

## File Structure (`app/src/main/java/com/myinventory/app/`)
- `domain/Model.kt` — `Status`, `Location`, `Item`, `Reminder` value types.
- `domain/Rules.kt` — `shoppingList()`, `attention()`, `nextTrigger()`, `reminderSummary()`, `shareText()`.
- `domain/Defaults.kt` — seed groceries and default reminder.
- `data/Db.kt` — Room entities, DAOs, converters, `AppDatabase` with seeding callback.
- `data/Repository.kt` — Flows + suspend mutations; reschedules alarms on reminder change.
- `reminders/ReminderScheduler.kt`, `reminders/ReminderReceiver.kt`, `reminders/BootReceiver.kt`.
- `ui/theme/Theme.kt`, `ui/AppViewModel.kt`, `ui/InventoryScreen.kt`, `ui/ShoppingScreen.kt`,
  `ui/RoutineScreen.kt`, `ui/Components.kt`, `MainActivity.kt`, `InventoryApp.kt` (Application).

## Tasks
### Task 1: Scaffold + build
- [ ] Gradle wrapper 9.9.4, settings, version catalog, app module, manifest, empty Compose activity.
- [ ] `./gradlew assembleDebug` → BUILD SUCCESSFUL.

### Task 2: Domain rules (TDD)
- [ ] Write `RulesTest` (shopping list filters LOW/OUT sorted by location; attention includes USE_FIRST and due/overdue check dates, excludes future; `nextTrigger` picks the next enabled weekday/time, same-day-later, wraps to next week, none when no days).
- [ ] Run `./gradlew testDebugUnitTest` → FAIL. Implement `Rules.kt` → PASS.

### Task 3: Persistence
- [ ] Room entities/DAO/converters, seed on create, Repository.
- [ ] Instrumented `DbTest`: seed count, status update, reminder CRUD (runs on device).

### Task 4: Reminders
- [ ] Scheduler (exact alarm, fallback inexact if not permitted), Receiver posts notification with summary and reschedules, BootReceiver reschedules all.

### Task 5: UI
- [ ] Theme, 3-tab scaffold, Inventory (attention strip, filters, search, grouped rows with status dots, add/edit sheet with check date), Shopping (bought, share), Routine (guide, reminders editor with day chips + time picker, reset).
- [ ] Test tags on key nodes for UI tests.

### Task 6: Device verification
- [ ] `assembleDebug`, `adb install -r`, `connectedDebugAndroidTest` (`DbTest`, `UiFlowTest`: set Low → appears in Shopping → Bought clears; add item; edit/delete; add reminder; persistence across activity recreation).
- [ ] Screenshots of each tab via `adb exec-out screencap`, trigger a reminder broadcast and confirm notification.
