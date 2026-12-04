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
  - Panel Edit & Seleksi Teks (panah arah, mode pilih, pilih semua, salin, potong, tempel).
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

> *Tambahkan tangkapan layar aplikasi (Halaman Utama, Pengaturan Tampilan, Preview Keyboard, dan Keyboard IME aktif di aplikasi pesan) pada direktori `docs/screenshots/` saat publikasi repository.*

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
   git clone <URL_REPOSITORY_ANDA>
   cd gendev-keyboard
   ```
2. Buka proyek di **Android Studio** (atau gunakan Gradle CLI dengan JDK 17+).
3. Pastikan Android SDK Platform 36 dan Build-Tools terpasang.

---

## Instruksi Build

- **Menjalankan Unit & Robolectric Test**:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Membuat APK Debug**:
  ```bash
  gradle :app:assembleDebug
  ```
  Output APK tersedia di: `app/build/outputs/apk/debug/app-debug.apk`.
- **Membuat APK Release (dengan keystore)**:
  Set environment variable `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`, lalu jalankan:
  ```bash
  gradle :app:assembleRelease
  ```

---

## Cara Instalasi APK di Android

1. Unduh berkas `gendev-keyboard-debug.apk` (atau `app-release.apk`) dari halaman **Releases** atau **GitHub Actions Artifacts**.
2. Buka berkas APK di perangkat Android (izinkan instalasi dari sumber tidak dikenal jika diminta).
3. Buka aplikasi **Gendev Keyboard**.
4. Tekan **Aktifkan Keyboard** → aktifkan **Gendev Keyboard** di pengaturan sistem.
5. Kembali ke aplikasi lalu tekan **Pilih Keyboard** → pilih **Gendev Keyboard**.
6. Gunakan kotak **Coba & Preview Interaktif** atau langsung ketik di aplikasi pesan/browser mana pun.

---

## GitHub Actions CI/CD

Workflow otomatis tersedia di `.github/workflows/android-build.yml`:
- Menjalankan `:app:testDebugUnitTest`, `:app:lintDebug`, dan `:app:assembleDebug` pada setiap push/PR.
- Jika secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, dan `KEY_PASSWORD` dikonfigurasi di GitHub Repository Secrets, workflow juga membangun APK Release tertandatangani.
- Mengunggah APK sebagai *workflow artifact* (`gendev-keyboard-apks`).
- Saat tag versi (`v*`, misalnya `v1.0.0`) di-push, workflow otomatis menerbitkan **GitHub Release** dan melampirkan APK di bagian **Assets**.

---

## Unduhan & Riwayat Rilis

Lihat [CHANGELOG.md](CHANGELOG.md) untuk daftar perubahan per versi. Rilis biner APK dipublikasikan pada tab **Releases** setelah tag `v1.0.0` dibuat di GitHub.

---

## Lisensi & Kredit

Proyek ini dirilis di bawah **MIT License** — lihat [LICENSE](LICENSE).
