package id.kawanternak.app.ads

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import id.kawanternak.app.BuildConfig

/**
 * Wrapper tunggal dengan aturan Auto-Collapse (0 dp):
 * Otomatis tidak merender apa pun bila:
 * - flavor `pribadi` (ENABLE_ADS == false)
 * - perangkat sedang offline di kandang
 * - keyboard (IME) sedang terbuka
 */
@Composable
fun AdSlot(
    placement: AdPlacement,
    modifier: Modifier = Modifier,
    isNative: Boolean = false
) {
    if (!BuildConfig.ENABLE_ADS) return
    val isOnline by ConnectivityMonitor.isOnline.collectAsState()
    if (!isOnline) return
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    if (imeBottom > 0) return

    val gateway = AdsGatewayProvider.instance
    if (isNative) {
        gateway.RenderNativeCard(placement = placement, modifier = modifier.fillMaxWidth())
    } else {
        gateway.RenderBanner(placement = placement, modifier = modifier.fillMaxWidth())
    }
}
