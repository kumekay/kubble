package coredevices.database

import PlatformContext
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val KUBBLE_DATABASE_FILENAME = "kubble.db"

/** Tables that only this fork adds. They stay out of CoreDatabase, so its versions match upstream. */
@Database(
    entities = [BatteryStatEntity::class],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(KubbleDatabaseConstructor::class)
abstract class KubbleDatabase : RoomDatabase() {
    abstract fun batteryStatDao(): BatteryStatDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object KubbleDatabaseConstructor : RoomDatabaseConstructor<KubbleDatabase> {
    override fun initialize(): KubbleDatabase
}

fun getKubbleRoomDatabase(ctx: PlatformContext): KubbleDatabase {
    return getKubbleDatabaseBuilder(ctx)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

internal expect fun getKubbleDatabaseBuilder(ctx: PlatformContext): RoomDatabase.Builder<KubbleDatabase>
