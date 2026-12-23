package id.kawanternak.app.ads

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Kontrak tunggal lapisan iklan agar flavor `pribadi` 100% steril dari SDK iklan,
 * sedangkan flavor `publik` memakai Google AdMob dengan auto-collapse 0 dp.
 */
interface AdsGateway {
    fun initialize(context: Context)
    @Composable
    fun RenderBanner(placement: AdPlacement, modifier: Modifier)
    @Composable
    fun RenderNativeCard(placement: AdPlacement, modifier: Modifier)
    fun showOptInRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailableOrDismissed: (String) -> Unit
    )
}
