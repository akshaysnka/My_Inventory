package com.myinventory.app.domain

/** Whether the one-time quick start guide has been dealt with. Stored in the "app" shared preferences. */
object FirstRun {
    const val PREFS = "app"
    const val KEY_QUICK_START_DONE = "quick_start_done"

    /**
     * Decided once, the first time a version with the guide starts. [saved] is the stored value, or null if
     * there is none yet. Without one, an existing database means the app was already in use before
     * updating, so those people skip the guide; a new install sees it.
     */
    fun quickStartDone(saved: Boolean?, databaseExisted: Boolean): Boolean = saved ?: databaseExisted
}
