# Feng iOS 27 Launcher - Rencana
Dependensi: hanya AGP 8.5.2, Kotlin 1.9.24, Android Views (tanpa AndroidX/Compose).

Struktur paket: core, home (sudah ada); menyusul dock, icons, folders, glass,
animations, library, search, widgets, wallpaper, settings, system, database.

Tahap: 1 fondasi | 2 desain, ikon, wallpaper, Dock | 3 liquid glass |
4 drag, folder, edit | 5 App Library, cari, widget, setting | 6 sistem | 7 uji.

Liquid glass: gambar wallpaper di dalam app, blur sekali (cache), lalu tint,
highlight, tepi, bayangan. RenderEffect butuh Android 12; refraksi AGSL butuh
Android 13, jadi di P40 ditiru. Android 8-11 memakai bitmap blur.

Batasan Android: toggle Wi-Fi/Bluetooth/mode pesawat diam-diam, mengganti lock
screen, membaca notifikasi tanpa izin, dan blur wallpaper sistem tidak tersedia
untuk launcher biasa.

Aset: belum ada aset pihak ketiga. Ikon Apple tidak dibundel.
