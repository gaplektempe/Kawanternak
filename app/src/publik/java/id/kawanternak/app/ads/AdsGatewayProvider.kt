package id.kawanternak.app.ads

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import id.kawanternak.app.BuildConfig

/**
 * Implementasi Google AdMob untuk flavor `publik`.
 * Default memakai Test Ad Unit ID resmi Google — tidak boleh memakai ID produksi saat dev.
 * Tidak ada App Open Ad dan tidak ada Interstitial pada alur simpan data.
 */
object AdsGatewayProvider {
    val instance: AdsGateway = AdMobAdsGateway()
}

private class AdMobAdsGateway : AdsGateway {
    @Volatile
    private var initialized = false

    override fun initialize(context: Context) {
        if (!BuildConfig.ENABLE_ADS || initialized) return
        initialized = true
        MobileAds.initialize(context) {}
    }

    @Composable
    override fun RenderBanner(placement: AdPlacement, modifier: Modifier) {
        val context = LocalContext.current
        val screenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)
        var failed by remember(placement) { mutableStateOf(false) }
        var loaded by remember(placement) { mutableStateOf(false) }

        if (failed || BuildConfig.ADMOB_BANNER_ID.isBlank()) return

        val adView = remember(placement, screenWidthDp) {
            AdView(context).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, screenWidthDp)
                setAdSize(adSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        loaded = true
                        failed = false
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loaded = false
                        failed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }

        DisposableEffect(adView) {
            onDispose { adView.destroy() }
        }

        if (loaded) {
            Surface(
                modifier = modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Iklan / Ad",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                    )
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    @Composable
    override fun RenderNativeCard(placement: AdPlacement, modifier: Modifier) {
        // Menggunakan medium rectangle banner berlabel jelas agar tetap stabil & auto-collapse 0 dp.
        val context = LocalContext.current
        var failed by remember(placement) { mutableStateOf(false) }
        var loaded by remember(placement) { mutableStateOf(false) }
        if (failed || BuildConfig.ADMOB_BANNER_ID.isBlank()) return

        val adView = remember(placement) {
            AdView(context).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                setAdSize(AdSize.BANNER)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        loaded = true
                        failed = false
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loaded = false
                        failed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(adView) {
            onDispose { adView.destroy() }
        }
        if (loaded) {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = "IKLAN SPONSOR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    override fun showOptInRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailableOrDismissed: (String) -> Unit
    ) {
        if (BuildConfig.ADMOB_REWARDED_ID.isBlank()) {
            onUnavailableOrDismissed("Rewarded ad unit belum dikonfigurasi.")
            return
        }
        var earned = false
        RewardedAd.load(
            activity,
            BuildConfig.ADMOB_REWARDED_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    onUnavailableOrDismissed("Iklan belum tersedia (${error.code}).")
                }

                override fun onAdLoaded(ad: RewardedAd) {
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            if (!earned) onUnavailableOrDismissed("Video belum selesai ditonton.")
                        }
                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            onUnavailableOrDismissed("Gagal menampilkan iklan.")
                        }
                    }
                    ad.show(activity) {
                        earned = true
                        onRewardEarned()
                    }
                }
            }
        )
    }
}
