package com.studybuddy.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room database migrations.
 *
 * Each migration must match the exact schema that Room generates for that version.
 * Schema JSON files live in `core/core-data/schemas/`.
 */
object Migrations {

    /**
     * v1 → v2: Add the four poem-related tables introduced by the Poems feature.
     *
     * Tables added:
     * - `cached_poems`      — poems fetched from PoetryDB API
     * - `favourite_poems`    — user's favourite poem bookmarks
     * - `reading_sessions`   — pronunciation scoring results
     * - `user_poems`         — poems created/imported by the user
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `cached_poems` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `author` TEXT NOT NULL,
                    `lines` TEXT NOT NULL,
                    `language` TEXT NOT NULL,
                    `source` TEXT NOT NULL,
                    `tags` TEXT NOT NULL,
                    `cachedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `favourite_poems` (
                    `id` TEXT NOT NULL,
                    `poemId` TEXT NOT NULL,
                    `poemSource` TEXT NOT NULL,
                    `profileId` TEXT NOT NULL,
                    `favouritedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reading_sessions` (
                    `id` TEXT NOT NULL,
                    `profileId` TEXT NOT NULL,
                    `poemId` TEXT NOT NULL,
                    `score` REAL NOT NULL,
                    `accuracyPct` REAL NOT NULL,
                    `durationSeconds` INTEGER NOT NULL,
                    `language` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_poems` (
                    `id` TEXT NOT NULL,
                    `profileId` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `author` TEXT NOT NULL,
                    `lines` TEXT NOT NULL,
                    `language` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )

            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_user_poems_profileId` ON `user_poems` (`profileId`)",
            )
        }
    }

    /**
     * v2 -> v3: Add reading comprehension tables.
     *
     * Tables added:
     * - `reading_passages`  - bundled reading passages
     * - `reading_questions`  - questions for each passage
     * - `reading_results`   - user's completed reading sessions
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reading_passages` (
                    `id` TEXT NOT NULL,
                    `language` TEXT NOT NULL,
                    `tier` INTEGER NOT NULL,
                    `theme` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `passage` TEXT NOT NULL,
                    `wordCount` INTEGER NOT NULL,
                    `source` TEXT NOT NULL,
                    `sourceAttribution` TEXT,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reading_questions` (
                    `id` TEXT NOT NULL,
                    `passageId` TEXT NOT NULL,
                    `questionIndex` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `questionText` TEXT NOT NULL,
                    `options` TEXT,
                    `correctAnswer` TEXT NOT NULL,
                    `explanation` TEXT NOT NULL,
                    `evidenceSentenceIndex` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`passageId`) REFERENCES `reading_passages`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )

            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reading_questions_passageId` ON `reading_questions` (`passageId`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reading_results` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `passageId` TEXT NOT NULL,
                    `score` INTEGER NOT NULL,
                    `totalQuestions` INTEGER NOT NULL,
                    `pointsEarned` INTEGER NOT NULL,
                    `readingTimeMs` INTEGER NOT NULL,
                    `questionsTimeMs` INTEGER NOT NULL,
                    `completedAt` INTEGER NOT NULL,
                    `allCorrectFirstTry` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * v3 -> v4: Add the conjugation quest progress table.
     * One row per (profile, stage, step) storing the child's best result.
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `conjugation_progress` (
                    `id` TEXT NOT NULL,
                    `profileId` TEXT NOT NULL,
                    `stageId` TEXT NOT NULL,
                    `step` TEXT NOT NULL,
                    `bestCorrect` INTEGER NOT NULL,
                    `bestTotal` INTEGER NOT NULL,
                    `completedAt` INTEGER,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_conjugation_progress_profileId_stageId_step` " +
                    "ON `conjugation_progress` (`profileId`, `stageId`, `step`)",
            )
        }
    }

    /**
     * v4 -> v5: Add the Atelier des Verbes review table.
     * One Leitner-scheduled row per (profile, verb, tense, person) card,
     * created the first time the card is answered in a drill.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `atelier_review` (
                    `id` TEXT NOT NULL,
                    `profileId` TEXT NOT NULL,
                    `verbId` TEXT NOT NULL,
                    `tense` TEXT NOT NULL,
                    `person` TEXT NOT NULL,
                    `box` INTEGER NOT NULL,
                    `dueAt` INTEGER NOT NULL,
                    `lapses` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_atelier_review_profileId_verbId_tense_person` " +
                    "ON `atelier_review` (`profileId`, `verbId`, `tense`, `person`)",
            )

            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_atelier_review_profileId_dueAt` " +
                    "ON `atelier_review` (`profileId`, `dueAt`)",
            )
        }
    }

    /**
     * v5 -> v6: Add the Jardin des Tables review table.
     * One Leitner-scheduled row per (profile, table, multiplicand) fact,
     * created the first time the fact is answered in a drill.
     */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `math_facts_review` (
                    `id` TEXT NOT NULL,
                    `profileId` TEXT NOT NULL,
                    `tableNumber` INTEGER NOT NULL,
                    `multiplicand` INTEGER NOT NULL,
                    `box` INTEGER NOT NULL,
                    `dueAt` INTEGER NOT NULL,
                    `lapses` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_math_facts_review_profileId_tableNumber_multiplicand` " +
                    "ON `math_facts_review` (`profileId`, `tableNumber`, `multiplicand`)",
            )

            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_math_facts_review_profileId_dueAt` " +
                    "ON `math_facts_review` (`profileId`, `dueAt`)",
            )
        }
    }

    /**
     * v6 -> v7: Record when an SRS card first reached the top Leitner box.
     *
     * Milestone dates were previously derived from `updatedAt`, which every
     * later review rewrites — so a parent-facing achievement date drifted
     * forward and a single lapse un-earned the milestone. `masteredAt` is a
     * high-water mark: written once, never cleared.
     *
     * Existing top-box cards are backfilled with their current `updatedAt`.
     * That is the best evidence the old schema kept; it can only be late, and
     * from here on the date is stable.
     */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            listOf("math_facts_review", "atelier_review").forEach { table ->
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `masteredAt` INTEGER")
                db.execSQL("UPDATE `$table` SET `masteredAt` = `updatedAt` WHERE `box` >= $TOP_BOX")
            }
        }
    }

    /**
     * Adds the parent's weekly plan and the session log it is scored against.
     *
     * `plan_activity` starts empty on purpose: it cannot be backfilled, because the
     * points ledger records per-card awards for some drills and so cannot say how
     * many *sessions* were played. History therefore begins the day a family upgrades.
     */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `plan_tasks` (" +
                    "`id` TEXT NOT NULL, `profileId` TEXT NOT NULL, `dayOfWeek` INTEGER NOT NULL, " +
                    "`mode` TEXT NOT NULL, `targetCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_plan_tasks_profileId_dayOfWeek` " +
                    "ON `plan_tasks` (`profileId`, `dayOfWeek`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `plan_activity` (" +
                    "`id` TEXT NOT NULL, `profileId` TEXT NOT NULL, `mode` TEXT NOT NULL, " +
                    "`completedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_plan_activity_profileId_completedAt` " +
                    "ON `plan_activity` (`profileId`, `completedAt`)",
            )
        }
    }

    /** Keep previously completed lessons, without inventing totals or assignment IDs for them. */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE plan_tasks ADD COLUMN assignment TEXT")
            db.execSQL("ALTER TABLE plan_activity ADD COLUMN assignment TEXT")
            db.execSQL("ALTER TABLE plan_activity ADD COLUMN correct INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE plan_activity ADD COLUMN attempted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE plan_activity ADD COLUMN review TEXT")
            db.execSQL("ALTER TABLE plan_activity ADD COLUMN eligible INTEGER NOT NULL DEFAULT 1")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS clubhouse_rooms (" +
                    "profileId TEXT NOT NULL PRIMARY KEY, createdAt INTEGER NOT NULL, state TEXT NOT NULL, " +
                    "FOREIGN KEY(profileId) REFERENCES profiles(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
        }
    }

    /** Older scores have no recorded owner. Preserve them without attributing them to a sibling. */
    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE reading_results ADD COLUMN profileId TEXT " +
                    "REFERENCES profiles(id) ON UPDATE NO ACTION ON DELETE CASCADE",
            )
            db.execSQL(
                "CREATE INDEX index_reading_results_profileId_passageId_score " +
                    "ON reading_results (profileId, passageId, score)",
            )
        }
    }

    /** Mirrors LeitnerSchedule.MAX_BOX; migrations must not depend on app code. */
    private const val TOP_BOX = 4
}
