package com.example.dukasupportsingida

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.sqlite.SQLiteException
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.dukasupportsingida.ui.theme.DukaSupportSingidaTheme
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private val Ink = Color(0xFF1F2933)
private val Forest = Color(0xFF1F6B56)
private val Paper = Color(0xFFF4F1EA)
private val Muted = Color(0xFF5F6B67)
private val Saffron = Color(0xFFD97706)

private enum class MessageKind { TEXT, IMAGE, VOICE, VIDEO }

private enum class DeliveryStatus { SENT, DELIVERED }

private data class ChatMessage(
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

private fun ChatMessage.toStoredMessage(): StoredChatMessage =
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

private fun StoredChatMessage.toChatMessage(): ChatMessage =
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

private enum class AuthMode { LOGIN, REGISTER, FORGOT_PASSWORD }

private enum class AppLanguage { SWAHILI, ENGLISH }

private data class CustomerAccount(
    val name: String,
    val email: String
)

private fun loadSavedAccount(preferences: SharedPreferences): CustomerAccount? {
    val name = preferences.getString("logged_in_name", null)?.trim()
    val email = preferences.getString("logged_in_email", null)?.trim()
    return if (!name.isNullOrEmpty() && !email.isNullOrEmpty()) {
        CustomerAccount(name, email)
    } else {
        null
    }
}

private fun saveLoggedInAccount(preferences: SharedPreferences, account: CustomerAccount) {
    preferences.edit {
        putString("logged_in_name", account.name)
        putString("logged_in_email", account.email)
    }
}

private fun clearSavedAccount(preferences: SharedPreferences) {
    preferences.edit {
        remove("logged_in_name")
        remove("logged_in_email")
    }
}

private enum class AppPage { CHAT, PRODUCTS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DukaSupportSingidaTheme {
                DukaSupportApp()
            }
        }
    }
}

@Composable
private fun DukaSupportApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("duka_support_customer", Context.MODE_PRIVATE)
    }
    var loggedInCustomer by remember {
        mutableStateOf(loadSavedAccount(preferences))
    }
    var activePage by remember { mutableStateOf(AppPage.CHAT) }
    var language by remember {
        mutableStateOf(
            if (preferences.getString("language", "sw") == "en") AppLanguage.ENGLISH
            else AppLanguage.SWAHILI
        )
    }

    val account = loggedInCustomer
    if (account == null) {
        LoginScreen(
            preferences = preferences,
            language = language,
            onLanguageChange = {
                language = it
                preferences.edit {
                    putString("language", if (it == AppLanguage.ENGLISH) "en" else "sw")
                }
            },
            onLogin = { account ->
                saveLoggedInAccount(preferences, account)
                loggedInCustomer = account
            }
        )
    } else {
        if (activePage == AppPage.CHAT) {
            SupportChatScreen(
                account = account,
                language = language,
                onLanguageChange = {
                    language = it
                    preferences.edit {
                        putString("language", if (it == AppLanguage.ENGLISH) "en" else "sw")
                    }
                },
                onOpenProducts = { activePage = AppPage.PRODUCTS },
                onLogout = {
                    clearSavedAccount(preferences)
                    loggedInCustomer = null
                }
            )
        } else {
            ProductsScreen(
                account = account,
                onBack = { activePage = AppPage.CHAT }
            )
        }
    }
}

