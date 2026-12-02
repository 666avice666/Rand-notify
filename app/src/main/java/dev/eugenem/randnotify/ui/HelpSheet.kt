package dev.eugenem.randnotify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Help & Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )

            Text(
                text = "Quick Shortcuts",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            OutlinedButton(
                onClick = { SettingsIntents.openNotificationAccess(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Notification Access Settings")
            }

            OutlinedButton(
                onClick = { SettingsIntents.openSoundSettings(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("System Sound Settings")
            }

            OutlinedButton(
                onClick = { SettingsIntents.openAppInfo(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("App Info (for Restricted Settings / Battery)")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "FAQ",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            FaqItem(
                question = "Why am I hearing two sounds?",
                answer = "Open System Sound Settings -> Default notification sound and choose None. Do not lower Notification volume to 0 — RandNotify uses it to play your sounds. Messengers like Telegram or WhatsApp may define their own per-app sound; set them to None in their own notification settings if they still chime.",
            )

            FaqItem(
                question = "Why do sounds overlap or play too long?",
                answer = "By design, RandNotify never cuts off a playing sound and imposes no length limit. Rapid notifications play simultaneously, and track length is entirely up to you.",
            )

            FaqItem(
                question = "How does it handle DND, Silent, and Volume?",
                answer = "Your phone always takes priority. RandNotify stays silent during Do Not Disturb, Silent/Vibrate mode, or active calls, and plays at your system Notification volume.",
            )

            FaqItem(
                question = "App stopped playing sounds in the background?",
                answer = "Some OEMs (Samsung, Xiaomi, OnePlus, etc.) aggressively kill background listeners. Open App Info -> Battery and set RandNotify to Unrestricted. The app is purely event-driven and uses negligible battery.",
            )

            FaqItem(
                question = "Can't enable Notification Access (Android 13+)?",
                answer = "For APKs installed from GitHub, Android locks sensitive permissions until approved. Open App Info, tap the 3-dot menu in the top right, select \"Allow restricted settings\", then return to Notification Access.",
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "Supported Formats",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "MP3, OGG, WAV, M4A, AAC, FLAC, OPUS",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FaqItem(
    question: String,
    answer: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = question,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = answer,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
