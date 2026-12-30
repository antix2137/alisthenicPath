package com.example.calisthenicsprogress

import android.app.Activity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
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
internal fun CloudPanel(expanded:Boolean,toggle:()->Unit) {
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

    Pane {
        val synced=connected && last>0 && message=="Synced"
        DashTitle(Icons.Outlined.Cloud,"Cloud save",when{
            synced->"✓ Synced"
            connected->"Connected"
            else->"Local only"
        },toggle)
        if(connected && !synced && !expanded)Label(message,size=12,color=Mist)
        if(expanded || busy || error.isNotEmpty()) {
            when {
                !cloud.configured -> Text(words("Local only • Firebase is not configured in this build."))
                !connected -> {
                    Text(words("Optional. Signing in merges this device’s training history, skills, XP and achievements with your Google-linked save and enables automatic sync. No videos are uploaded."))
                    Text(words("Local progress stays on this device after sign-out. Use only your own device and account."))
                    Button(enabled = !busy, onClick = { perform { cloud.connect(it) } }) {
                        Text(words("Sign in with Google"))
                    }
                }
                else -> {
                    Text(message)
                    if (last > 0) Text("Last sync • " + DateFormat.getDateTimeInstance().format(Date(last)))
                    Button(enabled = !busy, onClick = { cloud.queue() }) { Text(words("Sync now")) }
                    TextButton(enabled = !busy, onClick = { perform { cloud.disconnect(it, false) } }) {
                        Text(words("Sign out • keep local progress"))
                    }
                    TextButton(enabled = !busy, onClick = { confirm = true }) {
                        Text(words("Delete cloud account and save"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(words("Delete cloud save?")) },
        text = { Text(words("This permanently removes the app account and synced progress. Your Google account and local progress stay intact. Confirm with Google to continue.")) },
        confirmButton = { TextButton(onClick = {
            confirm = false
            perform { cloud.disconnect(it, true) }
        }) { Text(words("Delete permanently")) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(words("Cancel")) } }
    )
}

