# ❄️ AutoFreezer — Mifuyu Yukino Ai Service

<p align="center">
  <strong>v2.4</strong> · Kotlin & Jetpack Compose · Shizuku / Shizuku Next / Sui & Root (<code>su</code>)
</p>

<p align="center">
  <a href="#bahasa-indonesia">🇮🇩 Bahasa Indonesia</a> &nbsp;|&nbsp; <a href="#english">🇺🇸 English</a>
</p>

---

<a id="bahasa-indonesia"></a>
## 🇮🇩 Bahasa Indonesia

Aplikasi utilitas Android berbasis **Kotlin** dan **Jetpack Compose** dengan desain **Liquid Glass** transparan, dirancang seperti fitur *Freezer* pada Infinix XOS untuk membekukan dan mengaktifkan kembali aplikasi pihak ketiga tanpa memerlukan akses root penuh (melalui **Shizuku / Shizuku Next / Sui**) sekaligus mendukung mode alternatif **Root (`su`)**.

### ✨ Fitur Utama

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
- **Buka dari Freezer & Auto-Freeze Cerdas (`AccessibilityService`)**
  - Mengetuk aplikasi **Frozen** akan otomatis mengaktifkannya, memantau jendela aktif, lalu meluncurkan aplikasi.
  - Saat pengguna keluar ke Home atau berpindah aplikasi penuh, timer jeda yang dapat dikonfigurasi (**0 detik / 3 detik / 5 detik / Hanya saat layar mati**) membekukan kembali aplikasi secara otomatis.
  - **Aman untuk Split-Screen, Floating Window & Overlay:** Aplikasi yang dipantau tetap aktif dan tidak ter-freeze saat pengguna membuka aplikasi lain lewat jendela mengambang, layar belah, atau menekan overlay FPS.
- **Pemulihan Jika Terhapus (*Uninstall & Reinstall Recovery*)**
  - Aplikasi yang dibekukan tetap tersimpan pada sistem Android bila AutoFreezer dicopot; memasang ulang AutoFreezer akan langsung mendeteksi semua aplikasi beku kembali, disertai fitur **Pulihkan Semua (Unfreeze All)** serta **Salin / Impor Daftar Pilihan** ke clipboard.
- **Monitor Sistem On-Demand (RAM, Penyimpanan & CPU Per-Core)**
  - Menampilkan penggunaan RAM, penyimpanan internal, serta frekuensi & beban setiap core CPU secara real-time **hanya saat tab Monitor dibuka atau di-reload** (bebas beban latar belakang).
- **UI Liquid Glass Ultra-Mulus (60Hz – 144Hz) & Multi-Bahasa (ID / EN)**
  - Mendukung refresh rate native tertinggi perangkat (60Hz/90Hz/120Hz/144Hz), caching ikon asinkron anti patah-patah saat scroll, tipografi putih kontras tinggi, serta sakelar instan **Bahasa Indonesia** dan **English**.

### 📱 Dukungan Versi Android

| Versi Android | API Level | Status Dukungan |
| --- | --- | --- |
| **Android 11 – 16** | API 30 – 36 | ✅ Didukung penuh (Shizuku via Wireless Debugging tanpa PC, ADB, atau Root + blur kaca penuh pada Android 12+) |
| **Android 8.0 – 10** | API 26 – 29 | ✅ Didukung untuk Freeze/Auto-Freeze (start Shizuku memerlukan ADB dari PC atau akses Root) |
| **Android 17 – 18** | Mendatang | ℹ️ Menggunakan API publik standar yang kompatibel ke depan (`targetSdk 36`) |
| **Android 7.1 ke bawah** | API ≤ 25 | ❌ Tidak direkomendasikan untuk alur kerja Shizuku / Freezer modern |

### 🛠️ Tech Stack

