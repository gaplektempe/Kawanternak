package id.kawanternak.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.kawanternak.app.data.db.SpeciesProfileEntity
import id.kawanternak.app.domain.DraftCard

/** ZONA MERAH: Input Manual 100% offline, kolom menyesuaikan profil komoditas aktif. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualInputScreen(
    activeSpecies: List<SpeciesProfileEntity>,
    language: String,
    onCreateCard: (DraftCard) -> Unit,
    onBack: () -> Unit
) {
    val speciesOptions = activeSpecies.ifEmpty {
        listOf(
            SpeciesProfileEntity(
                code = "CUSTOM",
                displayNameId = "Lainnya (Kustom)",
                displayNameEn = "Other (Custom)",
                unitModeDefault = "BATCH",
                isActive = true
            )
        )
    }
    var selectedSpecies by remember { mutableStateOf(speciesOptions.first().code) }
    var cardType by remember { mutableStateOf("CASH") }
    var targetLabel by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var qtyRejectText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf("OUT") }
    var moveType by remember { mutableStateOf("SELL_LIVE") }
    var medicineText by remember { mutableStateOf("") }
    var withdrawalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val activePurposes = speciesOptions.firstOrNull { it.code == selectedSpecies }?.enabledPurposesCsv.orEmpty()
    val cardChoices = remember(activePurposes) {
        buildList {
            add("CASH" to "Kas")
            add("STOCK_MOVE" to "Populasi")
            add("FEED_SACK_OPEN" to "Buka Karung")
            add("FEED_SACK_FINISH" to "Habis Karung")
            if (activePurposes.contains("YIELD")) add("PRODUCTION" to "Telur/Susu")
            if (activePurposes.contains("BREEDING")) add("REPRODUCTION" to "Kawin/Tetas")
            add("HEALTH" to "Obat/Sakit")
            add("CARE" to "Perawatan")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Input Manual Offline") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Komoditas", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                speciesOptions.take(4).forEach { sp ->
                    FilterChip(
                        selected = selectedSpecies == sp.code,
                        onClick = { selectedSpecies = sp.code },
                        label = { Text(if (language == "en") sp.displayNameEn else sp.displayNameId) }
                    )
                }
            }

            Text("Jenis Catatan", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cardChoices.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (code, label) ->
                            FilterChip(
                                selected = cardType == code,
                                onClick = { cardType = code },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            if (cardType == "CASH") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = direction == "IN", onClick = { direction = "IN" }, label = { Text("Masuk (IN)") })
                    FilterChip(selected = direction == "OUT", onClick = { direction = "OUT" }, label = { Text("Keluar (OUT)") })
                }
            }

            if (cardType == "STOCK_MOVE") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SELL_LIVE" to "Jual", "BUY_IN" to "Beli", "DEATH" to "Mati", "HOME_CONSUME" to "Konsumsi").forEach { (code, label) ->
                        FilterChip(selected = moveType == code, onClick = { moveType = code }, label = { Text(label) })
                    }
                }
            }

            OutlinedTextField(
                value = targetLabel,
                onValueChange = { targetLabel = it },
                label = { Text(if (cardType.startsWith("FEED")) "Kode Karung (mis. PK-02)" else "Label Unit / Kandang / Kolam") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("Lokasi (opsional: Blok A / Kolam 2)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (cardType in listOf("STOCK_MOVE", "PRODUCTION", "REPRODUCTION")) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(if (cardType == "PRODUCTION") "Jumlah Bagus (butir/liter)" else "Jumlah (ekor)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (cardType == "PRODUCTION") {
                OutlinedTextField(
                    value = qtyRejectText,
                    onValueChange = { qtyRejectText = it },
                    label = { Text("Retak / Reject (opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (cardType in listOf("FEED_SACK_OPEN", "STOCK_MOVE", "PRODUCTION")) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Bobot kg (opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (cardType in listOf("CASH", "FEED_SACK_OPEN", "STOCK_MOVE")) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Nominal Rupiah (opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (cardType == "HEALTH") {
                OutlinedTextField(
                    value = medicineText,
                    onValueChange = { medicineText = it },
                    label = { Text("Nama Obat / Vaksin") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = withdrawalText,
                    onValueChange = { withdrawalText = it },
                    label = { Text("Masa Tahan Panen / Withdrawal (hari)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val card = DraftCard(
                        cardType = cardType,
                        speciesCode = selectedSpecies,
                        targetLabel = targetLabel.trim(),
                        targetLocation = locationLabel.trim(),
                        qty = qtyText.toIntOrNull(),
                        qtyReject = qtyRejectText.toIntOrNull(),
                        weightKg = weightText.replace(',', '.').toDoubleOrNull(),
                        amount = amountText.toDoubleOrNull(),
                        direction = if (cardType == "CASH") direction else null,
                        movementType = if (cardType == "STOCK_MOVE") moveType else null,
                        metricCode = if (cardType == "PRODUCTION") "EGG_PCS" else null,
                        eventType = if (cardType == "REPRODUCTION") "MATE" else null,
                        medicineName = medicineText.trim().takeIf { it.isNotBlank() },
                        withdrawalDays = withdrawalText.toIntOrNull(),
                        summary = notes.trim().ifBlank { "$cardType ${targetLabel.trim()}" },
                        notes = notes.trim()
                    )
                    onCreateCard(card)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Lanjut ke Validasi 1-Tap")
            }
        }
    }
}
