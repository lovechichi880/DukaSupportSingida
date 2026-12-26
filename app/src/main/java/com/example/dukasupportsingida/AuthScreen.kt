package com.example.dukasupportsingida

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.core.content.edit
import androidx.core.net.toUri
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

@Composable
internal fun LoginScreen(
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