- **Bahasa:** Kotlin
- **UI:** Jetpack Compose, Material Design 3, Custom Liquid Glass Components
- **Navigasi & State:** Navigation Compose, `ViewModel`, `StateFlow`, Jetpack DataStore Preferences
- **Privilese Sistem:** Shizuku API & Provider (`13.1.5`) + AIDL `IShellUserService`, `RootShellHelper` (`su`)
- **Pemantauan Latar:** Android `AccessibilityService` (`flagRetrieveInteractiveWindows`) + `ACTION_SCREEN_OFF` Receiver

### 🚀 Cara Penggunaan & Persiapan

1. **Pasang Shizuku / Shizuku Next** di perangkat Anda (atau gunakan Magisk/KernelSU/APatch untuk mode Root).
2. **Jalankan Shizuku setelah perangkat menyala / reboot:**
   - **Android 11+ (Tanpa PC):** Aktifkan *Developer Options > Wireless Debugging*, buka Shizuku, lalu tekan **Start via Wireless debugging**.
   - **Android 8–10 atau via PC:** Hubungkan perangkat ke PC dengan *USB Debugging* aktif, lalu jalankan:
     ```bash
     adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
     ```
3. Buka **AutoFreezer Mifuyu Yukino Ai Service**, berikan izin Shizuku (atau aktifkan **Mode Root**).
4. Masuk ke **Pengaturan > Aksesibilitas** pada ponsel dan aktifkan layanan **AutoFreezer Monitor** agar fitur Auto-Freeze saat keluar aplikasi bekerja penuh.
5. **Penggunaan Split-Screen / Floating Window / Overlay:** Buka aplikasi target langsung dari daftar AutoFreezer; Anda tetap bebas membuka WhatsApp di jendela mengambang atau menekan overlay FPS tanpa membuat aplikasi utama ikut ter-freeze.

### 📋 Riwayat Pembaruan (Setelah v2.0)

#### **v2.4** *(Terbaru)*
- **Log Error Aplikasi & Crash Logger:** Mencatat otomatis error Shizuku, Root, Auto-Freeze, dan crash aplikasi secara persisten di tab **Profil**.
- **Salin & Kirim Langsung ke Email:** Tombol satu ketuk untuk menyalin log lengkap atau langsung membuka aplikasi email menuju `mikonvidia@gmail.com` dengan info perangkat dan log error terlampir otomatis.

#### **v2.3**
- **Aman Saat Upload / Pilih File / Galeri / Kamera:** Saat membuka aplikasi dari Freezer (misalnya Telegram) lalu memilih unggah/lampirkan file yang otomatis membuka File Manager, Galeri, Photo Picker, Kamera, atau Intent Chooser, aplikasi utama tidak lagi ikut ter-freeze dan tetap aktif menunggu proses unggah selesai.

#### **v2.2**
- **Scroll Ultra-Mulus (Anti Patah-Patah):** Ikon aplikasi di-decode dan disimpan di cache secara asinkron (*background thread*) agar daftar aplikasi bergulir ringan tanpa jeda.
- **Dukungan Refresh Rate Tinggi (60Hz / 90Hz / 120Hz / 144Hz):** Otomatis meminta mode layar dengan refresh rate tertinggi yang didukung perangkat.
- **Optimasi GPU & Memori:** Pemindahan tekstur wallpaper ke `drawable-nodpi`, caching gradasi Liquid Glass, dan penghapusan animasi ulang saat scroll bolak-balik.

#### **v2.1**
- **Perlindungan Split-Screen, Floating Window & Overlay:** Aplikasi yang dibuka lewat Freezer tidak lagi ikut ter-freeze saat membuka aplikasi lain lewat jendela mengambang, layar belah, atau menekan overlay FPS.
- **Perbaikan Mode "Hanya Saat Layar Mati":** Penanganan `ACTION_SCREEN_OFF` yang stabil di Android 14+ beserta sinkronisasi preferensi.
- **Ikon Launcher Tajam (Anti-Blur):** Pembaruan aset ikon adaptif beresolusi penuh di semua kepadatan layar (`mdpi`–`xxxhdpi`).
- **Pembaruan Panduan Pengguna:** Menambahkan panduan penggunaan mode Split-Screen & Overlay pada Langkah 5 di dalam aplikasi.

