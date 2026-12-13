package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.configureAppCheck
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.ui.MainAppScaffold
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.EconHscTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before any Firebase AI Logic / Firestore calls or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val languagePrefs = remember { LanguagePreferences(applicationContext) }
            val currentLanguage by languagePrefs.language.collectAsStateWithLifecycle()

            EconHscTheme(language = currentLanguage) {
                AppRoot(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = { languagePrefs.setLanguage(it) }
                )
            }
        }
    }
}

@Composable
private fun AppRoot(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            MainAppScaffold(
                currentUserId = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "HSC Candidate",
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage
            )
        }
    }
}
