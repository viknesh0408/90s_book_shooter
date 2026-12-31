package com.yuvinatech.bookshooter.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.yuvinatech.bookshooter.game.GameSettings
import com.yuvinatech.bookshooter.online.OnlineRoomClient
import com.yuvinatech.bookshooter.online.OnlineSession
import com.yuvinatech.bookshooter.online.RoomSnapshot
import com.yuvinatech.bookshooter.ui.theme.NotebookColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OnlineLobbyDialog(
    initialServerUrl: String,
    playerName: String,
    settings: GameSettings,
    onSaveServerUrl: (String) -> Unit,
    onMatchReady: (OnlineSession, RoomSnapshot) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(initialServerUrl) }
    var joinCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var waitingSession by remember { mutableStateOf<OnlineSession?>(null) }

    // Poll waiting room until Player 2 joins
    LaunchedEffect(waitingSession) {
        val session = waitingSession ?: return@LaunchedEffect
        while (true) {
            delay(1000)
            val result = OnlineRoomClient.fetchRoom(session.serverUrl, session.roomCode, settings)
            result.onSuccess { snap ->
                if (snap.status == "playing") {
                    onMatchReady(session, snap)
                    return@LaunchedEffect
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = NotebookColors.PaperCard,
            border = BorderStroke(2.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NotebookColors.HighlighterYellow,
                    border = BorderStroke(1.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.25f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = NotebookColors.Player1Ink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ONLINE MULTIPLAYER",
                            fontFamily = HandwritingFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = NotebookColors.Player1Ink
                        )
                    }
                }

                val activeWaiting = waitingSession
                if (activeWaiting == null) {
                    Text(
                        text = "Enter your relay server URL (LAN: http://PC-IP:3000 or your hosted https:// URL).",
                        fontSize = 11.sp,
                        color = NotebookColors.InkMuted
                    )

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Relay Server URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NotebookColors.Player1Ink,
                            unfocusedBorderColor = NotebookColors.RuleLineBlue
                        )
                    )

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onSaveServerUrl(serverUrl.trim())
                            scope.launch {
                                val res = OnlineRoomClient.createRoom(serverUrl, playerName, settings)
                                isLoading = false
                                res.onSuccess { snap ->
                                    val token = snap.token ?: return@onSuccess
                                    waitingSession = OnlineSession(
                                        serverUrl = serverUrl.trim(),
                                        roomCode = snap.code,
                                        token = token,
                                        myPlayerIndex = snap.playerIndex ?: 0
                                    )
                                }.onFailure { err ->
                                    errorMessage = err.message
                                }
                            }
                        },
                        enabled = !isLoading && serverUrl.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NotebookColors.Player1Ink,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            if (isLoading) "CONNECTING..." else "CREATE ROOM",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { if (it.length <= 6) joinCode = it.uppercase() },
                            label = { Text("Room Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NotebookColors.Player2Ink,
                                unfocusedBorderColor = NotebookColors.RuleLineBlue
                            )
                        )
                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                onSaveServerUrl(serverUrl.trim())
                                scope.launch {
                                    val res = OnlineRoomClient.joinRoom(serverUrl, joinCode, playerName, settings)
                                    isLoading = false
                                    res.onSuccess { snap ->
                                        val token = snap.token ?: return@onSuccess
                                        onMatchReady(
                                            OnlineSession(
                                                serverUrl = serverUrl.trim(),
                                                roomCode = snap.code,
                                                token = token,
                                                myPlayerIndex = snap.playerIndex ?: 1
                                            ),
                                            snap
                                        )
                                    }.onFailure { err ->
                                        errorMessage = err.message
                                    }
                                }
                            },
                            enabled = !isLoading && joinCode.length >= 4 && serverUrl.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NotebookColors.Player2Ink,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Text("JOIN", fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color.White)
                        }
                    }

                    errorMessage?.let { msg ->
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NotebookColors.RedPen
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("CANCEL", color = NotebookColors.InkCharcoal, fontWeight = FontWeight.Bold)
                    }
                } else {
                    // Waiting for opponent state
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SHARE THIS ROOM CODE",
                            fontFamily = HandwritingFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = NotebookColors.InkMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(NotebookColors.HighlighterYellow)
                                .padding(horizontal = 22.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = activeWaiting.roomCode,
                                fontFamily = HandwritingFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 30.sp,
                                letterSpacing = 4.sp,
                                color = NotebookColors.InkCharcoal
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cb?.setPrimaryClip(ClipData.newPlainText("Room Code", activeWaiting.roomCode))
                                    Toast.makeText(context, "Code copied!", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = NotebookColors.Player1Ink)
                            }
                            IconButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my Book Shooter '90s match! Room Code: ${activeWaiting.roomCode}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Room Code"))
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = NotebookColors.Player2Ink)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = NotebookColors.Player1Ink,
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Waiting for Player 2 to join...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = NotebookColors.InkMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { waitingSession = null },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("CANCEL ROOM", color = NotebookColors.RedPen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
