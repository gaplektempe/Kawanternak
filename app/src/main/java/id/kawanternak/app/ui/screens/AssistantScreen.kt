package id.kawanternak.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import id.kawanternak.app.data.db.SpeciesProfileEntity
import id.kawanternak.app.ui.i18n.AppStrings
import java.io.File

/**
 * ZONA MERAH: 100% BEBAS IKLAN.
 * Fokus utama input super cepat: Teks, Suara, Foto Papan/Nota, QR, atau Form Manual Offline.
 */
@Composable
fun AssistantScreen(
    strings: AppStrings,
    language: String,
    isOnline: Boolean,
    busy: Boolean,
    pendingAiCount: Int,
    activeSpecies: List<SpeciesProfileEntity>,
    prefillText: String,
    onConsumePrefill: () -> Unit,
    onSendToAi: (text: String, channel: String, photoFile: File?) -> Unit,
    onOpenManual: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenQueue: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var attachedPhoto by remember { mutableStateOf<File?>(null) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(prefillText) {
        if (prefillText.isNotBlank()) {
            inputText = if (inputText.isBlank()) prefillText else "$inputText $prefillText"
            onConsumePrefill()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingPhotoFile != null) {
            attachedPhoto = pendingPhotoFile
            onToast("Foto siap dikirim ke AI / disimpan offline.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.appTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = activeSpecies.joinToString(" • ") { if (language == "en") it.displayNameEn else it.displayNameId }
                        .ifBlank { "Mode Kustom" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AssistChip(
                onClick = { if (pendingAiCount > 0) onOpenQueue() },
                label = { Text(if (isOnline) strings.onlineBadge else strings.offlineBadge) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (isOnline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                )
            )
        }

        if (pendingAiCount > 0) {
            Card(
                onClick = onOpenQueue,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${strings.pendingQueue}: $pendingAiCount", fontWeight = FontWeight.SemiBold)
                    Text("Buka →", color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.assistantPlaceholder) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                if (attachedPhoto != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Foto terlampir: ${attachedPhoto!!.name}", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { attachedPhoto = null }) { Text("Hapus") }
                    }
                }
                Button(
                    onClick = {
                        val channel = if (attachedPhoto != null) "PHOTO" else "TEXT"
                        onSendToAi(inputText, channel, attachedPhoto)
                        inputText = ""
                        attachedPhoto = null
                    },
                    enabled = !busy && (inputText.isNotBlank() || attachedPhoto != null),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isOnline) strings.processAi else strings.saveOffline)
                }
            }
        }

        // 4 Tombol aksi cepat lapangan
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == "en") "en-US" else "id-ID")
                    }
                    runCatching { voiceLauncher.launch(intent) }
                        .onFailure { onToast("Layanan dikte suara tidak tersedia di HP ini.") }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.btnVoice)
            }
            FilledTonalButton(
                onClick = {
                    val dir = File(context.filesDir, "draft_photos").apply { mkdirs() }
                    val file = File(dir, "foto_${System.currentTimeMillis()}.jpg")
                    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    pendingPhotoFile = file
                    runCatching { photoLauncher.launch(uri) }
                        .onFailure { onToast("Tidak dapat membuka kamera: ${it.message}") }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.btnPhoto)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onOpenQr, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.btnQr)
            }
            OutlinedButton(onClick = onOpenManual, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.btnManual)
            }
        }

        Text(
            text = "Contoh cepat (ketuk untuk tempel):",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val quickSamples = listOf(
            "pelet habis 1 karung, buka PK-02 25kg 240rb",
            "jual 2 bakalan blok A 180rb tunai",
            "ayam kandang 1 dapat 40 butir retak 2",
            "kolam 2 ganti air + EM4"
        )
        quickSamples.forEach { sample ->
            SuggestionChip(
                onClick = { inputText = sample },
                label = { Text(sample) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
