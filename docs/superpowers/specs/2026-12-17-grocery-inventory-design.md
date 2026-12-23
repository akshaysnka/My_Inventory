# Grocery Inventory — Android App Design

Personal, offline Android app for tracking grocery **availability** (not quantities).
Sideloaded APK, no accounts, no sync. Minimalist black/dark UI.

## Stack
- Kotlin, Jetpack Compose (Material 3, custom dark-only theme), single Activity.
- Room (SQLite) for persistence; seeded with default groceries on first launch.
- AlarmManager + BroadcastReceiver for user-configured reminders; rescheduled on boot.
- minSdk 26, targetSdk 36. Package `com.myinventory.app`, app name **"Inventory"**.

## Data model
- `Item(id, name, location, status, checkDate: LocalDate?, updatedAt)`
- `Status` = ENOUGH 🟢 | LOW 🟡 | OUT 🔴 | USE_FIRST 🟣
- `Location` = FRIDGE | PANTRY | FREEZER | SPICE_RACK (display order)
- `Reminder(id, label, days: Set<DayOfWeek>, time: LocalTime, enabled)`
- Derived rules (pure functions, unit-tested):
  - Shopping list = items with status LOW or OUT.
  - Needs attention = items with status USE_FIRST, or with checkDate ≤ today ("check due").

## Screens (bottom navigation, 3 tabs)
1. **Inventory**
   - "Needs attention" strip at top: Use-first items + overdue check dates (flagged on open).
   - Items grouped by location; each row = name + four tappable status dots (one tap sets status).
   - Filter chips (All / Enough / Low / Out / Use first) and a search field.
   - FAB → add item. Tap item name → edit sheet (name, location, check date, delete).
   - Clearing a due check date: "Checked" action in the edit sheet or attention strip.
2. **Shopping**
   - Low/Out items grouped by location, with a count badge on the tab.
   - Tap "Bought" on a row → status becomes ENOUGH (disappears from list).
   - "Share list" → Android share sheet with plain-text list.
3. **Routine**
   - The 4-step routine table (after shopping / after meal prep / before shopping / Sunday review)
     and the tips (fresh veg one cycle at a time, bulk rice/dal/spices, frozen backup,
     Use-first fridge section, golden rule).
   - **Reminders**: list of reminders, each with label, days of week (multi-select) and time,
     enable toggle; add/edit/delete. Default: "Review fridge & pantry", Sunday 10:00, enabled.
   - Notification text is dynamic, e.g. "4 to buy · 2 to use first · 1 check due".
   - Reset inventory to defaults (with confirmation).

## Default groceries
- **Fridge:** Broccoli, Carrots, Beans, Tomatoes, Capsicum, Palak, Coriander leaves, Green chillies,
  Ginger, Curry leaves, Lemons, Dahi, Milk, Paneer
- **Pantry:** Basmati rice, Toor dal, Moong dal, Chana dal, Urad dal, Atta, Rava, Poha, Onions,
  Potatoes, Garlic, Tamarind, Jaggery, Sugar, Salt, Cooking oil, Ghee
- **Spice rack:** Turmeric, Red chilli powder, Coriander powder, Cumin seeds, Mustard seeds,
  Garam masala, Sambar powder, Rasam powder, Hing, Methi seeds
- **Freezer:** Frozen peas, Frozen mixed vegetables, Frozen corn
- All start as ENOUGH.

## Visual style
- Pure black background (#000000), surfaces #111111 / #1A1A1A, hairline dividers #222222.
- Text: primary #EDEDED, secondary #8A8A8A. No gradients, minimal elevation.
- Status colors (muted): green #3FB950, amber #D29922, red #F85149, purple #A371F7.

## Permissions
- POST_NOTIFICATIONS (asked when the user enables a reminder), USE_EXACT_ALARM (API 33+) /
  SCHEDULE_EXACT_ALARM (API ≤ 32), RECEIVE_BOOT_COMPLETED.

## Testing
- JVM unit tests: shopping-list and attention rules, next-reminder-trigger computation.
- Instrumented tests on the phone (`connectedAndroidTest`): Room DAO + seeding, Compose UI flows
  (set status → appears on Shopping list → "Bought" removes it; add/edit/delete item;
  add reminder; data survives app restart).
- Manual smoke check via adb screenshots of each screen.

## Out of scope
Quantities, multi-device sync, cloud backup, barcode scanning, recipes.
