package id.kawanternak.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.kawanternak.app.BuildConfig
import id.kawanternak.app.ads.AdPlacement
import id.kawanternak.app.ads.AdSlot
import id.kawanternak.app.ads.AdsGatewayProvider
import id.kawanternak.app.data.db.SpeciesProfileEntity
import id.kawanternak.app.data.prefs.UserSettings
import id.kawanternak.app.ui.i18n.AppStrings

/** ZONA KUNING: Banner kecil di footer & tombol ekspor/backup opsional. */
@Composable
fun SettingsScreen(
    strings: AppStrings,
    settings: UserSettings,
    speciesAll: List<SpeciesProfileEntity>,
    onSaveAiConfig: (key: String, model: String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onCoiThresholdChange: (Double) -> Unit,
    onSaveSpeciesSelection: (Map<String, Pair<Boolean, Set<String>>>) -> Unit,
    onAddCustomSpecies: (nameId: String, nameEn: String, unitMode: String) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onRestoreUri: (android.net.Uri) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var model by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var coiPct by remember(settings.coiWarnThreshold) { mutableStateOf((settings.coiWarnThreshold * 100).toInt().toString()) }
    var showSpeciesDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreUri(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Edisi: ${if (BuildConfig.ENABLE_ADS) "Publik (AdMob Test Mode)" else "Pribadi (Tanpa Iklan)"} • v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Bahasa
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bahasa / Language", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = settings.language == "id", onClick = { onLanguageChange("id") }, label = { Text("Indonesia") })
                        FilterChip(selected = settings.language == "en", onClick = { onLanguageChange("en") }, label = { Text("English") })
                    }
                    OutlinedButton(onClick = { showSpeciesDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.editSpecies)
                    }
                }
            }

            // BYO Gemini API Key
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Bridge (BYO API Key)", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text(strings.apiKeyLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text(strings.apiModelLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { onSaveAiConfig(apiKey, model) }, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.saveApiConfig)
                    }
                }
            }

            // Parameter Biologis (Ambang COI)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Peringatan Inbreeding (COI)", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = coiPct,
                            onValueChange = { coiPct = it },
                            label = { Text("Ambang % (default 12.5%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val valPct = coiPct.toDoubleOrNull() ?: 12.5
                            onCoiThresholdChange(valPct)
                        }) { Text("Simpan") }
                    }
                }
            }

            // Backup & Restore Lokal (JSON + CSV)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup & Restore Lokal", fontWeight = FontWeight.Bold)
                    Button(onClick = onExportJson, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.exportJson)
                    }
                    OutlinedButton(
                        onClick = {
                            if (BuildConfig.ENABLE_ADS && context is Activity) {
                                // Rewarded opt-in opsional hanya untuk ekspor ekstra pada flavor publik.
                                AdsGatewayProvider.instance.showOptInRewarded(
                                    activity = context,
                                    onRewardEarned = { onExportCsv() },
                                    onUnavailableOrDismissed = { reason ->
                                        onToast("$reason — CSV tetap dapat diekspor langsung.")
                                        onExportCsv()
                                    }
                                )
                            } else {
                                onExportCsv()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.exportCsv)
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.restoreJson)
                    }
                }
            }
        }

        // Banner footer Zona Kuning (auto-collapse 0 dp bila pribadi/offline/keyboard terbuka)
        AdSlot(placement = AdPlacement.SETTINGS_FOOTER_BANNER, isNative = false)
    }

    if (showSpeciesDialog) {
        val localChecks = remember {
            mutableStateMapOf<String, Boolean>().apply {
                speciesAll.forEach { put(it.code, it.isActive) }
            }
        }
        AlertDialog(
            onDismissRequest = { showSpeciesDialog = false },
            title = { Text(strings.editSpecies) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    speciesAll.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = localChecks[p.code] == true,
                                onCheckedChange = { localChecks[p.code] = it }
                            )
                            Text(
                                text = if (settings.language == "en") p.displayNameEn else p.displayNameId,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Tambah spesies kustom (mis. Puyuh)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        if (customName.isNotBlank()) {
                            onAddCustomSpecies(customName, customName, "BATCH")
                            customName = ""
                        }
                    }) { Text("+ Tambah Spesies") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val map = speciesAll.associate { p ->
                        val active = localChecks[p.code] == true
                        val purp = p.enabledPurposesCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                        p.code to (active to purp)
                    }
                    onSaveSpeciesSelection(map)
                    showSpeciesDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showSpeciesDialog = false }) { Text("Tutup") }
            }
        )
    }
}
