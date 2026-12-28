package com.example.calisthenicsprogress

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.calisthenicsprogress.data.CloudAccount
import com.example.calisthenicsprogress.data.WrongOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
internal fun CloudPanel() {
    val context = LocalContext.current
    val cloud = remember(context) { CloudAccount.get(context) }
    val connected by cloud.connected.collectAsState()
    val message by cloud.message.collectAsState()
    val last by cloud.lastSync.collectAsState()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun perform(action: suspend (Activity) -> Unit) {
        if (busy) return
        busy = true
        error = ""
        scope.launch {
            try {
                action(context as Activity)
            } catch (e: CancellationException) {
                throw e
            } catch (_: GetCredentialCancellationException) {
                error = "Cancelled"
            } catch (_: WrongOwner) {
                error = "This device has another profile. Use the original Google account."
            } catch (_: Exception) {
                error = "Action incomplete. Check your connection and Google account, then retry."
            } finally {
                busy = false
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cloud save", style = MaterialTheme.typography.titleLarge)
            when {
                !cloud.configured -> Text("Local only • Firebase is not configured in this build.")
                !connected -> {
                    Text("Optional. Signing in merges this device’s training history, skills, XP and achievements with your Google-linked save and enables automatic sync. No videos are uploaded.")
                    Text("Local progress stays on this device after sign-out. Use only your own device and account.")
                    Button(enabled = !busy, onClick = { perform { cloud.connect(it) } }) {
                        Text("Sign in with Google")
                    }
                }
                else -> {
                    Text(message)
                    if (last > 0) Text("Last sync • " + DateFormat.getDateTimeInstance().format(Date(last)))
                    Button(enabled = !busy, onClick = { cloud.queue() }) { Text("Sync now") }
                    TextButton(enabled = !busy, onClick = { perform { cloud.disconnect(it, false) } }) {
                        Text("Sign out • keep local progress")
                    }
                    TextButton(enabled = !busy, onClick = { confirm = true }) {
                        Text("Delete cloud account and save", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete cloud save?") },
        text = { Text("This permanently removes the app account and synced progress. Your Google account and local progress stay intact. Confirm with Google to continue.") },
        confirmButton = { TextButton(onClick = {
            confirm = false
            perform { cloud.disconnect(it, true) }
        }) { Text("Delete permanently") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
    )
}