@Composable
private fun LoginScreen(
    preferences: SharedPreferences,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onLogin: (CustomerAccount) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    val isRegistering = authMode == AuthMode.REGISTER
    val isForgotPassword = authMode == AuthMode.FORGOT_PASSWORD

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(
            modifier = Modifier.fillMaxSize().imePadding().navigationBarsPadding()
                .padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Duka Support Singida",
                color = Forest,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                loginSubtitle(authMode, language),
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            if (!isForgotPassword) {
                LoginField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = if (language == AppLanguage.ENGLISH) "Full name" else "Jina kamili",
                    keyboardType = KeyboardType.Text
                )
                Spacer(Modifier.height(12.dp))
            }
            LoginField(
                value = email,
                onValueChange = { email = it },
                placeholder = if (language == AppLanguage.ENGLISH) "Email address" else "Barua pepe",
                keyboardType = KeyboardType.Email
            )
            Spacer(Modifier.height(12.dp))
            if (!isForgotPassword) {
                LoginField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = if (language == AppLanguage.ENGLISH) "Password" else "Nenosiri",
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible }
                )
            }
            if (isRegistering) {
                Spacer(Modifier.height(12.dp))
                LoginField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = if (language == AppLanguage.ENGLISH) "Confirm password" else "Rudia nenosiri",
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible }
                )
            }
            error?.let {
                Text(
                    it,
                    color = Color(0xFFB44737),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            successMessage?.let {
                Text(
                    it,
                    color = Forest,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanEmail = email.trim().lowercase(Locale.ROOT)
                    if (isForgotPassword) {
                        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                            error = "Weka barua pepe sahihi."
                            successMessage = null
                        } else {
                            val temporaryPassword = resetCustomerPassword(preferences, cleanEmail)
                            if (temporaryPassword == null) {
                                error = "Hakuna account iliyosajiliwa kwa barua pepe hii."
                                successMessage = null
                            } else if (openPasswordEmail(context, cleanEmail, temporaryPassword)) {
                                error = null
                                successMessage = "Email app imefunguliwa. Tuma ujumbe uliyoandaliwa."
                            } else {
                                error = "Hakuna email app iliyopatikana kwenye kifaa."
                                successMessage = null
                            }
                        }
                        return@Button
                    }

                    when {
                        cleanName.isEmpty() -> error = "Weka jina lako."
                        !isValidFullName(cleanName) ->
                            error = "Jina lazima liwe na herufi 2 au zaidi na halitakiwi kuwa na namba."
                        !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
                            error = "Weka barua pepe sahihi."
                        !isValidPassword(password) ->
                            error = "Nenosiri lazima liwe na herufi 8, kubwa, ndogo na namba."
                        isRegistering && confirmPassword != password ->
                            error = "Nenosiri zilizowekwa hazifanani."
                        else -> {
                            val authError = if (isRegistering) {
                                registerCustomer(preferences, cleanName, cleanEmail, password)
                            } else {
                                loginCustomer(preferences, cleanName, cleanEmail, password)
                            }
                            if (authError == null) {
                                onLogin(CustomerAccount(cleanName, cleanEmail))
                            } else {
                                error = authError
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Forest)
            ) {
                Text(
                    if (isForgotPassword) {
                        if (language == AppLanguage.ENGLISH) "Send temporary password" else "Tuma nenosiri la muda"
                    } else if (isRegistering) {
                        if (language == AppLanguage.ENGLISH) "Create account" else "Tengeneza account"
                    } else {
                        if (language == AppLanguage.ENGLISH) "Sign in" else "Ingia"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!isRegistering && !isForgotPassword) {
                TextButton(
                    onClick = {
                        authMode = AuthMode.FORGOT_PASSWORD
                        error = null
                        successMessage = null
                        name = ""
                        password = ""
                        confirmPassword = ""
                    },
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        if (language == AppLanguage.ENGLISH) "Forgot password?" else "Umesahau nenosiri?",
                        color = Forest
                    )
                }
            }
            TextButton(
                onClick = {
                    authMode = when (authMode) {
                        AuthMode.LOGIN -> AuthMode.REGISTER
                        AuthMode.REGISTER -> AuthMode.LOGIN
                        AuthMode.FORGOT_PASSWORD -> AuthMode.LOGIN
                    }
                    error = null
                    successMessage = null
                    confirmPassword = ""
                },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(
                    if (isForgotPassword) {
                        if (language == AppLanguage.ENGLISH) "Back to sign in" else "Rudi kwenye login"
                    } else if (isRegistering) {
                        if (language == AppLanguage.ENGLISH) "Have an account? Sign in" else "Una account? Ingia"
                    } else {
                        if (language == AppLanguage.ENGLISH) "No account? Create one" else "Huna account? Tengeneza account"
                    },
                    color = Forest
                )
            }
            LanguageSelector(language = language, onLanguageChange = onLanguageChange)
        }
    }
}

@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(Color.White).padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = ImeAction.Done
            ),
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                androidx.compose.ui.text.input.VisualTransformation.None
            },
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, color = Muted)
                inner()
            }
        )
        if (isPassword) {
            Text(
                if (passwordVisible) "🙈" else "👁",
                color = Forest,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onTogglePasswordVisibility).padding(start = 12.dp)
            )
        }
    }
}

