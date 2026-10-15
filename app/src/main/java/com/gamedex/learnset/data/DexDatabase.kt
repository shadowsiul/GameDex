package com.gamedex.learnset.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.FileOutputStream

/**
 * Opens the bundled learnset database, refreshing the copy when [DB_VERSION] changes.
 */
class DexDatabase(context: Context) {
    val readable: SQLiteDatabase

    init {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val file = context.getDatabasePath(FILE_NAME)
        val installed = preferences.getInt(KEY_VERSION, 0)
        if (installed != DB_VERSION && file.exists()) {
            file.delete()
            context.getDatabasePath("$FILE_NAME-journal").delete()
        }
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            context.assets.open(FILE_NAME).use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            }
            preferences.edit().putInt(KEY_VERSION, DB_VERSION).apply()
        }
        readable = SQLiteDatabase.openDatabase(
            file.path,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
    }

    private companion object {
        const val FILE_NAME = "gamedex.db"
        const val PREFS = "gamedex"
        const val KEY_VERSION = "db_version"
        const val DB_VERSION = 1
    }
}
