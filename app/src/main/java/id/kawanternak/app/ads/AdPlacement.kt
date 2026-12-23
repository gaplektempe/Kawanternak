package id.kawanternak.app.ads

/**
 * Daftar lokasi iklan yang DIIZINKAN secara ketat.
 * Zona Merah (AI Asisten, Kamera, QR, Input Manual, Validasi 1-Tap, Antrean Offline,
 * dan Peringatan Kritis) SENGAJA tidak memiliki enum di sini agar tak mungkin dipasang iklan.
 */
enum class AdPlacement(val zone: AdZone) {
    SUMMARY_BOTTOM_BANNER(AdZone.GREEN),
    SUMMARY_NATIVE_CARD(AdZone.GREEN),
    HISTORY_LIST_NATIVE(AdZone.GREEN),
    SETTINGS_FOOTER_BANNER(AdZone.YELLOW),
    EXPORT_REWARDED_OPTIN(AdZone.YELLOW)
}

enum class AdZone { GREEN, YELLOW }
