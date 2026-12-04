# Gendev Keyboard

Keyboard Android modern berbasis `InputMethodService` dengan desain Material Design 3 bernuansa ungu, dukungan penuh **Bahasa Indonesia** dan **English (US)**, prediksi kata lokal, serta jaminan privasi tanpa akses internet.

---

## Fitur Utama

- **Input Method Editor (IME) Sistem Penuh**
  - Dapat diaktifkan dan dipilih sebagai keyboard default Android (Android 8.0 / API 26 – Android 16).
  - Kompatibel dengan perangkat stock Android maupun OEM seperti **OPPO ColorOS** (termasuk Android 11+).
  - Menyesuaikan tata letak dan tombol `Enter` secara otomatis berdasarkan `EditorInfo.inputType` dan `imeOptions` (Teks, Pencarian, Kirim, Selesai, Berikutnya, Angka/PIN).
- **Bahasa Indonesia & Inggris (100% Lokal)**
  - Kamus bawaan Bahasa Indonesia & English (US) yang diproses secara offline.
  - Saran kata pada *suggestion bar* serta koreksi ejaan dasar (*Damerau-Levenshtein*).
  - Kamus pribadi lokal (Room Database) untuk mempelajari atau menambahkan kata favorit.
  - Pergantian bahasa cepat melalui tombol globe/bahasa.
- **Pengalaman Mengetik Modern**
  - Tata letak QWERTY dengan baris angka opsional, halaman simbol 2 lapis (`?123` dan `=\<`), serta mode numerik/PIN.
  - Shift, Caps Lock (ketuk 2x atau tekan tahan), Backspace berulang + hapus per kata saat ditahan.
  - Kapitalisasi otomatis, spasi otomatis setelah tanda baca, dan ketuk spasi 2x untuk titik.
  - Geser horizontal pada tombol spasi untuk memindahkan kursor dengan presisi.
  - Pemilih Emoji terkategori dengan riwayat emoji terbaru.
  - Manajer Clipboard lokal (Room) dengan fitur semat (*pin*), hapus, dan batas penyimpanan terkonfigurasi.
  - Panel Edit & Seleksi Teks (panah arah, pilih, pilih semua, salin, potong, tempel).
  - Dikte Suara opsional melalui Android `SpeechRecognizer` (hanya aktif dan meminta izin mikrofon bila dihidupkan pengguna).
- **Tema & Kustomisasi**
  - 6 preset tema (Ikuti Sistem, Ungu Malam, Ungu Cerah, AMOLED Hitam, Biru Kosmik, Zamrud Minimal).
  - Pilihan warna aksen, opasitas latar, tinggi keyboard, ukuran tombol, mode satu tangan (kiri/kanan), kekuatan getaran, dan suara tombol.
  - Preview keyboard interaktif di dalam aplikasi menggunakan komponen `GendevKeyboardView` yang sama persis dengan IME sistem.
- **Privasi & Keamanan**
  - **Tanpa izin `INTERNET`** di `AndroidManifest.xml`.
  - Otomatis menonaktifkan prediksi kata, pembelajaran kamus, dan perekaman clipboard pada kolom kata sandi / PIN / `IME_FLAG_NO_PERSONALIZED_LEARNING`.
  - Menghormati flag `ClipDescription.EXTRA_IS_SENSITIVE` pada Android 13+.

---

## Tangkapan Layar

| Beranda & Aktivasi | Keyboard IME (Bahasa Indonesia) | Kustomisasi Tema & Aksen |
| :---: | :---: | :---: |
| ![Beranda Gendev Keyboard](docs/screenshots/screenshot_home.png) | ![Keyboard IME Gendev](docs/screenshots/screenshot_ime_dark.png) | ![Pengaturan Tema Gendev](docs/screenshots/screenshot_appearance.png) |

---

## Unduhan APK

Setiap build di **GitHub Actions** dan **GitHub Releases** menghasilkan dua berkas APK siap pasang:
- **`gendev-keyboard-release.apk`** — Build release tertandatangani otomatis (disarankan untuk penggunaan harian).
- **`gendev-keyboard-debug.apk`** — Build debug tertandatangani otomatis untuk pengujian cepat.

Cara mengunduh:
1. Buka tab **Releases** pada repository ini (untuk rilis ber-tag seperti `v1.0.0`), atau buka tab **Actions** → pilih workflow **Android CI & Release APK** terbaru → unduh artifact **`gendev-keyboard-apks`**.
2. Ekstrak (jika dari Actions artifact) lalu instal `.apk` di perangkat Android Anda.

---

## Teknologi yang Digunakan

- **Bahasa**: Kotlin
- **UI**: Jetpack Compose + Material Design 3
- **IME**: Android `InputMethodService` + `InputConnection` + Compose `LifecycleOwner` / `SavedStateRegistryOwner`
- **Penyimpanan Lokal**:
  - Jetpack DataStore Preferences (pengaturan tampilan & pengetikan)
  - Room Database + KSP (riwayat clipboard lokal & kamus kata pengguna)
