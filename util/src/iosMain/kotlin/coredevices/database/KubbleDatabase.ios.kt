package coredevices.database

import PlatformContext
import androidx.room.Room
import androidx.room.RoomDatabase
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

internal actual fun getKubbleDatabaseBuilder(ctx: PlatformContext): RoomDatabase.Builder<KubbleDatabase> {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return Room.databaseBuilder<KubbleDatabase>(
        name = requireNotNull(documentDirectory?.path) + "/$KUBBLE_DATABASE_FILENAME",
    )
}
