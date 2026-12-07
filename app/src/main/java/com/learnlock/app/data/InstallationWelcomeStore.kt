package com.learnlock.app.data

import java.io.File
import java.io.IOException

/**
 * Передаётся Context.noBackupFilesDir: признак относится именно к этой установке.
 * Старый welcome_completed из SharedPreferences мог восстановиться из облака вместе с БД.
 * При переходе со старой версии приветствие показывается один раз, остальные данные сохраняются.
 */
class InstallationWelcomeStore(private val noBackupDirectory: File) {
    private val marker get() = File(noBackupDirectory, "welcome_completed_v1")

    fun isCompleted(): Boolean = try {
        marker.isFile && marker.readText() == "completed"
    } catch (_: IOException) {
        false
    }

    /** Незавершённая запись не должна считаться пройденным приветствием. */
    fun markCompleted() {
        if (!noBackupDirectory.isDirectory && !noBackupDirectory.mkdirs()) {
            throw IOException("Cannot create installation state directory")
        }
        val temporary = File(noBackupDirectory, "welcome_completed_v1.tmp")
        temporary.writeText("completed")
        if (!temporary.renameTo(marker)) throw IOException("Cannot save installation state")
    }
}
