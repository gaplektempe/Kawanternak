# Kawan Ternak (Android Kotlin, Offline-First)

Aplikasi pencatatan ternak & budidaya ikan universal berbasis **Android Kotlin + Jetpack Compose + Room SQLite (Frozen Core v1)** dengan **AI Bridge (BYO Gemini API Key)**, **Scan QR**, dan **Backup/Restore JSON + CSV lokal**.

## Arsitektur Utama
- **Application ID:** `id.kawanternak.app` (flavor `publik`), `id.kawanternak.app.pribadi` (flavor `pribadi`).
- **Minimum SDK:** Android 8.0 (API 26) | **Compile/Target SDK:** API 35 | **JDK:** 17.
- **Database:** Room SQLite `v1`, **19 tabel inti Frozen Core** (`UUID` PK, `extra_json`, `entity_attributes`, **tanpa** `fallbackToDestructiveMigration()`).
- **Build Flavors:**
  - `pribadi`: `ENABLE_ADS = false` (nol SDK iklan masuk ke APK).
  - `publik`: `ENABLE_ADS = true` (AdMob dengan Google **Test Ad Unit ID** default + aturan Auto-Collapse `0 dp` & Zona Merah 0 iklan).
- **Tanpa Premium / Tanpa Billing / Tanpa Server Berbayar.**

## Struktur Folder
- `.github/workflows/build-apk.yml` — Build cloud otomatis & Safety Guard di GitHub Actions.
- `app/src/main/java/id/kawanternak/app/data/db/` — Entities (19 tabel), DAOs, Seeds 6 spesies, Migrations, `DbSnapshotManager`.
- `app/src/main/java/id/kawanternak/app/data/repository/` — `FarmRepository` (Commit Atomik, Withdrawal Guard, COI, Undo) & `BackupManager` (JSON + CSV).
- `app/src/main/java/id/kawanternak/app/domain/` — `InbreedingCalculator`, `AiPromptBuilder`, `GeminiClient`, `DraftModels`, `BackupModels`.
- `app/src/main/java/id/kawanternak/app/ads/` — `AdPlacement`, `AdsGateway`, `AdSlot`, `ConnectivityMonitor`.
- `app/src/pribadi/` & `app/src/publik/` — Isolasi SDK iklan per build flavor.
- `app/src/main/java/id/kawanternak/app/ui/` — Layar Onboarding 4 langkah, Asisten, Validasi 1-Tap, Input Manual, QR Scanner, Antrean Offline, Ringkas, Atur.
- `docs/PANDUAN_GITHUB_DARI_HP.md` — Panduan mengunggah & membangun APK langsung lewat browser HP tanpa Android Studio.
- `docs/PROMPT_DAN_ATURAN_DB.md` — Ringkasan aturan Frozen Core, Zona Iklan, dan 10 contoh kalimat uji AI Bridge.