@Composable
private fun LanguageSelector(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.padding(top = 18.dp)) {
        TextButton(onClick = { expanded = true }) {
            Text(
                if (language == AppLanguage.ENGLISH) "Language: English" else "Lugha: Kiswahili",
                color = Forest
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = Color.White) {
            DropdownMenuItem(
                text = { Text("Kiswahili", color = Ink) },
                onClick = {
                    expanded = false
                    onLanguageChange(AppLanguage.SWAHILI)
                }
            )
            DropdownMenuItem(
                text = { Text("English", color = Ink) },
                onClick = {
                    expanded = false
                    onLanguageChange(AppLanguage.ENGLISH)
                }
            )
        }
    }
}

private fun loginSubtitle(authMode: AuthMode, language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) {
        when (authMode) {
            AuthMode.LOGIN -> "Sign in with your name, email and password."
            AuthMode.REGISTER -> "Create an account with your name, email and password."
            AuthMode.FORGOT_PASSWORD -> "Enter your email to receive a temporary password."
        }
    } else {
        when (authMode) {
            AuthMode.LOGIN -> "Ingia kwa jina, barua pepe na nenosiri."
            AuthMode.REGISTER -> "Tengeneza account kwa jina, barua pepe na nenosiri."
            AuthMode.FORGOT_PASSWORD -> "Weka barua pepe yako ili upate nenosiri la muda."
        }
    }

private fun resetCustomerPassword(preferences: SharedPreferences, email: String): String? {
    migrateLegacyCustomer(preferences)
    if (preferences.getString(accountKey(email, "name"), null) == null) return null

    val temporaryPassword = generateTemporaryPassword()
    preferences.edit {
        putString(accountKey(email, "password_hash"), passwordHash(temporaryPassword))
    }
    return temporaryPassword
}

private fun generateTemporaryPassword(): String {
    val random = SecureRandom()
    val characters = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    return buildString {
        append("A")
        append("a")
        append("1")
        repeat(9) {
            append(characters[random.nextInt(characters.length)])
        }
    }
}

