package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiEngine
import com.example.core.LocalStatusServer
import com.example.core.NotificationHelper
import com.example.core.PreferencesManager
import com.example.core.TerminalSandbox
import com.example.core.configureAppCheck
import com.example.data.AppDatabase
import com.example.data.OpenCodeRepository
import com.example.ui.OpenCodeApp
import com.example.ui.theme.OpenCodePocketTheme
import com.example.viewmodel.ChatViewModel
import com.example.viewmodel.ToolsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase App Check BEFORE creating ViewModels or rendering UI.
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)

        enableEdgeToEdge()

        val prefsManager = PreferencesManager(applicationContext)
        val database = AppDatabase.getInstance(applicationContext)
        val repository = OpenCodeRepository(applicationContext, database)
        val aiEngine = AiEngine()
        val localServer = LocalStatusServer()
        val terminalSandbox = TerminalSandbox(applicationContext)

        val chatViewModel = ViewModelProvider(
            this,
            ChatViewModel.provideFactory(repository, aiEngine, prefsManager)
        )[ChatViewModel::class.java]

        val toolsViewModel = ViewModelProvider(
            this,
            ToolsViewModel.provideFactory(
                applicationContext,
                repository,
                aiEngine,
                prefsManager,
                localServer,
                terminalSandbox
            )
        )[ToolsViewModel::class.java]

        setContent {
            val prefs by prefsManager.state.collectAsStateWithLifecycle()
            OpenCodePocketTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset,
                fontScale = prefs.fontScale,
                layoutDensity = prefs.layoutDensity
            ) {
                OpenCodeApp(
                    prefsManager = prefsManager,
                    chatViewModel = chatViewModel,
                    toolsViewModel = toolsViewModel
                )
            }
        }
    }
}
