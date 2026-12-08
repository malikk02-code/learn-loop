# LearnLoop

MVP aplikasi Android native berbasis Kotlin dan Jetpack Compose. Konten pengguna disimpan sebagai Markdown; secara default vault berada di penyimpanan privat aplikasi. Folder vault eksternal dapat dipilih dari Pengaturan melalui Android Storage Access Framework.

## Menjalankan

1. Buka folder ini di Android Studio dengan JDK 17 atau lebih baru dan Android SDK 35.
2. Jalankan konfigurasi `app`, atau build dari PowerShell dengan `.\gradlew.bat :app:assembleDebug`.

Fitur saat ini: onboarding tujuan, tiga checkpoint harian, banyak entri per checkpoint, kategori dan durasi, pengingat/notifikasi checkpoint, panel pertanyaan/pernyataan dengan relasi jawaban, latihan flashcard dari pernyataan, grafik catatan interaktif dengan tautan yang bisa dibuat dengan drag-and-drop, pencarian vault dengan filter kategori dan tag, misi mikro adaptif, unlock node awal, ringkasan mingguan, impor/ekspor file Markdown, serta pemindahan vault tanpa menghilangkan catatan yang bentrok. Hasil latihan flashcard dihitung selama sesi dan tidak disimpan sebagai jadwal pengulangan.

Notifikasi memakai alarm harian Android dan dapat sedikit tertunda oleh mode hemat baterai. Rekomendasi AI, sinkronisasi cloud, dan graph dengan pengaturan tata letak/penyuntingan catatan penuh belum termasuk cakupan ini.
