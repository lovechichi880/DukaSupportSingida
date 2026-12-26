package com.example.dukasupportsingida

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.example.dukasupportsingida.ui.theme.DukaSupportSingidaTheme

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

