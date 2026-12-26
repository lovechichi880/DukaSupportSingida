package com.example.dukasupportsingida

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val Ink = Color(0xFF1F2933)
internal val Forest = Color(0xFF1F6B56)
internal val Paper = Color(0xFFF4F1EA)
internal val Muted = Color(0xFF5F6B67)
internal val Saffron = Color(0xFFD97706)

internal enum class MessageKind { TEXT, IMAGE, VOICE, VIDEO }

internal enum class DeliveryStatus { SENT, DELIVERED }

internal data class ChatMessage(
    val id: Int,
    val sender: String,
    val text: String,
    val time: String,
    val kind: MessageKind = MessageKind.TEXT,
    val mediaPath: String? = null,
    val isMine: Boolean = true,
    val edited: Boolean = false,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.DELIVERED
)

internal fun ChatMessage.toStoredMessage(): StoredChatMessage =
    StoredChatMessage(
        id = id,
        sender = sender,
        text = text,
        time = time,
        kind = kind.name,
        mediaPath = mediaPath,
        isMine = isMine,
        edited = edited,
        deliveryStatus = deliveryStatus.name
    )

internal fun StoredChatMessage.toChatMessage(): ChatMessage =
    ChatMessage(
        id = id,
        sender = sender,
        text = text,
        time = time,
        kind = MessageKind.valueOf(kind),
        mediaPath = mediaPath,
        isMine = isMine,
        edited = edited,
        deliveryStatus = DeliveryStatus.valueOf(deliveryStatus)
    )

internal enum class AuthMode { LOGIN, REGISTER, FORGOT_PASSWORD }

internal enum class AppLanguage { SWAHILI, ENGLISH }

internal data class CustomerAccount(
    val name: String,
    val email: String
)

internal fun loadSavedAccount(preferences: SharedPreferences): CustomerAccount? {
    val name = preferences.getString("logged_in_name", null)?.trim()
    val email = preferences.getString("logged_in_email", null)?.trim()
    return if (!name.isNullOrEmpty() && !email.isNullOrEmpty()) {
        CustomerAccount(name, email)
    } else {
        null
    }
}

internal fun saveLoggedInAccount(preferences: SharedPreferences, account: CustomerAccount) {
    preferences.edit {
        putString("logged_in_name", account.name)
        putString("logged_in_email", account.email)
    }
}

internal fun clearSavedAccount(preferences: SharedPreferences) {
    preferences.edit {
        remove("logged_in_name")
        remove("logged_in_email")
    }
}

internal enum class AppPage { CHAT, PRODUCTS }

internal fun currentTime(): String =
    SimpleDateFormat("d MMM yyyy • HH:mm", Locale.forLanguageTag("sw-TZ")).format(Date())

internal fun formatQuantity(quantity: Double): String =
    if (quantity % 1.0 == 0.0) {
        quantity.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", quantity)
    }

internal fun formatTsh(amount: Double): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("sw-TZ")).format(amount.toLong())

