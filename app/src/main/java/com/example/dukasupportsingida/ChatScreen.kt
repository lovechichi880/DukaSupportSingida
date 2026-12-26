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
internal fun SupportChatScreen(
    account: CustomerAccount,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenProducts: () -> Unit,
    onLogout: () -> Unit
) {
    val customerName = account.name
    val context = LocalContext.current
    val chatDatabase = remember(account.email) { ChatDatabase(context) }
    val inventoryDatabase = remember { InventoryDatabase(context) }
    val inventoryProducts = remember {
        inventoryDatabase.ensureDefaultProducts()
        inventoryDatabase.getProducts()
    }
    val messages = remember(account.email) {
        mutableStateListOf<ChatMessage>().apply {
            addAll(chatDatabase.getMessages(account.email).map(StoredChatMessage::toChatMessage))
        }
    }
    var draft by remember { mutableStateOf("") }
    var nextMessageId by remember(account.email) {
        mutableIntStateOf(chatDatabase.nextMessageId(account.email))
    }
    var searchDraft by remember { mutableStateOf("") }
    var activeSearch by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<ChatMessage?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var pendingEditedImageUri by remember { mutableStateOf<String?>(null) }
    var recording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var playingId by remember { mutableStateOf<Int?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var showAccountDetails by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun addChatMessage(message: ChatMessage) {
        messages.add(message)
        chatDatabase.addMessage(account.email, message.toStoredMessage())
    }

    fun updateChatMessage(message: ChatMessage) {
        val index = messages.indexOfFirst { it.id == message.id }
        if (index >= 0) {
            messages[index] = message
            chatDatabase.updateMessage(account.email, message.toStoredMessage())
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            addChatMessage(ChatMessage(nextMessageId++, customerName, "Picha", currentTime(), MessageKind.IMAGE, it.toString(), deliveryStatus = DeliveryStatus.SENT))
            markDeliveredAfterDelay(coroutineScope, chatDatabase, account.email, messages, nextMessageId - 1)
            addChatMessage(ChatMessage(nextMessageId++, "Asha", "Picha imepokelewa. Ninakusaidia vipi?", currentTime(), isMine = false))
        }
    }
    val editImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { pendingEditedImageUri = it.toString() }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            addChatMessage(ChatMessage(nextMessageId++, customerName, "Video", currentTime(), MessageKind.VIDEO, it.toString(), deliveryStatus = DeliveryStatus.SENT))
            markDeliveredAfterDelay(coroutineScope, chatDatabase, account.email, messages, nextMessageId - 1)
            addChatMessage(ChatMessage(nextMessageId++, "Asha", "Video imepokelewa. Ninakusaidia vipi?", currentTime(), isMine = false))
        }
    }
    val microphonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val file = File(context.cacheDir, "voice-${System.currentTimeMillis()}.m4a")
            val newRecorder = createMediaRecorder(context)
            try {
                newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                newRecorder.setOutputFile(file.absolutePath)
                newRecorder.prepare()
                newRecorder.start()
                recorder = newRecorder
                recordingFile = file
                recording = true
            } catch (_: Exception) {
                runCatching { newRecorder.release() }
                recording = false
            }
        }
    }

    val normalizedSearch = activeSearch.trim()
    val visibleMessages = messages.filter {
        normalizedSearch.isEmpty() ||
            it.text.contains(normalizedSearch, ignoreCase = true) ||
            it.sender.contains(normalizedSearch, ignoreCase = true) ||
            it.time.contains(normalizedSearch, ignoreCase = true)
    }
    val listState = rememberLazyListState()
    DisposableEffect(chatDatabase, inventoryDatabase) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            runCatching { player?.release() }
            chatDatabase.close()
            inventoryDatabase.close()
        }
    }
    LaunchedEffect(messages.size, activeSearch) {
        if (visibleMessages.isNotEmpty()) listState.animateScrollToItem(visibleMessages.lastIndex)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
            ChatHeader(
                language = language,
                onLanguageChange = onLanguageChange,
                onShowAccount = { showAccountDetails = true },
                onOpenProducts = onOpenProducts,
                onClearChat = {
                    messages.clear()
                    chatDatabase.clearMessages(account.email)
                    nextMessageId = 1
                },
                onLogout = onLogout
            )
            SearchBar(
                value = searchDraft,
                onValueChange = { searchDraft = it },
                onSearch = { activeSearch = searchDraft.trim() },
                onClear = {
                    searchDraft = ""
                    activeSearch = ""
                }
            )
            if (visibleMessages.isEmpty()) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (normalizedSearch.isEmpty()) "Hakuna ujumbe katika historia."
                        else "Hakuna ujumbe unaolingana na utafutaji.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                    if (normalizedSearch.isNotEmpty()) {
                        TextButton(onClick = {
                            searchDraft = ""
                            activeSearch = ""
                        }) {
                            Text("Futa utafutaji", color = Forest)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(visibleMessages, key = { it.id }) { message ->
                        MessageRow(
                            message = message,
                            onEdit = {
                                editing = message
                                pendingEditedImageUri = message.mediaPath
                            },
                            onDelete = { deleteTarget = message },
                            onCopy = { text ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Duka Support Singida", text))
                            },
                            onForward = { draft = message.text },
                            onPlayVoice = {
                                val path = message.mediaPath ?: return@MessageRow
                                try {
                                    player?.release()
                                    player = MediaPlayer().apply {
                                        setDataSource(path)
                                        setOnCompletionListener {
                                            playingId = null
                                            it.release()
                                            player = null
                                        }
                                        prepare()
                                        start()
                                    }
                                    playingId = message.id
                                } catch (_: Exception) {
                                    playingId = null
                                }
                            },
                            playing = playingId == message.id,
                            highlighted = normalizedSearch.isNotEmpty(),
                            searchQuery = normalizedSearch
                        )
                    }
                }
            }
            Composer(
                value = draft,
                onValueChange = { draft = it },
                recording = recording,
                onImage = { imagePicker.launch("image/*") },
                onVideo = { videoPicker.launch("video/*") },
                onVoice = {
                    if (recording) {
                        try {
                            recorder?.stop()
                            recorder?.release()
                            recordingFile?.let { file ->
                                addChatMessage(ChatMessage(nextMessageId++, customerName, "Ujumbe wa sauti", currentTime(), MessageKind.VOICE, file.absolutePath, deliveryStatus = DeliveryStatus.SENT))
                                markDeliveredAfterDelay(coroutineScope, chatDatabase, account.email, messages, nextMessageId - 1)
                                addChatMessage(ChatMessage(nextMessageId++, "Asha", "Ujumbe wa sauti umepokelewa. Ninakusaidia vipi?", currentTime(), isMine = false))
                            }
                        } catch (_: Exception) {
                            recordingFile?.delete()
                        } finally {
                            recorder = null
                            recordingFile = null
                            recording = false
                        }
                    } else {
                        microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onSend = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        val sentMessageId = nextMessageId++
                        addChatMessage(ChatMessage(sentMessageId, customerName, text, currentTime(), deliveryStatus = DeliveryStatus.SENT))
                        markDeliveredAfterDelay(coroutineScope, chatDatabase, account.email, messages, sentMessageId)
                        coroutineScope.launch {
                            delay(900)
                            addChatMessage(ChatMessage(nextMessageId++, "Asha", immediateReply(text, inventoryProducts), currentTime(), isMine = false))
                        }
                        draft = ""
                    }
                }
            )
        }
    }

    if (showAccountDetails) {
        AlertDialog(
            onDismissRequest = { showAccountDetails = false },
            title = {
                Text(
                    if (language == AppLanguage.ENGLISH) "About your account" else "Kuhusu account yako",
                    color = Ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (language == AppLanguage.ENGLISH) "Name: ${account.name}" else "Jina: ${account.name}",
                        color = Ink
                    )
                    Text(
                        if (language == AppLanguage.ENGLISH) "Email: ${account.email}" else "Barua pepe: ${account.email}",
                        color = Ink
                    )
                    Text(
                        if (language == AppLanguage.ENGLISH) "Your account is saved on this device."
                        else "Account yako imehifadhiwa kwenye kifaa hiki.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountDetails = false }) {
                    Text(if (language == AppLanguage.ENGLISH) "Close" else "Funga", color = Forest)
                }
            },
            containerColor = Color.White
        )
    }

    deleteTarget?.let { message ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Futa ujumbe?", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Text("Ujumbe huu utaondolewa kwenye chat.", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    messages.removeAll { it.id == message.id }
                    chatDatabase.deleteMessage(account.email, message.id)
                    deleteTarget = null
                }) { Text("Futa", color = Color(0xFFB44737)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Ghairi", color = Forest) }
            },
            containerColor = Color.White
        )
    }

    editing?.let { message ->
        var editedText by remember(message.id) { mutableStateOf(message.text) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Hariri ujumbe", color = Ink, fontWeight = FontWeight.Bold) },
            text = {
                if (message.kind == MessageKind.IMAGE) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ImageMessage(pendingEditedImageUri)
                        TextButton(onClick = { editImagePicker.launch("image/*") }) {
                            Text("Chagua picha mpya", color = Forest)
                        }
                    }
                } else {
                    Column {
                        BasicTextField(
                            value = editedText,
                            onValueChange = { editedText = it },
                            modifier = Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(12.dp)).padding(14.dp),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink)
                        )
                        if (editedText.isBlank()) {
                            Text(
                                "Ujumbe hauwezi kuwa tupu.",
                                color = Color(0xFFB44737),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = if (message.kind == MessageKind.IMAGE) {
                        pendingEditedImageUri != null
                    } else {
                        editedText.trim().isNotEmpty()
                    },
                    onClick = {
                        val updatedMessage = if (message.kind == MessageKind.IMAGE) {
                                message.copy(
                                    text = "Picha",
                                    mediaPath = pendingEditedImageUri,
                                    time = currentTime(),
                                    edited = true
                                )
                            } else {
                                message.copy(
                                    text = editedText.trim(),
                                    time = currentTime(),
                                    edited = true
                                )
                            }
                        updateChatMessage(updatedMessage)
                        editing = null
                    }
                ) { Text("Hifadhi", color = Forest) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Ghairi", color = Muted) } },
            containerColor = Color.White
        )
    }
}

