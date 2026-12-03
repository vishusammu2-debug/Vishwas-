package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ChatMessageDoc
import com.example.data.CoreState
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.i18n.NuetronLanguages
import com.example.ui.components.FloatingNeuralCoreOrb
import com.example.ui.components.NuetronGlassCard
import com.example.ui.components.NuetronOutlinedButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NavySurfaceHigh
import com.example.ui.theme.SilverMuted
import com.example.viewmodel.NuetronViewModel
import com.example.voice.NuetronVoiceEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(
    profile: UserProfile?,
    coreState: CoreState,
    chatState: UiState<List<ChatMessageDoc>>,
    streamingReply: String?,
    aiError: String?,
    voiceTranscript: String,
    voiceEngine: NuetronVoiceEngine,
    viewModel: NuetronViewModel
) {
    val context = LocalContext.current
    val langCode = profile?.languageCode ?: "en-IN"
    val uttaraKannada = profile?.uttaraKannadaDialect ?: false
    val maleVoice = profile?.maleVoice ?: true
    val wakePhrase = profile?.wakePhraseEnabled ?: false
    val labels = NuetronLanguages.labelsFor(langCode, uttaraKannada)

    var inputText by remember { mutableStateOf("") }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCapture(context, voiceEngine)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .widthIn(max = 760.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FloatingNeuralCoreOrb(state = coreState, size = 44.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("NUETRON AI", style = MaterialTheme.typography.titleLarge, color = MetallicSilver)
                    Text(
                        text = "${NuetronLanguages.byCode(langCode).nativeName} • ${if (wakePhrase) "\"Hey NUETRON\" Ready" else "Tap Mic"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IcyCyan
                    )
                }
            }
            Row {
                if (coreState == CoreState.SPEAKING) {
                    IconButton(onClick = { voiceEngine.stopSpeaking(); viewModel.setCoreSleeping(false) }) {
                        Icon(Icons.Filled.StopCircle, contentDescription = "Stop speaking", tint = CrimsonError)
                    }
                }
                IconButton(
                    onClick = { viewModel.clearAllChats() },
                    modifier = Modifier.testTag("clear_chats_button")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear all chats", tint = SilverMuted)
                }
            }
        }

        // Quick AI Capability Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            FilterChip(
                selected = wakePhrase,
                onClick = { viewModel.updateProfileToggle("wakePhraseEnabled", !wakePhrase) },
                label = { Text("Hey NUETRON") }
            )
            FilterChip(
                selected = maleVoice,
                onClick = { viewModel.updateProfileToggle("maleVoice", !maleVoice) },
                label = { Text(if (maleVoice) "Male Voice" else "Standard Voice") }
            )
            listOf(
                "Calculate" to "Calculate 18% GST on ₹2,499 step by step",
                "Translate" to "Translate 'Good morning, how can I help?' into ${NuetronLanguages.byCode(langCode).englishName}",
                "Summarize" to "Give me 3 key study tips for focused learning"
            ).forEach { (chipLabel, prompt) ->
                FilterChip(
                    selected = false,
                    onClick = { inputText = prompt },
                    label = { Text(chipLabel) }
                )
            }
        }

        if (voiceTranscript.isNotBlank()) {
            StatusPill(label = "Hearing: $voiceTranscript", dotColor = IcyCyan)
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (!aiError.isNullOrBlank()) {
            NuetronGlassCard(borderColor = CrimsonError, contentPadding = 12.dp) {
                Text(text = aiError, color = CrimsonError, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
                NuetronOutlinedButton(
                    text = "Dismiss",
                    onClick = { viewModel.clearAiError() }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Messages list
        Box(modifier = Modifier.weight(1f)) {
            when (chatState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = IcyCyan,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Error -> {
                    Text(
                        text = chatState.message,
                        color = CrimsonError,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Success -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (chatState.data.isEmpty() && streamingReply == null) {
                            item {
                                NuetronGlassCard {
                                    Text(
                                        text = "Ask NUETRON in any of 17 Indian languages for intelligent answers, math calculations, translations, summaries, study help, or Android voice commands.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SilverMuted
                                    )
                                }
                            }
                        }

                        items(chatState.data, key = { it.id }) { msg ->
                            val isUser = msg.role == "user"
                            NuetronGlassCard(
                                borderColor = if (isUser) ElectricBlue.copy(alpha = 0.55f) else GlassBorder,
                                contentPadding = 12.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isUser) "YOU" else "NUETRON",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUser) IcyCyan else ElectricBlue
                                    )
                                    Row {
                                        if (!isUser) {
                                            IconButton(
                                                onClick = { viewModel.speakText(voiceEngine, msg.text, langCode, maleVoice) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak response", tint = IcyCyan)
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteMessage(msg.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete message", tint = SilverMuted)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MetallicSilver
                                )
                            }
                        }

                        if (streamingReply != null) {
                            item {
                                NuetronGlassCard(borderColor = IcyCyan, contentPadding = 12.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            color = IcyCyan,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "NUETRON THINKING...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IcyCyan
                                        )
                                    }
                                    if (streamingReply.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = streamingReply,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MetallicSilver
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Input Composer
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            placeholder = { Text(labels.askPlaceholder, color = SilverMuted) },
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = IcyCyan,
                unfocusedBorderColor = GlassBorder,
                focusedContainerColor = NavySurfaceHigh.copy(alpha = 0.6f),
                unfocusedContainerColor = NavySurfaceHigh.copy(alpha = 0.4f),
                focusedTextColor = MetallicSilver,
                unfocusedTextColor = MetallicSilver
            ),
            trailingIcon = {
                Row {
                    IconButton(
                        onClick = {
                            val perm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                            if (perm == PackageManager.PERMISSION_GRANTED) {
                                viewModel.startVoiceCapture(context, voiceEngine)
                            } else {
                                audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("assistant_mic_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = labels.speakNow, tint = IcyCyan)
                    }
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                val text = inputText
                                inputText = ""
                                viewModel.sendPromptOrCommand(context, text, voiceEngine)
                            }
                        },
                        modifier = Modifier.testTag("assistant_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = labels.send, tint = ElectricBlue)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("assistant_prompt_input")
        )
    }
}
