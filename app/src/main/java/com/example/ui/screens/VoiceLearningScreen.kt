package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.EducationBoard
import com.example.ui.components.StatusBanner
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.util.VoiceHelper

@Composable
fun VoiceLearningScreen(
    profile: UserProfileEntity?,
    viewModel: AiStudioViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.voiceState.collectAsStateWithLifecycle()
    val messages by viewModel.voiceMessages.collectAsStateWithLifecycle()
    val studyColors = LocalStudyColors.current
    val voiceHelper = remember(context) { VoiceHelper(context) }

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val subject = profile?.lastSubject ?: "Science"

    LaunchedEffect(Unit) {
        voiceHelper.initTts()
    }
    DisposableEffect(Unit) {
        onDispose { voiceHelper.release() }
    }

    fun beginListening() {
        viewModel.setVoiceListening(true)
        voiceHelper.startListening(
            onPartialResult = { partial -> viewModel.setVoiceTranscript(partial) },
            onFinalResult = { finalTxt ->
                viewModel.setVoiceListening(false)
                if (finalTxt.isNotBlank()) viewModel.setVoiceTranscript(finalTxt)
            },
            onError = { err -> viewModel.setVoiceError(err) },
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginListening() else viewModel.setVoiceError("Microphone permission denied. Type or edit your question below.")
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.attachFileToVoice(context, uri, isPdf = false)
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.attachFileToVoice(context, uri, isPdf = true)
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.isListening) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mic_scale",
    )
    val micBgColor by animateColorAsState(
        targetValue = if (state.isListening) studyColors.weak else studyColors.pink,
        label = "mic_color",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Studio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("VOICE STUDIO · $subject", style = MonoLabelStyle, color = studyColors.pink)
                Text("Auto read-aloud replies", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isSpeaking) {
                    OutlinedButton(
                        onClick = {
                            voiceHelper.stopSpeaking()
                            viewModel.setVoiceSpeaking(false)
                        },
                        modifier = Modifier.height(48.dp).padding(end = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mute")
                    }
                }
                Switch(checked = state.autoReadAloud, onCheckedChange = { viewModel.setVoiceAutoRead(it) })
            }
        }
        HorizontalDivider(color = studyColors.hairlineBorder)

        // Conversation Stream
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.error != null) {
                item { StatusBanner(state.error.orEmpty(), isError = true) }
            }
            if (!voiceHelper.isSpeechRecognitionAvailable) {
                item {
                    StatusBanner(
                        "On-device Speech-to-Text service is unavailable on this device/emulator. You can still type/edit transcripts, upload notes/PDFs, and use Text-to-Speech read-aloud.",
                        isError = false,
                    )
                }
            }

            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Tap the mic below to speak a question",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "You can edit the transcript, attach a textbook photo or PDF, and listen to spoken explanations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = studyColors.subtleText,
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        color = if (isUser) studyColors.pinkContainer else studyColors.cardSurface,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp,
                        ),
                        border = if (isUser) null else BorderStroke(1.dp, studyColors.hairlineBorder),
                        modifier = Modifier.widthIn(max = 560.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isUser) "YOU" else "VOICE TUTOR",
                                    style = MonoLabelStyle,
                                    color = if (isUser) studyColors.pink else studyColors.sky,
                                )
                                if (!isUser) {
                                    IconButton(
                                        onClick = {
                                            voiceHelper.speak(
                                                text = msg.content,
                                                onStart = { viewModel.setVoiceSpeaking(true) },
                                                onDone = { viewModel.setVoiceSpeaking(false) },
                                            )
                                        },
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Read aloud",
                                            tint = studyColors.sky,
                                        )
                                    }
                                }
                            }
                            Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Studio Console Dock
        HorizontalDivider(color = studyColors.hairlineBorder)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.pendingAttachment != null) {
                AssistChip(
                    onClick = { viewModel.clearPendingVoiceAttachment() },
                    label = { Text("Attached: ${state.pendingAttachment!!.fileName}") },
                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove attachment") },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Interactive Recorder Mic Button
                Box(
                    modifier = Modifier.scale(pulseScale),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = {
                            if (state.isListening) {
                                voiceHelper.stopListening()
                                viewModel.setVoiceListening(false)
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) beginListening() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = micBgColor, contentColor = Color.White),
                        modifier = Modifier.size(56.dp).testTag("voice_mic_button"),
                    ) {
                        Icon(
                            imageVector = if (state.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = if (state.isListening) "Stop Mic" else "Speak Question",
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = state.transcript,
                    onValueChange = { viewModel.setVoiceTranscript(it) },
                    label = { Text(if (state.isListening) "Listening..." else "Editable Transcript") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("voice_transcript_input"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.Image, contentDescription = "Upload photo for voice questions")
                    }
                    IconButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Upload PDF for voice questions")
                    }
                    TextButton(onClick = { viewModel.clearVoiceChat() }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
                Button(
                    onClick = {
                        viewModel.sendVoicePrompt(board, level, subject) { reply ->
                            voiceHelper.speak(
                                text = reply,
                                onStart = { viewModel.setVoiceSpeaking(true) },
                                onDone = { viewModel.setVoiceSpeaking(false) },
                            )
                        }
                    },
                    enabled = !state.isLoading && (state.transcript.isNotBlank() || state.pendingAttachment != null),
                    colors = ButtonDefaults.buttonColors(containerColor = studyColors.pink, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("voice_send_button"),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = Color.White)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ask AI")
                    }
                }
            }
        }
    }
}
