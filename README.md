# ❄️ AutoFreezer — Mifuyu Yukino Ai Service

Aplikasi utilitas Android berbasis **Kotlin** dan **Jetpack Compose** dengan desain **Liquid Glass** transparan, dirancang seperti fitur *Freezer* pada Infinix XOS untuk membekukan dan mengaktifkan kembali aplikasi pihak ketiga tanpa memerlukan akses root penuh (melalui **Shizuku / Shizuku Next / Sui**) sekaligus mendukung mode alternatif **Root (`su`)**.

---

## ✨ Fitur Utama

- **Deteksi Aplikasi Dinamis (`PackageManager`)**
  - Memindai semua aplikasi pihak ketiga (dari Play Store maupun instalasi APK manual) beserta ikon, nama, package name, dan status (`Frozen`, `Active`, atau `Dipantau`).
  - Dilengkapi pencarian real-time dan filter (`Semua`, `Frozen`, `Active`, `Pilihan`).
- **Whitelist Keamanan Otomatis**
  - Melindungi dan menyembunyikan aplikasi AutoFreezer sendiri, Shizuku / Shizuku Next / Sui, Home Launcher, Keyboard (IME) aktif, dan paket sistem kritis (`SystemUI`, `Settings`, `Play Store`, `GMS`) agar tidak pernah bisa dibekukan.
- **Integrasi Shizuku / Shizuku Next & Mode Root (`su`)**
  - Eksekusi tanpa root via **Shizuku AIDL `UserService`** (`pm disable-user --user 0` dan `pm enable`) serta deteksi binder otomatis.
  - Mode alternatif **Root (`su`)** untuk perangkat yang sudah di-root (Magisk / KernelSU / APatch) agar langsung aktif otomatis setelah reboot.
- **Gerbang Aktivasi Pasca-Reboot (*Lock Gate*)**
  - Mengunci akses aplikasi jika Shizuku berhenti setelah perangkat di-restart hingga layanan Shizuku dijalankan ulang atau mode Root diaktifkan.
- **Buka dari Freezer & Auto-Freeze Saat Keluar (`AccessibilityService`)**
  - Mengetuk aplikasi **Frozen** akan otomatis mengaktifkannya, memantau jendela aktif (`TYPE_WINDOW_STATE_CHANGED`), lalu meluncurkan aplikasi.
  - Saat pengguna keluar ke Home atau berpindah aplikasi, timer jeda yang dapat dikonfigurasi (**0 detik / 3 detik / 5 detik / Hanya saat layar mati**) membekukan kembali aplikasi secara otomatis.
- **Pemulihan Jika Terhapus (*Uninstall & Reinstall Recovery*)**
  - Aplikasi yang dibekukan tetap tersimpan pada sistem Android bila AutoFreezer dicopot; memasang ulang AutoFreezer akan langsung mendeteksi semua aplikasi beku kembali, disertai fitur **Pulihkan Semua (Unfreeze All)** serta **Salin / Impor Daftar Pilihan** ke clipboard.
- **Monitor Sistem On-Demand (RAM, Penyimpanan & CPU Per-Core)**
  - Menampilkan penggunaan RAM, penyimpanan internal, serta frekuensi & beban setiap core CPU secara real-time **hanya saat tab Monitor dibuka atau di-reload** (bebas beban latar belakang).
- **UI Liquid Glass & Multi-Bahasa (ID / EN)**
  - Tampilan kaca transparan dengan animasi halus, tipografi putih berhirarki ketebalan font, serta sakelar instan **Bahasa Indonesia** dan **English**.

---

## 📱 Dukungan Versi Android

| Versi Android | API Level | Status Dukungan |
| --- | --- | --- |
| **Android 11 – 16** | API 30 – 36 | ✅ Didukung penuh (Shizuku via Wireless Debugging tanpa PC, ADB, atau Root + blur kaca penuh pada Android 12+) |
| **Android 8.0 – 10** | API 26 – 29 | ✅ Didukung untuk Freeze/Auto-Freeze (start Shizuku memerlukan ADB dari PC atau akses Root) |
| **Android 17 – 18** | Mendatang | ℹ️ Menggunakan API publik standar yang kompatibel ke depan (`targetSdk 36`) |
| **Android 7.1 ke bawah** | API ≤ 25 | ❌ Tidak direkomendasikan untuk alur kerja Shizuku / Freezer modern |

