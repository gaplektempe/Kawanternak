package id.kawanternak.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import id.kawanternak.app.ui.AppViewModel
import id.kawanternak.app.ui.i18n.AppStrings
import id.kawanternak.app.ui.screens.*
import id.kawanternak.app.ui.theme.KawanTernakTheme
import java.io.File

private enum class SubScreen { NONE, MANUAL, QR, QUEUE, VALIDATION }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KawanTernakTheme {
                KawanTernakRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KawanTernakRoot(vm: AppViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val speciesAll by vm.speciesAll.collectAsState()
    val speciesActive by vm.speciesActive.collectAsState()
    val isOnline by vm.isOnline.collectAsState()
    val busy by vm.busy.collectAsState()
    val toastMsg by vm.toastMessage.collectAsState()
    val validation by vm.validation.collectAsState()
    val prefillText by vm.prefillText.collectAsState()
    val pendingAiCount by vm.pendingAiCount.collectAsState()
    val openDrafts by vm.openDrafts.collectAsState()
    val totalHead by vm.totalHeadCount.collectAsState()
    val cashIn by vm.cashIn30d.collectAsState()
    val cashOut by vm.cashOut30d.collectAsState()
    val eggs30d by vm.eggs30d.collectAsState()
    val milk30d by vm.milk30d.collectAsState()
    val withdrawals by vm.activeWithdrawals.collectAsState()
    val feedSacks by vm.feedSacks.collectAsState()
    val recentCash by vm.recentCash.collectAsState()
    val recentAudits by vm.recentAudits.collectAsState()

    val strings = AppStrings.of(settings.language)
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableIntStateOf(0) } // 0=Asisten, 1=Ringkas, 2=Atur
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }

    LaunchedEffect(toastMsg) {
        val m = toastMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(m)
        vm.clearToast()
    }

    if (!settings.onboardingDone) {
        OnboardingScreen(
            speciesAll = speciesAll,
            onFinish = { lang, cur, unit, name, sel ->
                vm.completeOnboarding(lang, cur, unit, name, sel)
            }
        )
        return
    }

    when (subScreen) {
        SubScreen.VALIDATION -> {
            val session = validation
            if (session != null) {
                ValidationScreen(
                    strings = strings,
                    session = session,
                    busy = busy,
                    onRemoveCard = vm::removeCardFromValidation,
                    onCommit = { vm.commitValidation { subScreen = SubScreen.NONE } },
                    onCancel = {
                        vm.cancelValidation()
                        subScreen = SubScreen.NONE
                    }
                )
            } else {
                subScreen = SubScreen.NONE
            }
            return
        }

        SubScreen.MANUAL -> {
            ManualInputScreen(
                activeSpecies = speciesActive,
                language = settings.language,
                onCreateCard = { card ->
                    vm.openManualDraftForValidation(card) { subScreen = SubScreen.VALIDATION }
                },
                onBack = { subScreen = SubScreen.NONE }
            )
            return
        }

        SubScreen.QR -> {
            QrScannerScreen(
                onQrDetected = { raw ->
                    val cleaned = raw.removePrefix("KT:UNIT:").removePrefix("KT:LOC:").removePrefix("KT:FEED:").trim()
                    vm.setPrefill(cleaned)
                    vm.postToast("QR terbaca: $cleaned")
                    subScreen = SubScreen.NONE
                    currentTab = 0
                },
                onBack = { subScreen = SubScreen.NONE }
            )
            return
        }

        SubScreen.QUEUE -> {
            PendingDraftsScreen(
                drafts = openDrafts,
                onProcessOrOpen = { draft ->
                    vm.openExistingDraft(draft) { subScreen = SubScreen.VALIDATION }
                },
                onDiscard = vm::discardPendingDraft,
                onBack = { subScreen = SubScreen.NONE }
            )
            return
        }

        SubScreen.NONE -> Unit
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = { Text(strings.navAssistant) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text(strings.navSummary) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(strings.navSettings) }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (currentTab) {
                0 -> AssistantScreen(
                    strings = strings,
                    language = settings.language,
                    isOnline = isOnline,
                    busy = busy,
                    pendingAiCount = pendingAiCount,
                    activeSpecies = speciesActive,
                    prefillText = prefillText,
                    onConsumePrefill = { vm.setPrefill("") },
                    onSendToAi = { text, channel, photo ->
                        vm.submitToAiOrQueue(text, channel, photo) {
                            subScreen = SubScreen.VALIDATION
                        }
                    },
                    onOpenManual = { subScreen = SubScreen.MANUAL },
                    onOpenQr = { subScreen = SubScreen.QR },
                    onOpenQueue = { subScreen = SubScreen.QUEUE },
                    onToast = vm::postToast
                )

                1 -> SummaryScreen(
                    strings = strings,
                    totalHeadCount = totalHead,
                    cashIn30d = cashIn,
                    cashOut30d = cashOut,
                    eggs30d = eggs30d,
                    milk30d = milk30d,
                    withdrawals = withdrawals,
                    feedSacks = feedSacks,
                    recentCash = recentCash,
                    recentAudits = recentAudits,
                    onUndoLast = vm::undoLast
                )

                2 -> SettingsScreen(
                    strings = strings,
                    settings = settings,
                    speciesAll = speciesAll,
                    onSaveAiConfig = vm::saveGeminiConfig,
                    onLanguageChange = vm::updateLanguage,
                    onCoiThresholdChange = vm::updateCoiThresholdPct,
                    onSaveSpeciesSelection = vm::updateSpeciesSelection,
                    onAddCustomSpecies = { nId, nEn, mode ->
                        vm.addCustomSpecies(nId, nEn, mode, "GROWOUT")
                    },
                    onExportJson = { vm.exportJson { shareFile(context, it, "application/json") } },
                    onExportCsv = { vm.exportCsv { files -> files.firstOrNull()?.let { shareFile(context, it, "text/csv") } } },
                    onRestoreUri = vm::restoreBackupFromUri,
                    onToast = vm::postToast
                )
            }
        }
    }
}

private fun shareFile(context: android.content.Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan ${file.name}"))
}