private fun openPasswordEmail(context: Context, email: String, temporaryPassword: String): Boolean {
    val subject = "Nenosiri la muda - Duka Support Singida"
    val body = """
        Habari,

        Nenosiri lako la muda ni:
        $temporaryPassword

        Tafadhali ingia na ubadilishe nenosiri hili mara baada ya kuingia.
    """.trimIndent()
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri()).apply {
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    return try {
        context.startActivity(Intent.createChooser(intent, "Tuma nenosiri kwa email"))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun loginCustomer(
    preferences: SharedPreferences,
    name: String,
    email: String,
    password: String
): String? {
    migrateLegacyCustomer(preferences)
    val savedName = preferences.getString(accountKey(email, "name"), null)
    val passwordHash = passwordHash(password)
    return if (savedName == null) {
        "Hakuna account iliyosajiliwa. Tengeneza account kwanza."
    } else if (
        savedName != name ||
        preferences.getString(accountKey(email, "password_hash"), null) != passwordHash
    ) {
        "Jina, barua pepe au nenosiri si sahihi."
    } else {
        null
    }
}

private fun registerCustomer(
    preferences: SharedPreferences,
    name: String,
    email: String,
    password: String
): String? {
    migrateLegacyCustomer(preferences)
    if (preferences.getString(accountKey(email, "name"), null) != null) {
        return "Account tayari imesajiliwa. Ingia kwa kutumia taarifa zako."
    }

    val accountEmails = preferences.getStringSet("account_emails", emptySet())
        ?.toMutableSet()
        ?: mutableSetOf()
    accountEmails.add(email)
    preferences.edit {
        putString(accountKey(email, "name"), name)
        putString(accountKey(email, "password_hash"), passwordHash(password))
        putStringSet("account_emails", accountEmails)
    }
    return null
}

private fun accountKey(email: String, field: String): String = "account:$email:$field"

private fun migrateLegacyCustomer(preferences: SharedPreferences) {
    val legacyEmail = preferences.getString("email", null) ?: return
    val legacyName = preferences.getString("name", null) ?: return
    val legacyHash = preferences.getString("password_hash", null) ?: return
    val emails = preferences.getStringSet("account_emails", emptySet())
        ?.toMutableSet()
        ?: mutableSetOf()
    if (emails.add(legacyEmail)) {
        preferences.edit {
            putString(accountKey(legacyEmail, "name"), legacyName)
            putString(accountKey(legacyEmail, "password_hash"), legacyHash)
            putStringSet("account_emails", emails)
        }
    }
}

private fun isValidFullName(name: String): Boolean =
    name.length >= 2 &&
        name.all { it.isLetter() || it.isWhitespace() } &&
        name.none { it.isDigit() }

private fun isValidPassword(password: String): Boolean =
    password.length >= 8 &&
        password.any { it.isUpperCase() } &&
        password.any { it.isLowerCase() } &&
        password.any { it.isDigit() }

private fun passwordHash(password: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(password.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

@Composable
private fun SupportChatScreen(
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
    val inventoryProducts = remember { inventoryDatabase.getProducts() }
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

@Composable
private fun ProductsScreen(
    account: CustomerAccount,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("duka_support_inventory", Context.MODE_PRIVATE)
    }
    val database = remember { InventoryDatabase(context) }
    remember {
        database.migrateLegacyInventory(preferences)
        true
    }
    DisposableEffect(database) {
        onDispose { database.close() }
    }
    val products = remember {
        mutableStateListOf<Product>().apply { addAll(database.getProducts()) }
    }
    val sales = remember {
        mutableStateListOf<Sale>().apply { addAll(database.getSales()) }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddProduct by remember { mutableStateOf(false) }
    var saleTarget by remember { mutableStateOf<Product?>(null) }
    var databaseError by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Forest)
                    .padding(start = 14.dp, end = 20.dp, top = 48.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = Color.White,
                    fontSize = 34.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 8.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bidhaa na mauzo", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Stock, bei, tarehe na customers", color = Color(0xFFD8E5D9), fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InventorySummary(
                    title = "Bidhaa",
                    value = products.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                InventorySummary(
                    title = "Stock",
                    value = products.sumOf { it.stock }.toString(),
                    modifier = Modifier.weight(1f)
                )
                InventorySummary(
                    title = "Mauzo",
                    value = "TSh ${formatTsh(sales.sumOf { it.total })}",
                    modifier = Modifier.weight(1f)
                )
            }

            databaseError?.let { error ->
                Text(
                    error,
                    color = Color(0xFFB44737),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color.White).padding(4.dp)
            ) {
                listOf("Bidhaa", "Mauzo").forEachIndexed { index, label ->
                    Text(
                        label,
                        color = if (selectedTab == index) Color.White else Forest,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                            .background(if (selectedTab == index) Forest else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { showAddProduct = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Forest)
                    ) {
                        Text("+ Ongeza bidhaa")
                    }
                }
                if (products.isEmpty()) {
                    EmptyInventoryMessage(
                        message = "Bado hakuna bidhaa. Ongeza bidhaa ya kwanza.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(products, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                onSell = { saleTarget = product }
                            )
                        }
                    }
                }
            } else {
                if (sales.isEmpty()) {
                    EmptyInventoryMessage(
                        message = "Hakuna mauzo yaliyorekodiwa.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(sales, key = { it.id }) { sale ->
                            SaleCard(sale)
                        }
                    }
                }
            }
        }
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onAdd = { name, price, stock ->
                try {
                    products.add(database.addProduct(name, price, stock))
                    showAddProduct = false
                    databaseError = null
                } catch (exception: SQLiteException) {
                    databaseError = "Bidhaa haikuweza kuhifadhiwa: ${exception.message ?: "database error"}"
                }
            }
        )
    }

    saleTarget?.let { product ->
        SellProductDialog(
            product = product,
            defaultCustomerName = account.name,
            onDismiss = { saleTarget = null },
            onSell = { quantity, customerName ->
                try {
                    val sale = database.recordSale(
                        productId = product.id,
                        quantity = quantity,
                        customerName = customerName,
                        date = currentTime()
                    )
                    val index = products.indexOfFirst { it.id == product.id }
                    if (index >= 0) {
                        products[index] = product.copy(stock = product.stock - quantity)
                    }
                    sales.add(0, sale)
                    saleTarget = null
                    databaseError = null
                } catch (exception: IllegalStateException) {
                    databaseError = exception.message ?: "Mauzo hayakuweza kurekodiwa."
                } catch (exception: SQLiteException) {
                    databaseError = "Mauzo hayakuweza kurekodiwa: ${exception.message ?: "database error"}"
                }
            }
        )
    }
}

