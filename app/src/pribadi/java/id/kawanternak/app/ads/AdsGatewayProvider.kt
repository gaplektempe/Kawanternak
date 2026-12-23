package id.kawanternak.app.ads

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Implementasi kosong untuk flavor `pribadi` — nol SDK iklan, nol ruang kosong. */
object AdsGatewayProvider {
    val instance: AdsGateway = object : AdsGateway {
        override fun initialize(context: Context) = Unit

        @Composable
        override fun RenderBanner(placement: AdPlacement, modifier: Modifier) = Unit

        @Composable
        override fun RenderNativeCard(placement: AdPlacement, modifier: Modifier) = Unit

        override fun showOptInRewarded(
            activity: Activity,
            onRewardEarned: () -> Unit,
            onUnavailableOrDismissed: (String) -> Unit
        ) {
            // Flavor pribadi langsung membuka fitur tanpa iklan.
            onRewardEarned()
        }
    }
}
