# Panduan Build APK Kawan Ternak di GitHub Actions (Tanpa Komputer / Android Studio)

## 1. Buat Repositori GitHub
1. Buka `github.com` di browser HP, login, lalu buat **New repository** (misal nama: `kawan-ternak-android`, pilih **Private** atau **Public**).
2. Ekstrak file `kawan-ternak-android-v1.zip` di HP Anda (atau lewat file manager).
3. Unggah seluruh isi folder (termasuk folder tersembunyi `.github/workflows/build-apk.yml`) ke repo tersebut.
   *Tip: Jika browser HP menyulitkan unggah folder bersarang atau file tersembunyi `.github/`, gunakan aplikasi Android Git client (mis. Termux / Git push) atau upload sekali lewat browser mode desktop.*

## 2. Jalankan Build APK Otomatis
1. Setelah file terunggah, buka tab **Actions** di repositori GitHub.
2. Pilih workflow **Build Kawan Ternak APK**.
3. Workflow berjalan otomatis setiap ada *push* ke `main`, atau tekan **Run workflow** untuk memilih flavor (`pribadi`, `publik`, atau `both`).
4. Tunggu beberapa menit hingga tanda centang hijau muncul:
   - Safety Guard memeriksa tidak ada `fallbackToDestructiveMigration` dan tidak ada `AdSlot` di Zona Merah.
   - Unit test COI, Backup JSON, dan AI Prompt dijalankan.
   - APK terkompilasi menggunakan Gradle `8.11.1` + JDK 17 di server GitHub (tidak perlu `gradlew` lokal).

## 3. Unduh & Pasang APK di HP
1. Gulir ke bagian **Artifacts** di halaman workflow yang selesai hijau.
2. Unduh:
   - `kawan-ternak-pribadi-apk` (untuk kandang sendiri — 0 iklan, tanpa SDK AdMob).
   - `kawan-ternak-publik-apk` (mode pengembangan dengan **Test Ad Unit ID** Google).
   - `room-schemas` (berisi file `1.json` — **penting disimpan kembali ke folder `app/schemas/`** di repo sebagai patokan resmi versi DB v1!).
3. Ekstrak `.zip` artifact lalu instal file `.apk`.

## 4. Menyiapkan Signing Keystore Permanen (Sebelum Rutin Update / Rilis Play Store)
**JANGAN pernah menaruh file `.jks` atau password di dalam kode repo maupun di chat.**
Simpan di **Settings → Secrets and variables → Actions → New repository secret**:
- `KEYSTORE_BASE64`: isi file `.jks` yang diubah ke Base64 satu baris.
- `KEYSTORE_PASSWORD`: password keystore.
- `KEY_ALIAS`: alias kunci.
- `KEY_PASSWORD`: password alias kunci.
- *(Khusus rilis publik)* `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_NATIVE_ID`, `ADMOB_REWARDED_ID` (menggantikan Test ID).

## 5. Mengisi BYO Gemini API Key di Aplikasi
1. Buka aplikasi **Kawan Ternak** → selesaikan Onboarding 4 langkah → tab **Atur**.
2. Tempel API Key Gemini Anda sendiri di kolom **API Key Gemini (Milik Sendiri)** → tekan **Simpan Konfigurasi AI**.
3. Jika sedang offline atau API Key belum diisi, semua catatan tetap aman tersimpan di **Antrean Offline** (`pending_drafts`).
