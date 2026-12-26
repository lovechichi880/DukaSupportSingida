package com.example.dukasupportsingida

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

@Composable
internal fun ChatHeader(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onShowAccount: () -> Unit,
    onOpenProducts: () -> Unit,
    onClearChat: () -> Unit,
    onLogout: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().background(Forest).padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(Saffron), contentAlignment = Alignment.Center) {
            Text("DS", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("Duka Support Singida", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFB7D987)))
                Spacer(Modifier.width(6.dp))
                Text("Asha · Staff yuko mtandaoni", color = Color(0xFFD8E5D9), fontSize = 12.sp)
            }
        }
        Box {
            Text(
                "⋮",
                color = Color.White,
                fontSize = 24.sp,
                modifier = Modifier.clickable { menuExpanded = true }.padding(8.dp)
            )
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = Color.White
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "Bidhaa na mauzo",
                            color = Ink
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onOpenProducts()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (language == AppLanguage.ENGLISH) "Clear all chats" else "Futa chat zote",
                            color = Ink
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onClearChat()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (language == AppLanguage.ENGLISH) "About account" else "Kuhusu account",
                            color = Ink
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onShowAccount()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (language == AppLanguage.ENGLISH) "Language: English" else "Lugha: Kiswahili",
                            color = Ink
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onLanguageChange(
                            if (language == AppLanguage.ENGLISH) AppLanguage.SWAHILI else AppLanguage.ENGLISH
                        )
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (language == AppLanguage.ENGLISH) "Sign out" else "Toka",
                            color = Ink
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onLogout()
                    }
                )
            }
        }
    }
}

@Composable
internal fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp).clip(RoundedCornerShape(12.dp))
            .background(Color.White).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "⌕",
            color = Forest,
            fontSize = 22.sp,
            modifier = Modifier.clickable(onClick = onSearch)
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("Tafuta kwenye historia ya chat...", color = Muted, fontSize = 13.sp)
                inner()
            }
        )
        if (value.isNotEmpty()) {
            Text(
                "×",
                color = Muted,
                fontSize = 20.sp,
                modifier = Modifier.clickable(onClick = onClear).padding(start = 8.dp)
            )
        }
    }
}

@Composable
internal fun MessageRow(
    message: ChatMessage,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: (String) -> Unit,
    onForward: (String) -> Unit,
    onPlayVoice: () -> Unit,
    playing: Boolean,
    highlighted: Boolean,
    searchQuery: String
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start) {
        Column(modifier = Modifier.fillMaxWidth(0.82f), horizontalAlignment = if (message.isMine) Alignment.End else Alignment.Start) {
            if (!message.isMine) {
                Text(
                    text = highlightedText(message.sender, searchQuery),
                    style = TextStyle(
                        color = Forest,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = highlightedTextShadow(searchQuery)
                    ),
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (message.isMine) {    
                    MessageActions(
                        onEdit = onEdit,
                        onDelete = onDelete,
                        onCopy = { onCopy(message.text) },
                        onForward = { onForward(message.text) },
                        showEdit = message.kind == MessageKind.TEXT || message.kind == MessageKind.IMAGE
                    )
                }
                val bubbleShape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomEnd = if (message.isMine) 4.dp else 16.dp,
                    bottomStart = if (message.isMine) 16.dp else 4.dp
                )
                Column(
                    modifier = Modifier.shadow(if (highlighted) 8.dp else 0.dp, bubbleShape)
                        .clip(bubbleShape)
                        .background(if (message.isMine) Forest else Color.White).padding(12.dp)
                ) {
                    when (message.kind) {
                        MessageKind.TEXT -> Text(
                            text = highlightedText(message.text, searchQuery),
                            style = TextStyle(
                                color = if (message.isMine) Color.White else Ink,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                shadow = highlightedTextShadow(searchQuery)
                            )
                        )
                        MessageKind.IMAGE -> ImageMessage(message.mediaPath)
                        MessageKind.VIDEO -> VideoMessage(message.mediaPath)
                        MessageKind.VOICE -> Row(
                            modifier = Modifier.clickable(onClick = onPlayVoice),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (playing) "Ⅱ" else "▶", color = if (message.isMine) Saffron else Forest, fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            VoiceWaveform(
                                playing = playing,
                                color = if (message.isMine) Color.White else Forest
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Sikiliza",
                                color = if (message.isMine) Color.White else Ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                        }
                    }
                    Row(modifier = Modifier.padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (message.edited) Text("imehaririwa · ", color = if (message.isMine) Color(0xFFC9D9CB) else Muted, fontSize = 9.sp)
                        Text(message.time, color = if (message.isMine) Color(0xFFC9D9CB) else Muted, fontSize = 10.sp)
                        if (message.isMine && message.deliveryStatus == DeliveryStatus.DELIVERED) {
                            Text(" · Imefikishwa ✓", color = Color(0xFFC9D9CB), fontSize = 9.sp)
                        }
                    }
                }
                if (!message.isMine) {
                    MessageActions(
                        onEdit = {},
                        onDelete = onDelete,
                        onCopy = { onCopy(message.text) },
                        onForward = { onForward(message.text) },
                        showEdit = false
                    )
                }
            }
        }
    }
}

private fun highlightedText(text: String, query: String) =
    buildAnnotatedString {
        if (query.isBlank()) {
            append(text)
            return@buildAnnotatedString
        }

        var start = 0
        while (start < text.length) {
            val match = text.indexOf(query, startIndex = start, ignoreCase = true)
            if (match < 0) {
                append(text.substring(start))
                break
            }
            append(text.substring(start, match))
            val end = match + query.length
            addStyle(
                SpanStyle(
                    background = Color(0xFFFFD54F),
                    color = Ink,
                    textDecoration = TextDecoration.Underline
                ),
                match,
                end
            )
            append(text.substring(match, end))
            start = end
        }
    }

