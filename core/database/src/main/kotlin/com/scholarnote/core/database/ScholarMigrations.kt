package com.scholarnote.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object ScholarMigrations {

    /**
     * Non-destructive upgrade from v1 (Folders, Notebooks, Notes) to v2:
     * - Adds notebook description and recoverable soft-delete Trash metadata
     * - Adds Section -> Page -> ContentBlock -> Tag relational hierarchy
     * - Backfills a starter Section & Pages for any existing user notebooks and notes
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `notebooks` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `notebooks` ADD COLUMN `isTrashed` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `notebooks` ADD COLUMN `trashedAt` INTEGER DEFAULT NULL")

            db.execSQL("ALTER TABLE `notes` ADD COLUMN `isTrashed` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `notes` ADD COLUMN `trashedAt` INTEGER DEFAULT NULL")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `sections` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`notebookId` INTEGER NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`sortOrder` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`notebookId`) REFERENCES `notebooks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_sections_notebookId` ON `sections` (`notebookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_sections_sortOrder` ON `sections` (`sortOrder`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `pages` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`notebookId` INTEGER NOT NULL, " +
                    "`sectionId` INTEGER, " +
                    "`noteId` INTEGER, " +
                    "`title` TEXT NOT NULL, " +
                    "`pageNumber` INTEGER NOT NULL, " +
                    "`paperTemplate` TEXT NOT NULL, " +
                    "`widthDp` REAL NOT NULL, " +
                    "`heightDp` REAL NOT NULL, " +
                    "`backgroundColorArgb` INTEGER NOT NULL, " +
                    "`isFavorite` INTEGER NOT NULL, " +
                    "`isPinned` INTEGER NOT NULL, " +
                    "`isTrashed` INTEGER NOT NULL, " +
                    "`trashedAt` INTEGER, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "`lastOpenedAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`notebookId`) REFERENCES `notebooks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`sectionId`) REFERENCES `sections`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, " +
                    "FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pages_notebookId` ON `pages` (`notebookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pages_sectionId` ON `pages` (`sectionId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pages_noteId` ON `pages` (`noteId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pages_pageNumber` ON `pages` (`pageNumber`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pages_lastOpenedAt` ON `pages` (`lastOpenedAt`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `content_blocks` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`pageId` INTEGER NOT NULL, " +
                    "`stableKey` TEXT NOT NULL, " +
                    "`blockType` TEXT NOT NULL, " +
                    "`payloadJson` TEXT NOT NULL, " +
                    "`plainText` TEXT NOT NULL, " +
                    "`sortOrder` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`pageId`) REFERENCES `pages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_blocks_pageId` ON `content_blocks` (`pageId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_blocks_sortOrder` ON `content_blocks` (`sortOrder`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_content_blocks_stableKey` ON `content_blocks` (`stableKey`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `tags` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`colorArgb` INTEGER NOT NULL" +
                    ")"
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notebook_tags` (" +
                    "`notebookId` INTEGER NOT NULL, " +
                    "`tagId` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`notebookId`, `tagId`), " +
                    "FOREIGN KEY(`notebookId`) REFERENCES `notebooks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notebook_tags_notebookId` ON `notebook_tags` (`notebookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notebook_tags_tagId` ON `notebook_tags` (`tagId`)")

            // Backfill a default Section for every existing notebook so all notebooks remain immediately structured
            db.execSQL(
                "INSERT INTO `sections` (`notebookId`, `title`, `sortOrder`, `createdAt`, `updatedAt`) " +
                    "SELECT `id`, 'General Notes', 0, `createdAt`, `updatedAt` FROM `notebooks`"
            )

            // Backfill existing notes into pages linked to the default section
            db.execSQL(
                "INSERT INTO `pages` (" +
                    "`notebookId`, `sectionId`, `noteId`, `title`, `pageNumber`, `paperTemplate`, " +
                    "`widthDp`, `heightDp`, `backgroundColorArgb`, `isFavorite`, `isPinned`, `isTrashed`, " +
                    "`trashedAt`, `createdAt`, `updatedAt`, `lastOpenedAt`" +
                    ") " +
                    "SELECT n.`notebookId`, " +
                    "(SELECT s.`id` FROM `sections` s WHERE s.`notebookId` = n.`notebookId` ORDER BY s.`sortOrder` ASC LIMIT 1), " +
                    "n.`id`, n.`title`, 1, n.`paperTemplate`, 595.0, 842.0, 4294967295, " +
                    "n.`isFavorite`, n.`isPinned`, n.`isTrashed`, n.`trashedAt`, " +
                    "n.`createdAt`, n.`updatedAt`, n.`lastOpenedAt` " +
                    "FROM `notes` n"
            )

            // Backfill initial RICH_TEXT blocks for migrated pages whose legacy note had summary text
            db.execSQL(
                "INSERT INTO `content_blocks` (" +
                    "`pageId`, `stableKey`, `blockType`, `payloadJson`, `plainText`, `sortOrder`, `createdAt`, `updatedAt`" +
                    ") " +
                    "SELECT p.`id`, 'migrated_note_' || p.`id`, 'RICH_TEXT', " +
                    "'{\"text\":\"' || REPLACE(REPLACE(n.`previewText`, '\\', '\\\\'), '\"', '\\\"') || '\"}', " +
                    "n.`previewText`, 0, n.`createdAt`, n.`updatedAt` " +
                    "FROM `pages` p INNER JOIN `notes` n ON p.`noteId` = n.`id` " +
                    "WHERE LENGTH(TRIM(n.`previewText`)) > 0"
            )
        }
    }
}