---

<a id="english"></a>
## 🇺🇸 English

An Android utility app built with **Kotlin** and **Jetpack Compose** featuring a transparent **Liquid Glass** design, inspired by Infinix XOS Freezer to freeze and unfreeze third-party apps without full root access (via **Shizuku / Shizuku Next / Sui**) while also supporting an alternative **Root (`su`)** mode.

### ✨ Key Features

- **Dynamic App Detection (`PackageManager`)**
  - Scans installed third-party apps (Play Store and manual APK installs) with icons, labels, package names, and live status (`Frozen`, `Active`, or `Monitored`).
  - Includes real-time search and quick filters (`All`, `Frozen`, `Active`, `Pinned`).
- **Automatic Safety Whitelist**
  - Protects and excludes AutoFreezer itself, Shizuku / Shizuku Next / Sui, Home Launchers, active keyboards (IMEs), and critical system packages (`SystemUI`, `Settings`, `Play Store`, `GMS`) so they can never be frozen.
- **Shizuku / Shizuku Next & Root (`su`) Integration**
  - Rootless execution via **Shizuku AIDL `UserService`** (`pm disable-user --user 0` and `pm enable`) with automatic binder detection.
  - Alternative **Root (`su`)** mode for rooted devices (Magisk / KernelSU / APatch) for automatic availability after reboot.
- **Post-Reboot Activation Gate (*Lock Gate*)**
  - Locks app controls if Shizuku stops after a device restart until Shizuku is restarted or Root mode is enabled.
- **Launch from Freezer & Smart Auto-Freeze (`AccessibilityService`)**
  - Tapping a **Frozen** app automatically unfreezes it, monitors its active window, and launches it.
  - When returning Home or switching to another full-screen app, a configurable delay timer (**0s / 3s / 5s / Screen-Off Only**) automatically refreezes the app.
  - **Split-Screen, Floating Window & Overlay Safe:** Monitored apps remain active when opening another app in floating window / split-screen mode or interacting with FPS overlays.
- **Uninstall & Reinstall Recovery**
  - Frozen apps stay frozen in Android if AutoFreezer is uninstalled; reinstalling immediately detects all frozen apps again, with **Unfreeze All** and **Clipboard Export / Import Pinned List** tools.
- **On-Demand System Monitor (RAM, Storage & Per-Core CPU)**
  - Displays real-time RAM usage, internal storage, and per-core CPU frequency/load **only while the Monitor tab is open or manually reloaded** (zero background drain).
- **Silky Smooth Liquid Glass UI (60Hz – 144Hz) & Bilingual (ID / EN)**
  - Requests the device's highest supported native refresh rate (60Hz/90Hz/120Hz/144Hz), uses asynchronous icon caching for lag-free scrolling, crisp white typography, and instant **Indonesian** / **English** language switching.

### 📱 Android Version Support

| Android Version | API Level | Support Status |
| --- | --- | --- |
| **Android 11 – 16** | API 30 – 36 | ✅ Fully supported (Shizuku via PC-less Wireless Debugging, ADB, or Root + full glass blur on Android 12+) |
| **Android 8.0 – 10** | API 26 – 29 | ✅ Supported for Freeze/Auto-Freeze (starting Shizuku requires PC ADB or Root access) |
| **Android 17 – 18** | Upcoming | ℹ️ Built with forward-compatible standard public APIs (`targetSdk 36`) |
| **Android 7.1 & below** | API ≤ 25 | ❌ Not recommended for modern Shizuku / Freezer workflows |

### 🛠️ Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material Design 3, Custom Liquid Glass Components
- **Navigation & State:** Navigation Compose, `ViewModel`, `StateFlow`, Jetpack DataStore Preferences
- **Privileged Execution:** Shizuku API & Provider (`13.1.5`) + AIDL `IShellUserService`, `RootShellHelper` (`su`)
- **Background Monitoring:** Android `AccessibilityService` (`flagRetrieveInteractiveWindows`) + `ACTION_SCREEN_OFF` Receiver

