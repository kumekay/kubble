package coredevices.database

import PlatformContext
import androidx.room.Room
import androidx.room.RoomDatabase

internal actual fun getKubbleDatabaseBuilder(ctx: PlatformContext): RoomDatabase.Builder<KubbleDatabase> {
    val appContext = ctx.context.applicationContext
    return Room.databaseBuilder<KubbleDatabase>(
        context = appContext,
        name = appContext.getDatabasePath(KUBBLE_DATABASE_FILENAME).absolutePath,
    )
}
