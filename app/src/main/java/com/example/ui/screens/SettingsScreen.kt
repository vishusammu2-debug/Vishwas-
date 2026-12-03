package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.data.UserProfile
import com.example.floating.NuetronFloatingService
import com.example.i18n.NuetronLanguages
import com.example.ui.components.NuetronGlassCard
import com.example.ui.components.NuetronOutlinedButton
import com.example.ui.components.NuetronPrimaryButton
import com.example.ui.components.SectionTitle
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.SilverMuted
import com.example.viewmodel.NuetronViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    floatingRunning: Boolean,
    viewModel: NuetronViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val selectedLang = profile?.languageCode ?: "en-IN"
    val uttaraKannada = profile?.uttaraKannadaDialect ?: false
    val maleVoice = profile?.maleVoice ?: true
    val wakePhrase = profile?.wakePhraseEnabled ?: false
    val ageConfirmed = profile?.ageConfirmed ?: true
    val guardianConsent = profile?.guardianConsent ?: true

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            val intent = Intent(context, NuetronFloatingService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && Settings.canDrawOverlays(context)) {
            val intent = Intent(context, NuetronFloatingService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }

        // All 17 Indian Languages + Uttara Kannada Dialect
        item {
            NuetronGlassCard {
                SectionTitle(
                    title = "17 Indian Languages",
                    subtitle = "Instant switching across UI, AI, Voice, and RTL (Urdu)"
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NuetronLanguages.all17Languages.forEach { lang ->
                        FilterChip(
                            selected = selectedLang == lang.code,
                            onClick = { viewModel.updateLanguage(lang.code) },
                            label = { Text("${lang.nativeName} (${lang.englishName})") },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }

                if (selectedLang == "kn-IN") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Uttara Kannada Dialect (ಉತ್ತರ ಕನ್ನಡ)", style = MaterialTheme.typography.titleMedium, color = IcyCyan)
                            Text("Karwar, Sirsi, Kumta & Honnavar conversational phrasing", style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                        }
                        Switch(
                            checked = uttaraKannada,
                            onCheckedChange = { viewModel.updateLanguage("kn-IN", it) }
                        )
                    }
                }
            }
        }

        // Floating Neural Core System Bubble
        item {
            NuetronGlassCard(borderColor = ElectricBlue.copy(alpha = 0.6f)) {
                SectionTitle(
                    title = "Floating Neural Core Overlay",
                    subtitle = "System-wide draggable N bubble (Android 15 optimized)"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (floatingRunning) "Status: Active on screen" else "Status: Inactive",
                    style = MaterialTheme.typography.labelSmall,
                    color = IcyCyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NuetronPrimaryButton(
                        text = if (floatingRunning) "Stop Floating Core" else "Launch Floating Core",
                        onClick = {
                            if (floatingRunning) {
                                context.stopService(Intent(context, NuetronFloatingService::class.java))
                            } else if (!Settings.canDrawOverlays(context)) {
                                val permIntent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                overlayLauncher.launch(permIntent)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ContextCompat.startForegroundService(context, Intent(context, NuetronFloatingService::class.java))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "toggle_floating_service_btn"
                    )
                }
            }
        }

        // Voice & Wake Phrase Preferences
        item {
            NuetronGlassCard {
                SectionTitle(title = "Voice & Assistant Preferences")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Prefer Male TTS Voice", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        Text("Uses device male voice when available", style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                    }
                    Switch(
                        checked = maleVoice,
                        onCheckedChange = { viewModel.updateProfileToggle("maleVoice", it) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("\"Hey NUETRON\" Wake Phrase", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        Text("Detects wake phrase in active assistant listening", style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                    }
                    Switch(
                        checked = wakePhrase,
                        onCheckedChange = { viewModel.updateProfileToggle("wakePhraseEnabled", it) }
                    )
                }
            }
        }

        // Age, Guardian Consent & Privacy
        item {
            NuetronGlassCard {
                SectionTitle(
                    title = "Account, Privacy & Compliance",
                    subtitle = "${profile?.displayName ?: "NUETRON User"} • ${profile?.email.orEmpty()}"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Age & Eligibility Confirmed", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        Text("Required for rewards & voluntary contributions", style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                    }
                    Switch(
                        checked = ageConfirmed,
                        onCheckedChange = { viewModel.updateProfileToggle("ageConfirmed", it) }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Guardian Consent (if minor)", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        Text("Confirmed guardian approval where legally required", style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                    }
                    Switch(
                        checked = guardianConsent,
                        onCheckedChange = { viewModel.updateProfileToggle("guardianConsent", it) }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NuetronOutlinedButton(
                        text = "Sign Out",
                        onClick = {
                            context.stopService(Intent(context, NuetronFloatingService::class.java))
                            signOut(credentialManager, scope)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "sign_out_btn"
                    )
                    NuetronOutlinedButton(
                        text = "Delete Account",
                        onClick = { showDeleteConfirm = true },
                        borderColor = CrimsonError,
                        modifier = Modifier.weight(1f),
                        testTag = "delete_account_btn"
                    )
                }
            }
            Spacer(modifier = Modifier.height(84.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete NUETRON Account & Data?") },
            text = {
                Text("This permanently deletes your profile, conversations, reminders, consent records, and watchlist from Firestore.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            viewModel.wipeUserDataBeforeSignOut()
                            runCatching { Firebase.auth.currentUser?.delete()?.await() }
                            signOut(credentialManager, scope)
                        }
                    }
                ) {
                    Text("Delete Permanently", color = CrimsonError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