private fun highlightedTextShadow(query: String): Shadow? =
    if (query.isBlank()) {
        null
    } else {
        Shadow(
            color = Color(0x66000000),
            offset = androidx.compose.ui.geometry.Offset(1f, 1f),
            blurRadius = 3f
        )
    }

@Composable
private fun MessageActions(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    showEdit: Boolean = true
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        Text(
            "⋮",
            color = Forest,
            fontSize = 18.sp,
            modifier = Modifier.clickable { menuExpanded = true }.padding(4.dp)
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = Color.White
        ) {
            if (showEdit) {
                DropdownMenuItem(
                    text = { Text("Hariri", color = Ink) },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Nakili", color = Ink) },
                onClick = {
                    menuExpanded = false
                    onCopy()
                }
            )
            DropdownMenuItem(
                text = { Text("Tuma mbele", color = Ink) },
                onClick = {
                    menuExpanded = false
                    onForward()
                }
            )
            DropdownMenuItem(
                text = { Text("Futa", color = Color(0xFFB44737)) },
                onClick = {
                    menuExpanded = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
internal fun ImageMessage(path: String?) {
    val context = LocalContext.current
    val bitmap = remember(path) {
        runCatching {
            path?.let { uri -> context.contentResolver.openInputStream(uri.toUri())?.use(BitmapFactory::decodeStream) }
        }.getOrNull()
    }

    if (bitmap != null) {
        Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Picha iliyotumwa", modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(10.dp)))
    } else {
        Text("▧  Picha imeambatishwa", color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun VoiceWaveform(playing: Boolean, color: Color) {
    val transition = rememberInfiniteTransition(label = "voice-wave")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice-wave-progress"
    )
    Row(
        modifier = Modifier.height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(18) { index ->
            val phase = (progress * 2 * Math.PI) + (index * 0.55)
            val wave = abs(sin(phase)).toFloat()
            val height = if (playing) 5.dp + (wave * 18.dp.value).dp else 5.dp
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun VideoMessage(path: String?) {
    if (path == null) {
        Text("Video haipatikani", color = Color.White, fontSize = 13.sp)
        return
    }
    AndroidView(
        factory = { context ->
            VideoView(context).apply {
                setVideoURI(path.toUri())
                val controller = MediaController(context)
                controller.setAnchorView(this)
                setMediaController(controller)
                setOnPreparedListener { it.isLooping = false }
                start()
            }
        },
        modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(10.dp))
    )
}

@Composable
internal fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    recording: Boolean,
    onImage: () -> Unit,
    onVideo: () -> Unit,
    onVoice: () -> Unit,
    onSend: () -> Unit
) {
    var emojiPanelOpen by remember { mutableStateOf(false) }
    val emojis = listOf(
        "😀", "😂", "😍", "😊", "🙏", "👍", "👏", "❤️",
        "🎉", "🤝", "📦", "🛒", "📞", "✅", "🔥", "💚"
    )

    Column(modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 14.dp, vertical = 10.dp)) {
        if (recording) Text("Inarekodi... gusa kitufe cha sauti kusitisha", color = Forest, fontSize = 11.sp, modifier = Modifier.padding(start = 5.dp, bottom = 7.dp))
        if (emojiPanelOpen) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(emojis) { emoji ->
                    Text(
                        emoji,
                        fontSize = 23.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onValueChange(value + emoji)
                                emojiPanelOpen = false
                            }
                            .background(Paper)
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "😊",
                fontSize = 22.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { emojiPanelOpen = !emojiPanelOpen }
                    .padding(5.dp)
            )
            Text("＋", color = Forest, fontSize = 25.sp, modifier = Modifier.clickable(onClick = onImage).padding(horizontal = 2.dp))
            Text(
                "▶",
                color = Forest,
                fontSize = 19.sp,
                modifier = Modifier.clickable(onClick = onVideo).padding(horizontal = 4.dp)
            )
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Paper).padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    decorationBox = { inner ->
                        if (value.isEmpty()) Text("Andika ujumbe...", color = Muted, fontSize = 13.sp)
                        inner()
                    }
                )
                Text("▣", color = Muted, fontSize = 17.sp, modifier = Modifier.clickable(onClick = onImage).padding(start = 6.dp))
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (recording) Color(0xFFFFE4E1) else Color(0xFFE5F4EF)
                    )
                    .clickable(onClick = onVoice),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (recording) "⏹" else "🎙️",
                    color = if (recording) Color(0xFFB44737) else Forest,
                    fontSize = if (recording) 20.sp else 24.sp
                )
            }
            Button(
                onClick = onSend,
                enabled = value.isNotBlank(),
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Forest, disabledContainerColor = Color(0xFFD7DED7))
            ) { Text("↑", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

internal fun markDeliveredAfterDelay(
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    chatDatabase: ChatDatabase,
    accountEmail: String,
    messages: MutableList<ChatMessage>,
    messageId: Int
) {
    coroutineScope.launch {
        delay(500)
        val index = messages.indexOfFirst { it.id == messageId }
        if (index >= 0) {
            val delivered = messages[index].copy(deliveryStatus = DeliveryStatus.DELIVERED)
            messages[index] = delivered
            chatDatabase.updateMessage(accountEmail, delivered.toStoredMessage())
        }
    }
}

@Suppress("DEPRECATION")
internal fun createMediaRecorder(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