### 🚀 Setup & Usage

1. **Install Shizuku / Shizuku Next** on your device (or use Magisk/KernelSU/APatch for Root mode).
2. **Start Shizuku after boot / reboot:**
   - **Android 11+ (No PC):** Enable *Developer Options > Wireless Debugging*, open Shizuku, and tap **Start via Wireless debugging**.
   - **Android 8–10 or via PC:** Connect via USB Debugging and run:
     ```bash
     adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
     ```
3. Open **AutoFreezer Mifuyu Yukino Ai Service** and grant Shizuku permission (or switch to **Root Mode**).
4. Go to Android **Settings > Accessibility** and enable **AutoFreezer Monitor** for automatic freeze-on-exit functionality.
5. **Using Split-Screen / Floating Windows / Overlays:** Launch your target app directly from AutoFreezer; you can freely open floating apps or tap FPS overlays without triggering a premature auto-freeze.

### 📋 Changelog (Post-v2.0)

#### **v2.4** *(Latest)*
- **In-App Error & Crash Log:** Automatically records Shizuku, Root, Auto-Freeze errors, and unexpected crashes persistently inside the **Profile** tab.
- **One-Tap Copy & Direct Email Report:** Copy the full diagnostic log or tap **Send to Email** / **Send Bug Report** to launch your mail client pre-filled to `mikonvidia@gmail.com` with device info and error logs attached.

#### **v2.3**
- **Upload, File Picker, Gallery & Camera Flow Protection:** When launching an app from the Freezer (e.g., Telegram) and selecting upload/attach—which opens a File Manager, Gallery, Android Photo Picker, Camera, or Intent Chooser—the monitored app stays alive instead of prematurely auto-freezing mid-upload.

#### **v2.2**
- **Ultra-Smooth Scrolling:** App icons are pre-decoded and cached asynchronously on background threads for stutter-free list scrolling.
- **Native High Refresh Rate Support (60Hz / 90Hz / 120Hz / 144Hz):** Automatically requests the highest display refresh rate supported by your screen.
- **GPU & Memory Optimizations:** Moved wallpaper assets to `drawable-nodpi`, cached Liquid Glass gradient brushes, and removed redundant re-entrance animations while scrolling back and forth.

#### **v2.1**
- **Split-Screen, Floating Window & Overlay Protection:** Monitored apps launched from the Freezer are no longer falsely auto-frozen when opening floating apps, split-screen windows, or tapping FPS overlays.
- **Screen-Off Only Mode Fix:** Fixed `ACTION_SCREEN_OFF` broadcast handling for Android 14+ and preference synchronization so sleep-time auto-freeze runs reliably.
- **Crisp Adaptive Launcher Icon (Anti-Blur):** Upgraded icon assets to full high-resolution density buckets (`mdpi`–`xxxhdpi`).
- **Updated In-App Guide:** Replaced Step 5 with a practical guide for using Auto-Freeze alongside Split-Screen, Floating Windows, and Overlays.

---

## 📦 Build `.APK` (Android Studio & CLI)

### Android Studio
1. Open the project folder in **Android Studio** (JDK 17+).
2. Wait for Gradle sync to finish.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

### Terminal / CLI
```bash
# Build Debug APK
./gradlew assembleDebug

# Build Release APK (configure signing keystore)
./gradlew assembleRelease
```
Output APK location: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 👨‍💻 Developer & Contact

- **Developer:** **Khimdev**
- **GitHub:** [https://github.com/MikoArdiansyah7](https://github.com/MikoArdiansyah7)
- **Bug Reports (Email):** `mikonvidia@gmail.com`

---

> Built with Jetpack Compose & Shizuku API for a lightweight, fast, and battery-friendly app management experience.
