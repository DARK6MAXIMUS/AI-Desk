package com.adesk.app.shared.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.adesk.app.shared.data.local.dao.AttachmentDao
import com.adesk.app.shared.data.local.dao.ChatDao
import com.adesk.app.shared.data.local.dao.MessageDao
import com.adesk.app.shared.data.local.dao.PromptDao
import com.adesk.app.shared.data.local.dao.ProviderDao
import com.adesk.app.shared.domain.model.AttachmentEntity
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.model.MessageFtsEntity
import com.adesk.app.shared.domain.model.PromptEntity
import com.adesk.app.shared.domain.model.ProviderEntity

@Database(
    entities = [
        ProviderEntity::class,
        PromptEntity::class,
        ChatEntity::class,
        MessageEntity::class,
        MessageFtsEntity::class,
        AttachmentEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class AiDeskDatabase : RoomDatabase() {
    abstract fun providerDao(): ProviderDao
    abstract fun promptDao(): PromptDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        @Volatile
        private var instance: AiDeskDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TRIGGER IF EXISTS messages_fts_ai")
                db.execSQL("DROP TRIGGER IF EXISTS messages_fts_ad")
                db.execSQL("DROP TRIGGER IF EXISTS messages_fts_au")
                db.execSQL("DROP TABLE IF EXISTS messages_fts")
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `messages_fts` USING FTS4(`content` TEXT NOT NULL)")
                db.execSQL("INSERT INTO messages_fts(rowid, content) SELECT id, content FROM messages")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `attachments` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`chatId` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`tokensEst` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`chatId`) REFERENCES `chats`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_chatId` ON `attachments` (`chatId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attachments ADD COLUMN status TEXT NOT NULL DEFAULT 'ready'")
                db.execSQL("ALTER TABLE attachments ADD COLUMN errorText TEXT")
                db.execSQL("ALTER TABLE attachments ADD COLUMN sizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE attachments ADD COLUMN mime TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attachments ADD COLUMN cachedPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attachments ADD COLUMN sourceUri TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_messages_chatId_id` ON `messages` (`chatId`, `id`)")
                db.execSQL("DELETE FROM messages_fts")
                db.execSQL("INSERT INTO messages_fts(rowid, content) SELECT id, content FROM messages WHERE status = 'sent'")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE prompts ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE prompts SET sortOrder = id")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chats ADD COLUMN tokenLimit INTEGER")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chats ADD COLUMN isNote INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun get(context: Context): AiDeskDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AiDeskDatabase::class.java,
                    "aidesk.db"
                )
                    .addMigrations(
                        MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
                        MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8
                    )
                    .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(ftsTriggers)
                    .build()
                    .also { instance = it }
            }

        private val ftsTriggers = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) = createTriggers(db)
            override fun onOpen(db: SupportSQLiteDatabase) = createTriggers(db)

            private fun createTriggers(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TRIGGER IF EXISTS messages_fts_ai")
                db.execSQL("DROP TRIGGER IF EXISTS messages_fts_ad")
                db.execSQL("DROP TRIGGER IF EXISTS messages_fts_au")
                db.execSQL(
                    "CREATE TRIGGER messages_fts_ai AFTER INSERT ON messages WHEN new.status = 'sent' BEGIN " +
                        "INSERT INTO messages_fts(rowid, content) VALUES (new.id, new.content); END;"
                )
                db.execSQL(
                    "CREATE TRIGGER messages_fts_ad AFTER DELETE ON messages BEGIN " +
                        "DELETE FROM messages_fts WHERE rowid = old.id; END;"
                )
                db.execSQL(
                    "CREATE TRIGGER messages_fts_au AFTER UPDATE OF content, status ON messages BEGIN " +
                        "DELETE FROM messages_fts WHERE rowid = old.id; " +
                        "INSERT INTO messages_fts(rowid, content) SELECT new.id, new.content WHERE new.status = 'sent'; END;"
                )
            }
        }
    }
}
