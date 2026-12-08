# LearnLoop

MVP aplikasi Android native berbasis Kotlin dan Jetpack Compose. Konten pengguna disimpan sebagai Markdown; secara default vault berada di penyimpanan privat aplikasi. Folder vault eksternal dapat dipilih dari Pengaturan melalui Android Storage Access Framework.

## Menjalankan

1. Buka folder ini di Android Studio dengan JDK 17 atau lebih baru dan Android SDK 35.
2. Jalankan konfigurasi `app`, atau build dari PowerShell dengan `.\gradlew.bat :app:assembleDebug`.

Navigasi utama memiliki dua menu: Beranda dan Ide. Beranda menampilkan sesi pagi/siang/malam yang dapat dipilih, tampilan warna khusus sesi malam, pencapaian hari ini, riwayat sesi yang sama, serta pengingat notifikasi prioritas tinggi saat sesi berakhir yang membuka prompt pencatatan. Setiap entri baru menyimpan waktu pencatatan. Fitur lain: onboarding tujuan, banyak entri per checkpoint, kategori dan durasi, panel pertanyaan/pernyataan dengan relasi jawaban, latihan flashcard dari pernyataan, grafik catatan dengan layout berdasarkan tipe atau relasi, pan/zoom, tautan drag-and-drop, editor Markdown penuh, pencarian vault dengan filter kategori dan tag, rekomendasi misi lokal berdasarkan tujuan/catatan/pertanyaan terbuka/durasi, impor/ekspor Markdown, dan pemindahan vault tanpa menghilangkan catatan yang bentrok. Hasil latihan flashcard dihitung selama sesi dan tidak disimpan sebagai jadwal pengulangan.

Template tujuan siap impor tersedia di [`refrence/template-tujuan.md`](./refrence/template-tujuan.md) dan otomatis disertakan sebagai `_templates/tujuan.md` di vault baru. Saat file dengan `tipe: tujuan` diimpor, judulnya juga diperbarui sebagai tujuan aktif di aplikasi.

Rekomendasi berjalan sepenuhnya offline dengan pemeringkatan lokal berbasis aturan; tidak ada model generatif atau pengiriman catatan ke server. Untuk sinkronisasi lintas perangkat, pilih folder cloud melalui Android Storage Access Framework pada setiap perangkat. LearnLoop menulis langsung ke folder tersebut, sedangkan sinkronisasi dan konflik ditangani penyedia cloud. Notifikasi memakai alarm harian Android dan dapat sedikit tertunda oleh mode hemat baterai.
