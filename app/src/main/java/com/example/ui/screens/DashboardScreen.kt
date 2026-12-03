package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CoreState
import com.example.data.ReminderDoc
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.i18n.NuetronLanguages
import com.example.ui.components.FloatingNeuralCoreOrb
import com.example.ui.components.NuetronGlassCard
import com.example.ui.components.NuetronOutlinedButton
import com.example.ui.components.NuetronPrimaryButton
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SubtleViolet
import com.example.viewmodel.NuetronViewModel
import com.example.voice.NuetronVoiceEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    profile: UserProfile?,
    coreState: CoreState,
    remindersState: UiState<List<ReminderDoc>>,
    voiceEngine: NuetronVoiceEngine,
    viewModel: NuetronViewModel,
    onOpenAssistant: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val langCode = profile?.languageCode ?: "en-IN"
    val uttaraKannada = profile?.uttaraKannadaDialect ?: false
    val langOption = NuetronLanguages.byCode(langCode)
    val labels = NuetronLanguages.labelsFor(langCode, uttaraKannada)

    var quickPrompt by remember { mutableStateOf("") }
    var newReminderTitle by remember { mutableStateOf("") }
    var newReminderTime by remember { mutableStateOf("Today, 6:00 PM") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCapture(context, voiceEngine)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.nuetron_logo),
                        contentDescription = stringResource(id = R.string.cd_nuetron_logo),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "NUETRON",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MetallicSilver
                        )
                        Text(
                            text = "${langOption.nativeName} • ${langOption.englishName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IcyCyan
                        )
                    }
                }
                val stateColor = when (coreState) {
                    CoreState.IDLE -> ElectricBlue
                    CoreState.LISTENING -> IcyCyan
                    CoreState.THINKING -> SubtleViolet
                    CoreState.SPEAKING -> EmeraldSuccess
                    CoreState.SLEEPING -> SilverMuted
                    CoreState.ERROR -> CrimsonError
                }
                StatusPill(label = coreState.label.uppercase(), dotColor = stateColor)
            }
        }

        // Hero Neural Core Card
        item {
            NuetronGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FloatingNeuralCoreOrb(state = coreState, size = 82.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = labels.greeting,
                            style = MaterialTheme.typography.titleMedium,
                            color = MetallicSilver
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tier: ${profile?.premiumStatus ?: "FREE"} • Voice: ${if (profile?.maleVoice != false) "Male Deep" else "Standard"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = quickPrompt,
                    onValueChange = { quickPrompt = it },
                    placeholder = { Text(labels.askPlaceholder, color = SilverMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IcyCyan,
                        unfocusedBorderColor = GlassBorder,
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
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.testTag("dashboard_mic_button")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = labels.speakNow, tint = IcyCyan)
                            }
                            IconButton(
                                onClick = {
                                    if (quickPrompt.isNotBlank()) {
                                        val prompt = quickPrompt
                                        quickPrompt = ""
                                        viewModel.sendPromptOrCommand(context, prompt, voiceEngine)
                                        onOpenAssistant()
                                    }
                                },
                                modifier = Modifier.testTag("dashboard_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = labels.send, tint = ElectricBlue)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_prompt_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NuetronPrimaryButton(
                        text = labels.navAssistant,
                        onClick = onOpenAssistant,
                        modifier = Modifier.weight(1f),
                        testTag = "open_assistant_btn"
                    )
                    NuetronOutlinedButton(
                        text = if (coreState == CoreState.SLEEPING) "Wake Core" else "Sleep Core",
                        onClick = { viewModel.setCoreSleeping(coreState != CoreState.SLEEPING) },
                        modifier = Modifier.weight(1f),
                        testTag = "toggle_core_sleep_btn"
                    )
                }
            }
        }

        // Android Voice Commands Quick Grid
        item {
            NuetronGlassCard {
                SectionTitle(
                    title = labels.quickCommandsTitle,
                    subtitle = "Safe Android intents & voice automation"
                )
                Spacer(modifier = Modifier.height(8.dp))
                val commands = listOf(
                    "Open WiFi Settings",
                    "Open YouTube",
                    "Play Pause Media",
                    "Go Home",
                    "Search web for Gemini AI",
                    "Switch to Kannada"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    commands.forEach { cmd ->
                        NuetronOutlinedButton(
                            text = cmd,
                            onClick = { viewModel.sendPromptOrCommand(context, cmd, voiceEngine) }
                        )
                    }
                }
            }
        }

        // Reminders Card
        item {
            NuetronGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AddAlert, contentDescription = null, tint = IcyCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = labels.remindersTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MetallicSilver
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newReminderTitle,
                        onValueChange = { newReminderTitle = it },
                        placeholder = { Text("Add reminder...", color = SilverMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IcyCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = MetallicSilver,
                            unfocusedTextColor = MetallicSilver
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_title_input")
                    )
                    NuetronPrimaryButton(
                        text = "Add",
                        onClick = {
                            if (newReminderTitle.isNotBlank()) {
                                viewModel.addReminder(newReminderTitle, newReminderTime)
                                newReminderTitle = ""
                            }
                        },
                        testTag = "add_reminder_btn"
                    )
                }
            }
        }

        when (remindersState) {
            is UiState.Success -> {
                if (remindersState.data.isEmpty()) {
                    item {
                        NuetronGlassCard {
                            Text(
                                text = "No reminders yet. Say \"Remind me to study at 6 PM\" or add one above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMuted
                            )
                        }
                    }
                } else {
                    items(remindersState.data, key = { it.id }) { rem ->
                        NuetronGlassCard(contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleReminder(rem.id, !rem.completed) }
                                ) {
                                    Icon(
                                        imageVector = if (rem.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = "Toggle reminder",
                                        tint = if (rem.completed) EmeraldSuccess else IcyCyan
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rem.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MetallicSilver
                                    )
                                    Text(
                                        text = rem.timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMuted
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteReminder(rem.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete reminder", tint = SilverMuted)
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    NuetronGlassCard {
                        Text(text = remindersState.message, color = CrimsonError)
                    }
                }
            }
            UiState.Loading -> Unit
        }

        // Ecosystem Shortcuts
        item {
            NuetronGlassCard {
                SectionTitle(
                    title = "NUETRON Ecosystem",
                    subtitle = "Wallet, Rewards, Universal UPI, Media & Live Trading Edu"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NuetronPrimaryButton(
                        text = "Open Hub",
                        onClick = onOpenHub,
                        modifier = Modifier.weight(1f),
                        testTag = "dash_open_hub_btn"
                    )
                    NuetronOutlinedButton(
                        text = "17 Languages",
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "dash_open_langs_btn"
                    )
                }
            }
            Spacer(modifier = Modifier.height(84.dp))
        }
    }
}
