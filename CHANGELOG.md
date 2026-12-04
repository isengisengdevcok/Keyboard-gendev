# Changelog

## [1.0.0] - 2026-12-04
### Added
- Implementasi penuh Android `InputMethodService` (`GendevInputMethodService`) dengan Compose UI bersama.
- Tata letak QWERTY, baris angka opsional, halaman simbol 2 lapis, dan mode numerik/PIN otomatis.
- Dukungan Bahasa Indonesia (utama) dan English (US) lengkap dengan kamus offline, saran kata, koreksi ejaan dasar, dan kamus pribadi Room.
- Pemilih Emoji terkategori dengan riwayat penggunaan lokal.
- Manajer Clipboard lokal (Room) dengan fitur semat, batas penyimpanan, dan filter `EXTRA_IS_SENSITIVE`.
- Panel Edit & Seleksi Teks (panah arah, pilih, pilih semua, salin, potong, tempel).
- Tema Material 3 (6 preset tema, 6 warna aksen, opasitas latar, tinggi keyboard, ukuran tombol, mode satu tangan).
- Mode privat otomatis pada kolom kata sandi dan PIN tanpa izin internet.
- Alur aktivasi keyboard resmi Android + panduan khusus perangkat OPPO ColorOS.
- Workflow GitHub Actions untuk unit test, lint, build APK, dan publikasi GitHub Release.
