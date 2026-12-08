# LearnLoop

MVP aplikasi Android native berbasis Kotlin dan Jetpack Compose. Konten pengguna disimpan sebagai Markdown; secara default vault berada di penyimpanan privat aplikasi. Folder vault eksternal dapat dipilih dari Pengaturan melalui Android Storage Access Framework.

## Menjalankan

1. Buka folder ini di Android Studio dengan JDK 17 atau lebih baru dan Android SDK 35.
2. Jalankan konfigurasi `app`, atau build dari PowerShell dengan `.\gradlew.bat :app:assembleDebug`.

Fitur saat ini: onboarding tujuan, tiga checkpoint harian, banyak entri per checkpoint, kategori dan durasi, pengingat/notifikasi checkpoint, panel pertanyaan/pernyataan dengan relasi jawaban, latihan flashcard dari pernyataan, grafik catatan dengan layout berdasarkan tipe atau relasi, pan/zoom, tautan drag-and-drop, serta editor Markdown penuh; pencarian vault dengan filter kategori dan tag; rekomendasi misi lokal berdasarkan tujuan, catatan terbaru, pertanyaan terbuka, dan durasi; unlock node awal, ringkasan mingguan, impor/ekspor Markdown, dan pemindahan vault tanpa menghilangkan catatan yang bentrok. Hasil latihan flashcard dihitung selama sesi dan tidak disimpan sebagai jadwal pengulangan.

Rekomendasi berjalan sepenuhnya offline dengan pemeringkatan lokal berbasis aturan; tidak ada model generatif atau pengiriman catatan ke server. Untuk sinkronisasi lintas perangkat, pilih folder cloud melalui Android Storage Access Framework pada setiap perangkat. LearnLoop menulis langsung ke folder tersebut, sedangkan sinkronisasi dan konflik ditangani penyedia cloud. Notifikasi memakai alarm harian Android dan dapat sedikit tertunda oleh mode hemat baterai.
