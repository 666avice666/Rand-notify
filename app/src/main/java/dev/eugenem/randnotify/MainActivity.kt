package dev.eugenem.randnotify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.eugenem.randnotify.ui.HelpSheet
import dev.eugenem.randnotify.ui.MainScreen
import dev.eugenem.randnotify.ui.MainViewModel
import dev.eugenem.randnotify.ui.OnboardingScreen
import dev.eugenem.randnotify.ui.theme.RandNotifyTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            RandNotifyTheme {
                val viewModel: MainViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                var showHelpSheet by rememberSaveable { mutableStateOf(false) }

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshNotificationAccess()
                }

                LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                    viewModel.stopPreview()
                }

                Surface(modifier = Modifier.fillMaxSize()) {
                    if (uiState.isLoaded) {
                        if (!uiState.isOnboardingCompleted) {
                            OnboardingScreen(
                                hasNotificationAccess = uiState.hasNotificationAccess,
                                onGetStarted = viewModel::completeOnboarding,
                            )
                        } else {
                            MainScreen(
                                uiState = uiState,
                                events = viewModel.events,
                                onToggleEnabled = viewModel::setEnabled,
                                onTestRandom = viewModel::testRandomSound,
                                onImportSounds = viewModel::importSounds,
                                onTogglePreview = viewModel::togglePreview,
                                onDeleteSound = viewModel::deleteSound,
                                onUndoDelete = viewModel::undoDelete,
                                onCommitDelete = viewModel::commitDelete,
                                onOpenHelp = { showHelpSheet = true },
                            )

                            if (showHelpSheet) {
                                HelpSheet(onDismiss = { showHelpSheet = false })
                            }
                        }
                    }
                }
            }
        }
    }
}
