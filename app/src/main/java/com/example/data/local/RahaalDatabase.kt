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
    ],
    version = 3,
    exportSchema = false,
)
abstract class RahaalDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun liveDao(): LiveDao
    abstract fun movieDao(): MovieDao
    abstract fun seriesDao(): SeriesDao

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

        @Volatile
        private var INSTANCE: RahaalDatabase? = null

        fun getInstance(context: Context): RahaalDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RahaalDatabase::class.java,
                    "rahaal_tv.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
