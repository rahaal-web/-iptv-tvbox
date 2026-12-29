package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountEntity::class,
        LiveCategoryEntity::class,
        LiveChannelEntity::class,
        MovieCategoryEntity::class,
        MovieEntity::class,
        SeriesCategoryEntity::class,
        SeriesEntity::class,
        EpisodeProgressEntity::class,
        ProgramReminderEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class RahaalDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun liveDao(): LiveDao
    abstract fun movieDao(): MovieDao
    abstract fun seriesDao(): SeriesDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `movie_categories` (
                        `accountId` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`accountId`, `categoryId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `movies` (
                        `accountId` INTEGER NOT NULL,
                        `streamId` TEXT NOT NULL,
                        `num` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `streamIcon` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `containerExtension` TEXT NOT NULL,
                        `rating` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        `directStreamUrl` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `lastWatchedAt` INTEGER NOT NULL,
                        `resumePositionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        PRIMARY KEY(`accountId`, `streamId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_categoryId` ON `movies` (`accountId`, `categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_isFavorite` ON `movies` (`accountId`, `isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_lastWatchedAt` ON `movies` (`accountId`, `lastWatchedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `series_categories` (
                        `accountId` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`accountId`, `categoryId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `series` (
                        `accountId` INTEGER NOT NULL,
                        `seriesId` TEXT NOT NULL,
                        `num` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `cover` TEXT NOT NULL,
                        `plot` TEXT NOT NULL,
                        `cast` TEXT NOT NULL,
                        `director` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `releaseDate` TEXT NOT NULL,
                        `rating` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `lastModified` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `lastWatchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`accountId`, `seriesId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_categoryId` ON `series` (`accountId`, `categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_isFavorite` ON `series` (`accountId`, `isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_lastWatchedAt` ON `series` (`accountId`, `lastWatchedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `episode_progress` (
                        `accountId` INTEGER NOT NULL,
                        `seriesId` TEXT NOT NULL,
                        `seriesName` TEXT NOT NULL,
                        `seriesCover` TEXT NOT NULL,
                        `episodeId` TEXT NOT NULL,
                        `seasonNumber` INTEGER NOT NULL,
                        `episodeNumber` INTEGER NOT NULL,
                        `episodeTitle` TEXT NOT NULL,
                        `containerExtension` TEXT NOT NULL,
                        `resumePositionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `lastWatchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`accountId`, `episodeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_episode_progress_accountId_seriesId` ON `episode_progress` (`accountId`, `seriesId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_episode_progress_accountId_lastWatchedAt` ON `episode_progress` (`accountId`, `lastWatchedAt`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `live_categories` ADD COLUMN `syncStamp` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `live_channels` ADD COLUMN `syncStamp` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `movie_categories` ADD COLUMN `syncStamp` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `movies` ADD COLUMN `syncStamp` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `series_categories` ADD COLUMN `syncStamp` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `series` ADD COLUMN `syncStamp` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_channels_accountId_num` ON `live_channels` (`accountId`, `num`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_categories_accountId_sortOrder_name` ON `live_categories` (`accountId`, `sortOrder`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_channels_accountId_name` ON `live_channels` (`accountId`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_channels_accountId_categoryId_num` ON `live_channels` (`accountId`, `categoryId`, `num`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movie_categories_accountId_sortOrder_name` ON `movie_categories` (`accountId`, `sortOrder`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_name` ON `movies` (`accountId`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_num` ON `movies` (`accountId`, `num`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_addedAt` ON `movies` (`accountId`, `addedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_categories_accountId_sortOrder_name` ON `series_categories` (`accountId`, `sortOrder`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_name` ON `series` (`accountId`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_num` ON `series` (`accountId`, `num`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_lastModified` ON `series` (`accountId`, `lastModified`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `live_channels` ADD COLUMN `tvArchiveDuration` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `live_channels` ADD COLUMN `favGroup` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `live_channels` ADD COLUMN `favOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `live_channels` ADD COLUMN `searchName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `movies` ADD COLUMN `searchName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `series` ADD COLUMN `searchName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_channels_accountId_searchName` ON `live_channels` (`accountId`, `searchName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_channels_accountId_isFavorite_favOrder` ON `live_channels` (`accountId`, `isFavorite`, `favOrder`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_channels_accountId_isFavorite_favGroup` ON `live_channels` (`accountId`, `isFavorite`, `favGroup`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_movies_accountId_searchName` ON `movies` (`accountId`, `searchName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_accountId_searchName` ON `series` (`accountId`, `searchName`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `program_reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `streamId` TEXT NOT NULL,
                        `channelName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `startEpochSec` INTEGER NOT NULL,
                        `endEpochSec` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_program_reminders_accountId_streamId_startEpochSec` ON `program_reminders` (`accountId`, `streamId`, `startEpochSec`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_program_reminders_accountId_startEpochSec` ON `program_reminders` (`accountId`, `startEpochSec`)")
            }
        }

        @Volatile
        private var INSTANCE: RahaalDatabase? = null

        fun getInstance(context: Context): RahaalDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RahaalDatabase::class.java,
                    "rahaal_tv.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