@Composable
private fun InventorySummary(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Muted, fontSize = 11.sp)
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun ProductCard(product: Product, onSell: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("TSh ${formatTsh(product.price)}", color = Forest, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Stock: ${product.stock}",
                color = if (product.stock > 0) Forest else Color(0xFFB44737),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onSell,
            enabled = product.stock > 0,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Saffron, disabledContainerColor = Color(0xFFD7DED7))
        ) {
            Text(if (product.stock > 0) "Rekodi mauzo" else "Stock imeisha", color = Ink)
        }
    }
}

@Composable
private fun SaleCard(sale: Sale) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(16.dp)
    ) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                Text(sale.productName, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Customer: ${sale.customerName}", color = Muted, fontSize = 12.sp)
                Text(sale.date, color = Muted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("TSh ${formatTsh(sale.total)}", color = Forest, fontWeight = FontWeight.Bold)
                Text("${sale.quantity} imeuzwa", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyInventoryMessage(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun AddProductDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ongeza bidhaa", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InventoryField(value = name, onValueChange = { name = it }, placeholder = "Jina la product")
                InventoryField(
                    value = price,
                    onValueChange = { price = it },
                    placeholder = "Bei (TSh)",
                    keyboardType = KeyboardType.Decimal
                )
                InventoryField(
                    value = stock,
                    onValueChange = { stock = it },
                    placeholder = "Stock",
                    keyboardType = KeyboardType.Number
                )
                error?.let {
                    Text(it, color = Color(0xFFB44737), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanName = name.trim()
                val cleanPrice = price.replace(',', '.').toDoubleOrNull()
                val cleanStock = stock.toIntOrNull()
                when {
                    cleanName.isEmpty() -> error = "Jina la product linahitajika."
                    cleanPrice == null || cleanPrice <= 0 -> error = "Weka bei sahihi."
                    cleanStock == null || cleanStock < 0 -> error = "Weka stock sahihi."
                    else -> onAdd(cleanName, cleanPrice, cleanStock)
                }
            }) {
                Text("Hifadhi", color = Forest)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ghairi", color = Muted) } },
        containerColor = Color.White
    )
}

@Composable
private fun SellProductDialog(
    product: Product,
    defaultCustomerName: String,
    onDismiss: () -> Unit,
    onSell: (Int, String) -> Unit
) {
    var quantity by remember(product.id) { mutableStateOf("1") }
    var customerName by remember(product.id) { mutableStateOf(defaultCustomerName) }
    var error by remember(product.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rekodi mauzo", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(product.name, color = Forest, fontWeight = FontWeight.Bold)
                Text("Stock iliyopo: ${product.stock}", color = Muted, fontSize = 12.sp)
                InventoryField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    placeholder = "Idadi uliouza",
                    keyboardType = KeyboardType.Number
                )
                InventoryField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    placeholder = "Jina la customer"
                )
                error?.let {
                    Text(it, color = Color(0xFFB44737), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanQuantity = quantity.toIntOrNull()
                val cleanCustomer = customerName.trim()
                when {
                    cleanQuantity == null || cleanQuantity <= 0 -> error = "Weka idadi sahihi."
                    cleanQuantity > product.stock -> error = "Stock haitoshi kwa idadi hii."
                    cleanCustomer.isEmpty() -> error = "Jina la customer linahitajika."
                    else -> onSell(cleanQuantity, cleanCustomer)
                }
            }) {
                Text("Hifadhi mauzo", color = Forest)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ghairi", color = Muted) } },
        containerColor = Color.White
    )
}

@Composable
private fun InventoryField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(10.dp)).padding(14.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        singleLine = true,
        decorationBox = { inner ->
            if (value.isEmpty()) Text(placeholder, color = Muted, fontSize = 13.sp)
            inner()
        }
    )
}

