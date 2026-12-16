package com.example.dukasupportsingida

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal data class StoredChatMessage(
    val id: Int,
    val sender: String,
    val text: String,
    val time: String,
    val kind: String,
    val mediaPath: String?,
    val isMine: Boolean,
    val edited: Boolean,
    val deliveryStatus: String
)

internal class ChatDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "duka_support_chat.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_MESSAGES = "chat_messages"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_MESSAGES (
                account_email TEXT NOT NULL,
                id INTEGER NOT NULL,
                sender TEXT NOT NULL,
                text TEXT NOT NULL,
                message_time TEXT NOT NULL,
                kind TEXT NOT NULL,
                media_path TEXT,
                is_mine INTEGER NOT NULL,
                edited INTEGER NOT NULL,
                delivery_status TEXT NOT NULL,
                PRIMARY KEY(account_email, id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MESSAGES")
        onCreate(db)
    }

    fun getMessages(accountEmail: String): List<StoredChatMessage> {
        val messages = mutableListOf<StoredChatMessage>()
        readableDatabase.query(
            TABLE_MESSAGES,
            arrayOf(
                "id",
                "sender",
                "text",
                "message_time",
                "kind",
                "media_path",
                "is_mine",
                "edited",
                "delivery_status"
            ),
            "account_email = ?",
            arrayOf(accountEmail),
            null,
            null,
            "id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                messages.add(
                    StoredChatMessage(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        sender = cursor.getString(cursor.getColumnIndexOrThrow("sender")),
                        text = cursor.getString(cursor.getColumnIndexOrThrow("text")),
                        time = cursor.getString(cursor.getColumnIndexOrThrow("message_time")),
                        kind = cursor.getString(cursor.getColumnIndexOrThrow("kind")),
                        mediaPath = cursor.getString(cursor.getColumnIndexOrThrow("media_path")),
                        isMine = cursor.getInt(cursor.getColumnIndexOrThrow("is_mine")) == 1,
                        edited = cursor.getInt(cursor.getColumnIndexOrThrow("edited")) == 1,
                        deliveryStatus = cursor.getString(cursor.getColumnIndexOrThrow("delivery_status"))
                    )
                )
            }
        }
        return messages
    }

    fun nextMessageId(accountEmail: String): Int {
        readableDatabase.rawQuery(
            "SELECT COALESCE(MAX(id), 0) + 1 FROM $TABLE_MESSAGES WHERE account_email = ?",
            arrayOf(accountEmail)
        ).use { cursor ->
            cursor.moveToFirst()
            return cursor.getInt(0)
        }
    }

    fun addMessage(accountEmail: String, message: StoredChatMessage) {
        writableDatabase.insertOrThrow(
            TABLE_MESSAGES,
            null,
            messageValues(accountEmail, message)
        )
    }

    fun updateMessage(accountEmail: String, message: StoredChatMessage) {
        writableDatabase.update(
            TABLE_MESSAGES,
            messageValues(accountEmail, message),
            "account_email = ? AND id = ?",
            arrayOf(accountEmail, message.id.toString())
        )
    }

    fun deleteMessage(accountEmail: String, messageId: Int) {
        writableDatabase.delete(
            TABLE_MESSAGES,
            "account_email = ? AND id = ?",
            arrayOf(accountEmail, messageId.toString())
        )
    }

    fun clearMessages(accountEmail: String) {
        writableDatabase.delete(
            TABLE_MESSAGES,
            "account_email = ?",
            arrayOf(accountEmail)
        )
    }

    private fun messageValues(accountEmail: String, message: StoredChatMessage): ContentValues =
        ContentValues().apply {
            put("account_email", accountEmail)
            put("id", message.id)
            put("sender", message.sender)
            put("text", message.text)
            put("message_time", message.time)
            put("kind", message.kind)
            put("media_path", message.mediaPath)
            put("is_mine", if (message.isMine) 1 else 0)
            put("edited", if (message.edited) 1 else 0)
            put("delivery_status", message.deliveryStatus)
        }
}
