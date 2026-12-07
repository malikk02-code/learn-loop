# LearnLoop

MVP aplikasi Android native berbasis Kotlin dan Jetpack Compose. Konten pengguna disimpan sebagai Markdown; secara default vault berada di penyimpanan privat aplikasi. Folder vault eksternal dapat dipilih dari Pengaturan melalui Android Storage Access Framework.

## Menjalankan

1. Buka folder ini di Android Studio dengan JDK 17 atau lebih baru dan Android SDK 35.
2. Jalankan konfigurasi `app`, atau build dari PowerShell dengan `.\gradlew.bat :app:assembleDebug`.

Fitur saat ini: onboarding tujuan, tiga checkpoint harian, banyak entri per checkpoint, kategori dan durasi, pengingat/notifikasi checkpoint, panel pertanyaan/pernyataan dengan relasi jawaban, misi mikro adaptif, unlock node awal, ringkasan mingguan, impor/ekspor file Markdown, serta pemindahan vault dengan mempertahankan catatan yang sudah ada.

Notifikasi memakai alarm harian Android dan dapat sedikit tertunda oleh mode hemat baterai. Graph interaktif, pencarian/tag, AI, flashcard, dan sinkronisasi cloud belum termasuk cakupan MVP.