@Composable
private fun ChatHeader(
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
private fun SearchBar(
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
private fun MessageRow(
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
private fun ImageMessage(path: String?) {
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
private fun Composer(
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

private fun currentTime(): String =
    SimpleDateFormat("d MMM yyyy • HH:mm", Locale.forLanguageTag("sw-TZ")).format(Date())

private fun markDeliveredAfterDelay(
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

private fun immediateReply(message: String, products: List<Product>): String {
    val question = message.lowercase(Locale.ROOT)
    val skuMatch = Regex("""(?i)\bSKU\s*[-:]?\s*([A-Z0-9][A-Z0-9-]{2,})\b""")
        .find(message)
    if (skuMatch != null) {
        val sku = skuMatch.groupValues[1].uppercase(Locale.ROOT)
        return "SKU $sku imetambuliwa. Nitaipitia kwenye orodha ya bidhaa na kukupa bei na upatikanaji."
    }

    val product = products.firstOrNull { product ->
        question.contains(product.name.lowercase(Locale.ROOT))
    }
    if (product != null) {
        val quantity = extractQuantity(question)
        val asksPrice = listOf("bei", "gharama", "price", "cost").any { it in question }
        val asksStock = listOf("stock", "imebaki", "kiasi", "available", "inapatikana", "ipo").any { it in question }
        val asksTotal = listOf("jumla", "total", "hesabu", "ni kiasi", "gharama").any { it in question }

        return when {
            quantity != null && (asksTotal || asksPrice) ->
                "${product.name}: ${formatQuantity(quantity)} x TSh ${formatTsh(product.price)} = TSh ${formatTsh(product.price * quantity)}."
            asksStock ->
                "Stock ya ${product.name} ni ${product.stock}. ${
                    if (product.stock > 0) "Inapatikana." else "Imeisha kwa sasa."
                }"
            asksPrice ->
                "Bei ya ${product.name} ni TSh ${formatTsh(product.price)}. Stock iliyopo ni ${product.stock}."
            else ->
                "${product.name} inapatikana kwa bei ya TSh ${formatTsh(product.price)}. Stock iliyopo ni ${product.stock}."
        }
    }

    val calculationReply = calculationReply(question)
    if (calculationReply != null) return calculationReply

    val productReply = catalogReply(question)
    if (productReply != null) return productReply

    val isEnglish = listOf(
        "price", "hello", "thanks", "delivery", "flour", "rice", "oil",
        "eggs", "sugar", "salt", "soap", "tea", "toothpaste"
    ).any { it in question }
    if (isEnglish) return englishReply(question)

    return when {
        listOf("unauza nini", "bidhaa gani", "orodha ya bidhaa", "what do you sell", "products available")
            .any { it in question } ->
            if (products.isEmpty()) {
                "Bado hakuna bidhaa zilizorekodiwa. Tuma swali lako na nitakusaidia."
            } else {
                "Bidhaa zilizopo ni: ${
                    products.joinToString(", ") { product ->
                        "${product.name} (TSh ${formatTsh(product.price)}, stock ${product.stock})"
                    }
                }."
            }
        listOf("malipo", "lipa vipi", "payment", "pay").any { it in question } ->
            "Kwa malipo, tuma aina ya bidhaa na kiasi unachohitaji ili nikusaidie kuhesabu jumla na njia ya malipo."
        listOf("saa ngapi", "mnafungua", "opening hours", "what time").any { it in question } ->
            "Tuma muda au siku unayotaka kuja ili nikupatie taarifa sahihi ya ufunguzi."
        listOf("namba", "contact", "wasiliana", "simu").any { it in question } ->
            "Tuma namba yako au eneo lako ili tusiweze kukuunganisha na msaada unaohitaji."
        "sku" in question ->
            "Tuma SKU ya bidhaa kwa mfano SKU-1234 ili niweze kutambua bidhaa na kukupa bei sahihi."
        "bei" in question || "gharama" in question || "shughuli" in question ->
            "Bei ya sasa ipo kwenye orodha yetu. Nipe jina la bidhaa ili nikupatie bei sahihi."
        "leta" in question || "delivery" in question || "usafirishaji" in question ->
            "Ndiyo, tunaweza kuleta. Tuma eneo lako na bidhaa unayotaka ili nikupatie gharama ya usafirishaji."
        "habari" in question || "shikamoo" in question ->
            "Habari! Karibu Duka la Singida. Ninaweza kukusaidia vipi?"
        "asante" in question ->
            "Karibu sana. Ikiwa una swali lingine, niandikie sasa."
        else ->
            "Asante kwa ujumbe wako. Nimeupokea na ninaweza kukusaidia mara moja. Taja bidhaa au huduma unayoihitaji."
    }
}

private fun calculationReply(question: String): String? {
    val quantity = extractQuantity(question)
    val hasTray = "trei" in question || "tray" in question
    val hasCrate = "crate" in question || "creti" in question
    val crateCount = if (hasCrate && quantity != null && quantity != 25.0) quantity else 1.0
    val trayCount = if (hasTray && quantity != null) quantity else 1.0
    val unitQuantity = quantity ?: 1.0

    val isEnglish = listOf("rice", "sugar", "salt", "eggs", "soda", "soap").any { it in question }
    val unit = if (isEnglish) "unit" else "kipande"

    return when {
        "mchele" in question || "rice" in question -> {
            val min = unitQuantity * 2_000
            val max = unitQuantity * 3_000
            if (isEnglish) {
                "Rice ${formatQuantity(unitQuantity)} kg: TSh ${formatTsh(min)} - TSh ${formatTsh(max)}."
            } else {
                "Mchele kilo ${formatQuantity(unitQuantity)}: TSh ${formatTsh(min)} - TSh ${formatTsh(max)}."
            }
        }
        "sukari" in question || "sugar" in question -> {
            val total = unitQuantity * 2_000
            if (isEnglish) {
                "Sugar ${formatQuantity(unitQuantity)} kg: TSh ${formatTsh(total)}."
            } else {
                "Sukari kilo ${formatQuantity(unitQuantity)}: TSh ${formatTsh(total)}."
            }
        }
        "chumvi" in question || "salt" in question -> {
            val total = unitQuantity * 500
            if (isEnglish) {
                "Salt ${formatQuantity(unitQuantity)} $unit: TSh ${formatTsh(total)}."
            } else {
                "Chumvi ${formatQuantity(unitQuantity)} $unit: TSh ${formatTsh(total)}."
            }
        }
        "mayai" in question || "eggs" in question -> {
            if (hasTray) {
                val eggs = trayCount * 30
                val total = eggs * 500
                if (isEnglish) {
                    "Egg tray ${formatQuantity(trayCount)} (${formatQuantity(eggs)} eggs): TSh ${formatTsh(total)}."
                } else {
                    "Trei ${formatQuantity(trayCount)} ya mayai (mayai ${formatQuantity(eggs)}): TSh ${formatTsh(total)}."
                }
            } else {
                val total = unitQuantity * 500
                if (isEnglish) {
                    "Eggs ${formatQuantity(unitQuantity)}: TSh ${formatTsh(total)}."
                } else {
                    "Mayai ${formatQuantity(unitQuantity)}: TSh ${formatTsh(total)}."
                }
            }
        }
        "soda" in question -> {
            if (hasCrate) {
                val bottles = crateCount * 25
                val total = bottles * 1_000
                "Creti ${formatQuantity(crateCount)} ya soda (soda ${formatQuantity(bottles)}): TSh ${formatTsh(total)}."
            } else {
                val total = unitQuantity * 1_000
                "Soda ${formatQuantity(unitQuantity)}: TSh ${formatTsh(total)}."
            }
        }
        ("sabuni" in question || "soap" in question) &&
            ("unga" in question || "powder" in question) -> {
            val isLarge = "kubwa" in question || "large" in question
            val price = if (isLarge) 1_000 else 500
            val total = unitQuantity * price
            val size = if (isLarge) "kubwa" else "ndogo"
            if (isEnglish) {
                "Powder soap $size ${formatQuantity(unitQuantity)}: TSh ${formatTsh(total)}."
            } else {
                "Sabuni ya unga $size ${formatQuantity(unitQuantity)}: TSh ${formatTsh(total)}."
            }
        }
        ("sabuni" in question || "soap" in question) &&
            ("kipande" in question || "bar" in question) -> {
            val min = unitQuantity * 600
            val max = unitQuantity * 4_000
            if (isEnglish) {
                "Bar soap ${formatQuantity(unitQuantity)}: TSh ${formatTsh(min)} - TSh ${formatTsh(max)}."
            } else {
                "Sabuni ya kipande ${formatQuantity(unitQuantity)}: TSh ${formatTsh(min)} - TSh ${formatTsh(max)}."
            }
        }
        else -> null
    }
}

private fun extractQuantity(question: String): Double? {
    val patterns = listOf(
        Regex("""(?i)(\d+(?:[.,]\d+)?)\s*(?:kg|kilo|kilogramu|kl)\b"""),
        Regex("""(?i)(?:kg|kilo|kilogramu|kl)\s*(\d+(?:[.,]\d+)?)\b"""),
        Regex("""(?i)(?:trei|tray|crate|creti)\s*(?:la\s*)?(?:mayai|soda)?\s*(\d+(?:[.,]\d+)?)\b"""),
        Regex("""(?i)(\d+(?:[.,]\d+)?)\s*(?:trei|tray|crate|creti)\b"""),
        Regex("""(?i)(?:mchele|sukari|chumvi|mayai|soda|sabuni|rice|sugar|salt|eggs|soap)\s*(?:ya\s+|za\s+|la\s+|of\s+)?(?:unga|kipande|ndogo|kubwa|mchele|mayai|soda|powder|bar)?\s*(\d+(?:[.,]\d+)?)\b"""),
        Regex("""(?i)(\d+(?:[.,]\d+)?)\s*(?:mchele|sukari|chumvi|mayai|soda|sabuni|rice|sugar|salt|eggs|soap)\b""")
    )
    return patterns.asSequence()
        .mapNotNull { pattern -> pattern.find(question)?.groupValues?.get(1) }
        .firstOrNull()
        ?.replace(',', '.')
        ?.toDoubleOrNull()
}

private fun formatQuantity(quantity: Double): String =
    if (quantity % 1.0 == 0.0) {
        quantity.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", quantity)
    }

private fun formatTsh(amount: Double): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("sw-TZ")).format(amount.toLong())

private fun catalogReply(question: String): String? {
    val products = listOf(
        "unga" to "Unga unapatikana. Tuma ukubwa wa mfuko (kwa mfano kilo 1, 5 au 10) ili nikupatie bei.",
        "mafuta" to "Mafuta ya kupikia yanapatikana. Tuma aina na kiasi unachohitaji ili nikupatie bei.",
        "mchele" to "Mchele unapatikana. Tuma aina na ukubwa wa mfuko ili nikupatie bei.",
        "mayai" to "Mayai yanapatikana. Tuma idadi unayotaka ili nikupatie bei.",
        "sukari" to "Sukari inapatikana. Tuma kiasi unachohitaji ili nikupatie bei.",
        "chumvi" to "Chumvi inapatikana. Tuma aina na kiasi unachohitaji.",
        "sabuni" to "Sabuni ya kuosha na ya kuoga zinapatikana. Tuma aina unayoihitaji.",
        "chai" to "Chai ya pakiti inapatikana. Tuma chapa na kiasi.",
        "dawa ya meno" to "Dawa ya meno inapatikana. Tuma chapa unayoihitaji.",
        "deterjenti" to "Deterjenti inapatikana. Tuma aina na kiasi."
    )
    return products.firstOrNull { (name, _) -> name in question }?.second
}

private fun englishReply(question: String): String = when {
    "price" in question -> "Please tell me the product name or SKU so I can give you the current price."
    "delivery" in question -> "We offer delivery. Send your location and the products you need."
    "hello" in question -> "Hello! Welcome to Duka Support Singida. How can I help you?"
    "thanks" in question -> "You're welcome. Let me know if you need anything else."
    "flour" in question -> "Flour is available. Please tell me the package size."
    "rice" in question -> "Rice is available. Please tell me the type and package size."
    "oil" in question -> "Cooking oil is available. Please tell me the size."
    "eggs" in question -> "Eggs are available. Please tell me how many you need."
    "sugar" in question -> "Sugar is available. Please tell me the quantity."
    "salt" in question -> "Salt is available. Please tell me the type and quantity."
    "soap" in question -> "Soap is available. Please tell me the type."
    "tea" in question -> "Tea is available. Please tell me the brand and quantity."
    "toothpaste" in question -> "Toothpaste is available. Please tell me the brand."
    else -> "Thank you for your message. Please tell me the product or SKU you need."
}

@Suppress("DEPRECATION")
private fun createMediaRecorder(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder() 