---

## 🛠️ Tech Stack

- **Bahasa:** Kotlin
- **UI:** Jetpack Compose, Material Design 3, Custom Liquid Glass Components
- **Navigasi & State:** Navigation Compose, `ViewModel`, `StateFlow`, Jetpack DataStore Preferences
- **Privilese Sistem:** Shizuku API & Provider (`13.1.5`) + AIDL `IShellUserService`, `RootShellHelper` (`su`)
- **Pemantauan Latar:** Android `AccessibilityService` + `ACTION_SCREEN_OFF` Receiver

---

## 🚀 Cara Penggunaan & Persiapan Shizuku

1. **Pasang Shizuku / Shizuku Next** di perangkat Anda (atau gunakan Magisk/KernelSU/APatch untuk mode Root).
2. **Jalankan Shizuku setelah perangkat menyala / reboot:**
   - **Android 11+ (Tanpa PC):** Aktifkan *Developer Options > Wireless Debugging*, buka Shizuku, lalu tekan **Start via Wireless debugging**.
   - **Android 8–10 atau via PC:** Hubungkan perangkat ke PC dengan *USB Debugging* aktif, lalu jalankan:
     ```bash
     adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
     ```
3. Buka **AutoFreezer Mifuyu Yukino Ai Service**, berikan izin Shizuku (atau aktifkan **Mode Root**).
4. Masuk ke **Pengaturan > Aksesibilitas** pada ponsel dan aktifkan layanan **AutoFreezer Monitor** agar fitur Auto-Freeze saat keluar aplikasi bekerja penuh.

---

## 📦 Cara Build Proyek ke File `.APK`

### Melalui Android Studio
1. Buka folder proyek ini di **Android Studio** (versi terbaru dengan JDK 17+).
2. Tunggu proses Gradle sync selesai.
3. Pilih menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

### Melalui Terminal / CLI
```bash
# Build Debug APK
./gradlew assembleDebug

# Atau Release APK (sesuaikan signing config)
./gradlew assembleRelease
```
File APK hasil build akan tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📋 Riwayat Pembaruan (Setelah v2.0)

### **v2.2** *(Terbaru)*
- **Scroll Ultra-Mulus (Anti Patah-Patah):** Ikon aplikasi kini di-decode dan disimpan di cache secara asinkron (*background thread*), sehingga gulir daftar aplikasi atas-bawah berjalan ringan tanpa jeda.
- **Dukungan Refresh Rate Tinggi (60Hz / 90Hz / 120Hz / 144Hz):** Otomatis meminta mode layar dengan refresh rate tertinggi yang didukung perangkat.
- **Optimasi GPU & Memori:** Pemindahan aset wallpaper ke `drawable-nodpi`, caching gradasi Liquid Glass, dan penghapusan animasi ulang saat scroll bolak-balik.

### **v2.1**
- **Perlindungan Split-Screen, Floating Window & Overlay:** Aplikasi yang dibuka lewat Freezer tidak lagi ikut ter-freeze saat pengguna membuka aplikasi lain dalam jendela mengambang (*floating window*), layar belah (*split screen*), atau menekan overlay FPS.
- **Perbaikan Mode "Hanya Saat Layar Mati":** Pendaftaran receiver `ACTION_SCREEN_OFF` yang kompatibel dengan Android 14+ serta sinkronisasi preferensi agar auto-freeze saat layar terkunci berjalan stabil.
- **Ikon Launcher Tajam (Anti-Blur):** Pembaruan aset ikon adaptif beresolusi penuh di semua kepadatan layar (`mdpi`–`xxxhdpi`).
- **Pembaruan Panduan Pengguna:** Menambahkan panduan khusus penggunaan mode Split-Screen & Overlay pada Langkah 5 di dalam aplikasi.

---

## 👨‍💻 Developer & Kontak

- **Developer:** **Khimdev**
- **GitHub:** [https://github.com/MikoArdiansyah7](https://github.com/MikoArdiansyah7)
- **Laporkan Bug (Email):** `mikonvidia@gmail.com`

---

> Dibangun dengan Jetpack Compose & Shizuku API untuk pengalaman manajemen aplikasi yang ringan, cepat, dan hemat daya.
