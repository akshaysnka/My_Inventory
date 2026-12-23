# Bug log: v1.1 (export, import, Markdown, quantity)

Every bug found while building and testing v1.1, how it was found, and the fix.
Status is **Fixed** only once the fix has been re-tested.

| # | Found by | Bug | Impact | Fix | Status |
|---|----------|-----|--------|-----|--------|
| 1 | Code review while writing import | Reading the backup file used `InputStream.readNBytes`, which only exists on Android 13+. | Import would crash on Android 8–12 phones. | Replaced with a manual chunked read loop that also enforces the 5 MB limit. | Fixed (import tests pass) |
| 2 | Edge-case review | New 60-character name limit. v1.0 had no limit, so importing or editing an item with a longer name would silently cut it. | Data loss on restore for unusually long names. | Raised the limit to 100 characters for both typing and import. | Fixed (unit tests pass) |
| 3 | Edge-case review | "Share as Markdown" passes the whole document to the share sheet. Android caps that at about 1 MB. | A very large list (thousands of items) could crash the app when shared. | Lists over 200,000 characters show "too long to share directly, use Save Markdown file"; share errors are caught. | Fixed pending device test |