- **Pengujian**: JUnit 4 + Robolectric
- **Build System**: Gradle Kotlin DSL (`minSdk = 26`, `targetSdk = 36`)

---

## Arsitektur Proyek

```text
app/src/main/
├── assets/
│   ├── dict_id.txt                  # Kamus offline Bahasa Indonesia
│   └── dict_en.txt                  # Kamus offline Bahasa Inggris
├── java/com/
│   ├── example/
│   │   ├── MainActivity.kt          # Entry point Companion App & refresh status IME
│   │   └── ui/theme/                # Tema Material 3 & tipografi lokal
│   └── gendev/keyboard/
│       ├── data/
│       │   ├── db/                  # Room Entities, DAOs, dan GendevDatabase
│       │   └── repository/          # SettingsRepository, ClipboardRepository, DictionaryRepository, SpellEngine
│       ├── ime/
│       │   ├── GendevInputMethodService.kt  # Layanan IME Android + Clipboard + SpeechRecognizer
│       │   ├── InputTargetBridge.kt         # Abstraksi InputConnection
│       │   ├── PreviewInputTargetBridge.kt  # Bridge untuk preview interaktif di aplikasi
│       │   ├── KeyboardController.kt        # Logika pengetikan, prediksi, koreksi, & haptik
│       │   └── KeyboardState.kt             # State & enum layout/panel/shift
│       ├── model/                   # Model konfigurasi & katalog emoji
│       └── ui/
│           ├── keyboard/            # Komponen keyboard Compose bersama (IME & Preview)
│           └── settings/            # Layar Beranda, Tampilan, Ketikan, Privasi, & ViewModel
└── res/
    ├── xml/method.xml               # Metadata IME & subtype Bahasa Indonesia/Inggris
    └── font/                        # Font lokal Plus Jakarta Sans & JetBrains Mono
```

---

## Instalasi & Pengaturan Pengembangan

1. Kloning repository ini:
   ```bash
   git clone https://github.com/<USERNAME>/gendev-keyboard.git
   cd gendev-keyboard
   ```
2. Buka proyek di **Android Studio** (atau gunakan Gradle CLI dengan JDK 17+).
3. Pastikan Android SDK Platform 36 dan Build-Tools terpasang.

---

## Instruksi Build & Signing

- **Menjalankan Unit & Robolectric Test**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Membuat APK Debug**:
  ```bash
  ./gradlew :app:assembleDebug
  ```
  Output: `app/build/outputs/apk/debug/app-debug.apk`
- **Membuat APK Release**:
  ```bash
  KEYSTORE_PATH=/path/ke/my-upload-key.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:assembleRelease
  ```
  Output: `app/build/outputs/apk/release/app-release.apk`

---

## Cara Instalasi APK di Android

1. Unduh `gendev-keyboard-release.apk` (atau `gendev-keyboard-debug.apk`) dari halaman **Releases** atau **Actions**.
2. Buka berkas APK di perangkat Android (izinkan instalasi dari sumber tidak dikenal jika diminta).
3. Buka aplikasi **Gendev Keyboard**.
4. Tekan **Aktifkan Keyboard** → aktifkan **Gendev Keyboard** di pengaturan sistem (untuk OPPO ColorOS: aktifkan di *Kelola Papan Ketik*).
5. Kembali ke aplikasi lalu tekan **Pilih Keyboard** → pilih **Gendev Keyboard**.
6. Uji coba langsung di kotak **Coba & Preview Interaktif** atau aplikasi lain.

---

## GitHub Actions CI/CD & Auto-Signing

Workflow otomatis di `.github/workflows/android-build.yml`:
1. Menjalankan `:app:testDebugUnitTest` dan `:app:lintDebug`.
2. Menyiapkan `debug.keystore` otomatis jika belum ada dan membangun `gendev-keyboard-debug.apk`.
3. Menandatangani `gendev-keyboard-release.apk` secara otomatis:
   - Menggunakan **GitHub Secrets** (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) jika sudah dikonfigurasi untuk rilis produksi permanen.
   - Jika secrets belum diisi, otomatis membuat keystore rilis sementara di runner via `keytool` agar APK Release tetap ter-sign dan siap diinstal.
4. Mengunggah kedua APK + `SHA256SUMS.txt` sebagai artifact **`gendev-keyboard-apks`**.
5. Otomatis membuat tag & **GitHub Release** (`v<versionName>`, misalnya `v1.0.0`) beserta asset APK pada setiap push ke `main`/`master` atau tag `v*`.

---

## Riwayat Rilis

Lihat [CHANGELOG.md](CHANGELOG.md) untuk detail perubahan.

---

## Lisensi

Proyek ini dirilis di bawah **MIT License** — lihat [LICENSE](LICENSE).
