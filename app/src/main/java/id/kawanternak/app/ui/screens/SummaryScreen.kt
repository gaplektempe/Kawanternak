package id.kawanternak.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kawanternak.app.ads.AdPlacement
import id.kawanternak.app.ads.AdSlot
import id.kawanternak.app.data.db.AuditLogEntity
import id.kawanternak.app.data.db.CashLedgerEntity
import id.kawanternak.app.data.db.FeedSackEntity
import id.kawanternak.app.data.db.HealthLogEntity
import id.kawanternak.app.ui.i18n.AppStrings
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ZONA HIJAU: Boleh menampilkan AdSlot Banner Adaptif & Native Card di bawah grafik/ringkasan.
 * Di flavor `pribadi` atau saat offline/keyboard aktif, AdSlot otomatis runtuh menjadi 0 dp.
 */
@Composable
fun SummaryScreen(
    strings: AppStrings,
    totalHeadCount: Int,
    cashIn30d: Double,
    cashOut30d: Double,
    eggs30d: Double,
    milk30d: Double,
    withdrawals: List<HealthLogEntity>,
    feedSacks: List<FeedSackEntity>,
    recentCash: List<CashLedgerEntity>,
    recentAudits: List<AuditLogEntity>,
    onUndoLast: () -> Unit
) {
    val nf = NumberFormat.getNumberInstance(Locale("id", "ID"))
    val df = SimpleDateFormat("dd MMM", Locale("id", "ID"))

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.summaryTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onUndoLast) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo")
                }
            }

            if (withdrawals.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.withdrawalActive, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        withdrawals.forEach { w ->
                            val dateStr = w.withdrawalUntilOpt?.let { df.format(Date(it)) } ?: "-"
                            Text("• ${w.medicineName.ifBlank { w.speciesCode }} — tahan s/d $dateStr", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(strings.activeUnitsLabel, "$totalHeadCount", modifier = Modifier.weight(1f))
                MetricCard("Karung Terbuka", "${feedSacks.count { it.status == "OPEN" }}", modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(strings.cashIn30d, "Rp${nf.format(cashIn30d.toLong())}", modifier = Modifier.weight(1f))
                MetricCard(strings.cashOut30d, "Rp${nf.format(cashOut30d.toLong())}", modifier = Modifier.weight(1f))
            }
            if (eggs30d > 0 || milk30d > 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (eggs30d > 0) MetricCard(strings.eggs30d, "${eggs30d.toInt()} btr", modifier = Modifier.weight(1f))
                    if (milk30d > 0) MetricCard(strings.milk30d, "${String.format(Locale.US, "%.1f", milk30d)} L", modifier = Modifier.weight(1f))
                }
            }

            Text("Kas Terbaru", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (recentCash.isEmpty()) {
                Text("Belum ada transaksi kas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                recentCash.take(5).forEach { c ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.notes.ifBlank { c.category }, fontWeight = FontWeight.Medium)
                                Text("${df.format(Date(c.eventDate))} • ${c.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = (if (c.direction == "IN") "+" else "-") + "Rp${nf.format(c.amount.toLong())}",
                                fontWeight = FontWeight.Bold,
                                color = if (c.direction == "IN") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Native Ad Card hanya di Zona Hijau (di bawah lipatan data utama)
            AdSlot(placement = AdPlacement.SUMMARY_NATIVE_CARD, isNative = true)

            Text("Riwayat Audit (Undo)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            recentAudits.take(6).forEach { a ->
                Text(
                    text = "${if (a.isUndone) "[BATAL] " else ""}${a.summaryText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (a.isUndone) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Adaptive Banner di bagian bawah Zona Hijau (auto-collapse 0 dp jika pribadi/offline/gagal)
        AdSlot(placement = AdPlacement.SUMMARY_BOTTOM_BANNER, isNative = false)
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
