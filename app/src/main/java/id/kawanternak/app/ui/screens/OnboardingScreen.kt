package id.kawanternak.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kawanternak.app.data.db.SpeciesProfileEntity
import id.kawanternak.app.ui.i18n.AppStrings

@Composable
fun OnboardingScreen(
    speciesAll: List<SpeciesProfileEntity>,
    onFinish: (
        language: String,
        currency: String,
        weightUnit: String,
        farmName: String,
        selections: Map<String, Pair<Boolean, Set<String>>>
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var language by remember { mutableStateOf("id") }
    var currency by remember { mutableStateOf("IDR") }
    var weightUnit by remember { mutableStateOf("kg") }
    var farmName by remember { mutableStateOf("") }

    val selectedMap = remember { mutableStateMapOf<String, Boolean>() }
    val purposesMap = remember { mutableStateMapOf<String, Set<String>>() }

    LaunchedEffect(speciesAll) {
        speciesAll.forEach { p ->
            if (!selectedMap.containsKey(p.code)) {
                selectedMap[p.code] = false
                purposesMap[p.code] = p.enabledPurposesCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            }
        }
    }

    val s = AppStrings.of(language)

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(s.appTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("${s.onboardingStepLabel} $step / 4", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { step / 4f }, modifier = Modifier.fillMaxWidth())
            }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) {
                            Text(s.back)
                        }
                    }
                    Button(
                        onClick = {
                            if (step < 4) {
                                step++
                            } else {
                                val finalMap = speciesAll.associate { p ->
                                    val isAct = selectedMap[p.code] == true
                                    val purp = purposesMap[p.code].orEmpty().ifEmpty { setOf("GROWOUT") }
                                    p.code to (isAct to purp)
                                }
                                // Pastikan minimal 1 profil aktif jika user langsung lanjut
                                val adjusted = if (finalMap.values.any { it.first }) finalMap else finalMap.mapValues { (k, v) ->
                                    if (k == "CUSTOM") true to v.second else v
                                }
                                onFinish(language, currency, weightUnit, farmName, adjusted)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (step < 4) s.next else s.finishAndStart)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (step) {
                1 -> {
                    Text(s.pickLanguageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(selected = language == "id", onClick = { language = "id" }, label = { Text("Bahasa Indonesia") })
                        FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") })
                    }
                    Text("Mata Uang / Currency", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("IDR", "USD").forEach { cur ->
                            FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur) })
                        }
                    }
                    Text("Satuan Bobot / Weight", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("kg", "lb").forEach { u ->
                            FilterChip(selected = weightUnit == u, onClick = { weightUnit = u }, label = { Text(u) })
                        }
                    }
                    OutlinedTextField(
                        value = farmName,
                        onValueChange = { farmName = it },
                        label = { Text(s.farmNameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                2 -> {
                    Text(s.pickSpeciesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(s.pickSpeciesHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    speciesAll.forEach { p ->
                        val active = selectedMap[p.code] == true
                        Card(
                            onClick = { selectedMap[p.code] = !active },
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == "en") p.displayNameEn else p.displayNameId,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Mode: ${p.unitModeDefault}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(checked = active, onCheckedChange = { selectedMap[p.code] = it })
                            }
                        }
                    }
                }

                3 -> {
                    Text(s.pickPurposeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val chosen = speciesAll.filter { selectedMap[it.code] == true }
                    if (chosen.isEmpty()) {
                        Text(
                            if (language == "en") "No species selected yet; 'Other (Custom)' will be activated."
                            else "Belum ada komoditas dipilih; profil 'Lainnya (Kustom)' akan diaktifkan otomatis.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        chosen.forEach { p ->
                            val set = purposesMap[p.code].orEmpty().toMutableSet()
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (language == "en") p.displayNameEn else p.displayNameId, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("GROWOUT" to s.purposeGrowout, "YIELD" to s.purposeYield, "BREEDING" to s.purposeBreeding).forEach { (code, label) ->
                                            val sel = set.contains(code)
                                            FilterChip(
                                                selected = sel,
                                                onClick = {
                                                    val copy = purposesMap[p.code].orEmpty().toMutableSet()
                                                    if (sel && copy.size > 1) copy.remove(code) else copy.add(code)
                                                    purposesMap[p.code] = copy
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    val chosenNames = speciesAll.filter { selectedMap[it.code] == true }
                        .joinToString(", ") { if (language == "en") it.displayNameEn else it.displayNameId }
                        .ifBlank { if (language == "en") "Other (Custom)" else "Lainnya (Kustom)" }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.readyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(s.readyDesc, style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider()
                            Text("Bahasa: ${language.uppercase()} | $currency | $weightUnit", style = MaterialTheme.typography.labelLarge)
                            Text("Komoditas aktif: $chosenNames", style = MaterialTheme.typography.labelLarge)
                            if (farmName.isNotBlank()) {
                                Text("Nama usaha: $farmName", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
