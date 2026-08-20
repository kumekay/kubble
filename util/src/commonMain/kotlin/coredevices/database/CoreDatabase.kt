package coredevices.database

import PlatformContext
import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.rebble.libpebblecommon.database.RoomTypeConverters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val CORE_DATABASE_FILENAME = "coreapp.db"

@Database(
    entities = [
        HeartbeatStateEntity::class,
        AppstoreSource::class,
        AppstoreCollection::class,
        WeatherLocationEntity::class,
        HeartEntity::class,
        MemfaultChunkEntity::class,
        AnalyticsHeartbeatEntity::class,
        SyncTaskEntity::class,
        BatteryStatEntity::class,
    ],
    version = 14,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
        // The fork used versions 10 to 12 for battery_stats before it moved onto upstream 11.
        AutoMigration(from = 11, to = 13),
        AutoMigration(from = 13, to = 14),
    ],
    exportSchema = true,
)
@ConstructedBy(CoreDatabaseConstructor::class)
@TypeConverters(RoomTypeConverters::class)
abstract class CoreDatabase : RoomDatabase() {
    abstract fun analyticsDao(): HeartbeatStateDao
    abstract fun appstoreSourceDao(): AppstoreSourceDao
    abstract fun appstoreCollectionDao(): AppstoreCollectionDao
    abstract fun weatherLocationDao(): WeatherLocationDao
    abstract fun heartsDao(): HeartsDao
    abstract fun memfaultChunkDao(): MemfaultChunkDao
    abstract fun analyticsHeartbeatDao(): AnalyticsHeartbeatDao
    abstract fun syncTaskDao(): SyncTaskDao
    abstract fun batteryStatDao(): BatteryStatDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object CoreDatabaseConstructor : RoomDatabaseConstructor<CoreDatabase> {
    override fun initialize(): CoreDatabase
}

fun getCoreRoomDatabase(ctx: PlatformContext): CoreDatabase {
    return getCoreDatabaseBuilder(ctx)
        .addMigrations(MigrateFork12To14)
        .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
        // V7 required a full re-create.
//        .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

internal expect fun getCoreDatabaseBuilder(ctx: PlatformContext): RoomDatabase.Builder<CoreDatabase>

/** Version 12 was the fork schema before it moved onto upstream 11. This adds what upstream 10 and 11 added. */
internal object MigrateFork12To14 : Migration(12, 14) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `sync_tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `payload` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `attempts` INTEGER NOT NULL, `lastAttemptAt` INTEGER, `status` TEXT NOT NULL, `lastError` TEXT, `dedupeKey` TEXT)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_tasks_status` ON `sync_tasks` (`status`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_tasks_type_dedupeKey` ON `sync_tasks` (`type`, `dedupeKey`)")
        connection.execSQL("ALTER TABLE `WeatherLocationEntity` ADD COLUMN `manual` INTEGER NOT NULL DEFAULT 0")
    }
}
