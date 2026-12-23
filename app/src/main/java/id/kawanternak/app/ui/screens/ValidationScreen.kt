package id.kawanternak.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kawanternak.app.ui.ValidationSession
import id.kawanternak.app.ui.i18n.AppStrings

/** ZONA MERAH: Validasi 1-Tap bebas iklan dengan peringatan Withdrawal & COI. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValidationScreen(
    strings: AppStrings,
    session: ValidationSession,
    busy: Boolean,
    onRemoveCard: (Int) -> Unit,
    onCommit: () -> Unit,
    onCancel: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.validateTitle) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text(strings.discard)
                    }
                    Button(
                        onClick = onCommit,
                        enabled = !busy && session.cards.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.commitAll)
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (session.rawText.isNotBlank()) {
                Text("\"${session.rawText}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            session.warnings.forEach { w ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (w.level == "DANGER") MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (w.level == "DANGER") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(w.message, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (session.cards.isEmpty()) {
                Text("Tidak ada kartu transaksi terdeteksi.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                session.cards.forEachIndexed { idx, card ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AssistChip(onClick = {}, label = { Text("${card.cardType} • ${card.speciesCode}") })
                                Text(card.summary.ifBlank { card.targetLabel.ifBlank { card.cardType } }, fontWeight = FontWeight.Bold)
                                val details = buildList {
                                    if (card.targetLabel.isNotBlank()) add("Target: ${card.targetLabel}")
                                    if (card.targetLocation.isNotBlank()) add("Lokasi: ${card.targetLocation}")
                                    card.qty?.let { add("Qty: $it") }
                                    card.qtyReject?.let { if (it > 0) add("Rusak/Retak: $it") }
                                    card.weightKg?.let { add("Bobot: $it kg") }
                                    card.amount?.let { add("Nominal: Rp${it.toLong()}") }
                                    card.withdrawalDays?.let { if (it > 0) add("Tahan panen: $it hari") }
                                    card.medicineName?.takeIf { it.isNotBlank() }?.let { add("Obat: $it") }
                                }.joinToString(" | ")
                                if (details.isNotBlank()) {
                                    Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onRemoveCard(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus kartu")
                            }
                        }
                    }
                }
            }

            if (session.followUpNote.isNotBlank()) {
                Text("Catatan AI: ${session.followUpNote}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
