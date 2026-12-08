# LearnLoop — Spesifikasi Konsep Aplikasi (Android)

> Tagline: **"Kamu bisa meminjam pengetahuan dari orang mati."**
> Dokumen ini menjelaskan ide aplikasi dari awal sampai akhir: tujuan, alur, struktur file Markdown, template, skill tree, dan panel Pertanyaan–Pernyataan.

---

## 1. Ringkasan

Aplikasi Android yang membantu user **menyadari apa yang sudah ia lakukan untuk meningkatkan diri setiap hari**, lalu memberi langkah kecil berikutnya.

Masalah yang diselesaikan:
- User sering bingung menjawab "hari ini aku dapat apa?".
- Merasa tidak ada peningkatan dari hari sebelumnya.
- Tujuan besar (misal: jadi AI Engineer) terasa terlalu jauh.

Solusi:
1. Hari dibagi 3 **checkpoint kesadaran** (bukan blok belajar panjang).
2. Di tiap checkpoint, user menjawab satu pertanyaan refleksi dan boleh menambah **banyak pencapaian**.
3. Tujuan besar dipecah menjadi **misi mikro 5–10 menit** lewat skill tree.
4. User menyimpan ide lewat panel **Pertanyaan** dan **Pernyataan** yang saling terhubung (mirip Obsidian).
5. Semua data berupa **file Markdown** yang bisa dibuka di Obsidian.

## 2. Prinsip Desain

- **Kesadaran, bukan kewajiban.** Sesi adalah titik refleksi; user tetap menjalani aktivitas hariannya.
- **Semua hal yang meningkatkan diri dihitung:** belajar, sarapan sehat, jogging, merapikan meja, memperbaiki bug, bertanya ke teman.
- **Kecil dan realistis.** Misi mikro 2–10 menit, satu konsep, satu output.
- **Markdown sebagai sumber kebenaran.** Aplikasi hanya menyediakan template dan membaca file.
- **Boleh kosong.** Tombol "Belum ada" tetap mencatat checkpoint tanpa membuat user merasa gagal.

## 3. Tiga Checkpoint Harian

| Checkpoint | Rentang | Akhir sesi (pop-up) |
|---|---|---|
| Pagi | 06.00–12.00 | 12.00 |
| Siang/Sore | 13.00–18.00 | 18.00 |
| Malam | 19.00–24.00 | 24.00 |

Pengaturan:
- User memilih **jam konsisten** (contoh: 21.00) untuk pengingat utama.
- User dapat mengaktifkan/menonaktifkan tiap checkpoint.
- Pop-up akhir sesi muncul di pergantian sesi.

Pertanyaan refleksi bawaan:
> "Sejak terakhir kali, apa satu hal yang membuat kamu sedikit lebih baik dari sebelumnya?"

Pop-up akhir sesi:
1. "Apa yang kamu lakukan/dapat di sesi ini?"
2. Tombol **+ Tambah pencapaian** (bisa banyak).
3. Pilih kategori tiap pencapaian.
4. Tombol **Belum ada**.
5. "Lanjutkan di sesi berikutnya" → menampilkan misi mikro berikutnya.

## 4. Alur Pengguna

1. Onboarding: pilih tujuan/identitas (contoh: "Saya ingin jadi AI Engineer").
2. Pilih jam konsisten dan checkpoint aktif.
3. Aplikasi membuat folder vault dan template.
4. Notifikasi checkpoint → user mengisi pencapaian.
5. Sistem menyarankan misi mikro berikutnya.
6. User menyimpan ide ke panel Pertanyaan/Pernyataan kapan saja.
7. Di akhir hari/minggu: ringkasan kemajuan.

## 5. Struktur Folder (Vault)

```text
LearnLoop/
├── _templates/
│   ├── checkpoint.md
│   ├── entri.md
│   ├── misi-mikro.md
│   ├── pertanyaan.md
│   ├── pernyataan.md
│   ├── skill-node.md
│   └── review-mingguan.md
├── tujuan/
│   └── ai-engineer.md
├── skill-tree/
│   └── level-0-fondasi-diri.md
├── harian/
│   └── 2026-12-07/
│       ├── checkpoint-pagi.md
│       ├── checkpoint-siang.md
│       └── checkpoint-malam.md
├── entri/
│   └── 2026-12-07-pagi-01-sarapan.md
├── misi/
│   └── M-0001-apa-itu-ai.md
├── pertanyaan/
│   └── Q-0001-....md
├── pernyataan/
│   └── S-0001-....md
└── review/
    └── 2026-W50.md
```

Aturan penamaan:
- Entri: `YYYY-MM-DD-sesi-NN-judul.md`
- Pertanyaan: `Q-NNNN-judul.md`
- Pernyataan: `S-NNNN-judul.md`
- Misi: `M-NNNN-judul.md`
- Tautan memakai format `[[nama-file]]`.

## 6. Template File Markdown

### 6.1 Profil & Tujuan — `tujuan/ai-engineer.md`

```markdown
---
tipe: tujuan
judul: Menjadi AI Engineer
identitas: "Saya adalah orang yang belajar sedikit setiap hari."
dibuat: 2026-12-07
jam_konsisten: "21:00"
checkpoint_aktif: [pagi, siang, malam]
---
# Menjadi AI Engineer

## Alasan
-

## Skill tree
- [[level-0-fondasi-diri]]
```

### 6.2 Checkpoint — `_templates/checkpoint.md`

```markdown
---
tipe: checkpoint
tanggal: {{tanggal}}
sesi: {{pagi|siang|malam}}
rentang: "{{06:00-12:00}}"
status: {{selesai|kosong|terlewat}}
mood: {{1-5}}
energi: {{1-5}}
---
# Checkpoint {{sesi}} — {{tanggal}}

**Pertanyaan:** Sejak terakhir kali, apa satu hal yang membuat kamu sedikit lebih baik dari sebelumnya?

## Entri
<!-- satu entri = satu file; tambahkan dengan "+ Tambah pencapaian" -->
- [[{{entri-01}}]]
- [[{{entri-02}}]]

## Misi mikro sesi ini
- [[{{misi}}]]

## Lanjutkan di sesi berikutnya
-

## Catatan
-
```

### 6.3 Entri Pencapaian — `_templates/entri.md`

```markdown
---
tipe: entri
tanggal: {{tanggal}}
sesi: {{pagi|siang|malam}}
checkpoint: "[[{{checkpoint}}]]"
kategori: {{belajar|kesehatan|kebiasaan|proyek|sosial|lainnya}}
durasi_menit: {{opsional}}
---
# {{judul-pencapaian}}

## Apa yang aku lakukan/dapat
-

## Kenapa ini membuat aku lebih baik
-

## Pertanyaan turunan
- [[Q-....]]

## Pernyataan
- [[S-....]]
```

Contoh nyata (dua entri dari satu checkpoint):

```markdown
---
tipe: entri
tanggal: 2026-12-07
sesi: pagi
checkpoint: "[[checkpoint-pagi]]"
kategori: kesehatan
---
# Sarapan tepat waktu
Sarapan sebelum jam 08.00.
```

```markdown
---
tipe: entri
tanggal: 2026-12-07
sesi: pagi
checkpoint: "[[checkpoint-pagi]]"
kategori: belajar
---
# Tahu kisah perang
Hari ini aku tahu sedikit tentang kisah perang.

## Pertanyaan turunan
- [[Q-0001-perang-apa-yang-dipelajari]]
```

### 6.4 Misi Mikro — `_templates/misi-mikro.md`

```markdown
---
tipe: misi
id: M-{{nomor}}
node: "[[{{skill-node}}]]"
durasi_menit: {{2-10}}
sesi_disarankan: {{pagi|siang|malam}}
status: {{belum|berjalan|selesai}}
---
# {{judul-misi}}

## Tujuan (satu konsep saja)
-

## Langkah
- [ ] Cari/baca: 
- [ ] Tulis ulang dengan kata-kata sendiri (1–3 kalimat)
- [ ] Buat 1 pertanyaan baru

## Output
- Catatan: [[{{entri}}]]

## Sumber
-
```

### 6.5 Skill Node — `_templates/skill-node.md`

```markdown
---
tipe: skill-node
level: {{0-5}}
prasyarat: ["[[{{node-sebelumnya}}]]"]
status: {{terkunci|terbuka|selesai}}
---
# {{nama-node}}

## Kenapa penting
-

## Daftar misi mikro
- [ ] [[M-....]]
- [ ] [[M-....]]

## Kriteria selesai
- Bisa menjelaskan dengan kata-kata sendiri.
- Bisa memberi 1 contoh.
```

### 6.6 Pertanyaan — `_templates/pertanyaan.md`

```markdown
---
tipe: pertanyaan
id: Q-{{nomor}}
status: {{terbuka|terjawab}}
dibuat: {{tanggal}}
berasal_dari: "[[{{entri-atau-pernyataan}}]]"
dijawab_oleh: ["[[S-....]]"]
---
# {{isi-pertanyaan}}

## Konteks
-

## Jawaban sementara
-
```

### 6.7 Pernyataan — `_templates/pernyataan.md`

```markdown
---
tipe: pernyataan
id: S-{{nomor}}
keyakinan: {{rendah|sedang|tinggi}}
dibuat: {{tanggal}}
memunculkan: ["[[Q-....]]"]
sumber: 
---
# {{isi-pernyataan}}

## Penjelasan
-

## Bukti/sumber
-
```

### 6.8 Review Mingguan — `_templates/review-mingguan.md`

```markdown
---
tipe: review
minggu: {{YYYY-Www}}
---
# Review {{minggu}}

## Statistik
- Checkpoint terisi: _ / 21
- Total pencapaian: _
- Misi mikro selesai: _

## Pencapaian per kategori
- Belajar: _
- Kesehatan: _
- Kebiasaan: _
- Proyek: _
- Sosial: _

## Pertanyaan yang masih terbuka
-

## Satu hal paling berkembang minggu ini
-

## Fokus minggu depan
-
```

## 7. Skill Tree (Contoh: AI Engineer)

```text
Tujuan: AI Engineer
│
├── Level 0: Fondasi diri
│   ├── Konsisten di jam yang dipilih
│   ├── Fokus 5–10 menit
│   ├── Mencatat 1 hal baru per hari
│   ├── Membiasakan bertanya saat bingung
│   └── Menjaga energi: tidur, makan, gerak
├── Level 1: Literasi digital
│   ├── Riset di browser dan menyimpan sumber
│   ├── Istilah teknologi dasar
│   └── File, folder, dan Markdown
├── Level 2: Berpikir komputasional
│   ├── Memecah masalah jadi langkah kecil
│   ├── Mengenali pola
│   └── Logika if/then
├── Level 3: Python
│   ├── Variabel dan tipe data
│   ├── Conditional, loop, function
│   └── Debugging sederhana
├── Level 4: Matematika & Data
├── Level 5: Machine Learning
├── Level 6: Deep Learning
└── Level 7: LLM / AI Engineering & Proyek
```

Aturan:
- Node baru terbuka jika prasyarat selesai.
- Satu node berisi 5–15 misi mikro.
- Node selesai jika user bisa menjelaskan dengan kata-kata sendiri.

### Contoh misi mikro (Level 0–1)

| ID | Misi | Menit |
|---|---|---:|
| M-0001 | Cari arti "AI", "Machine Learning", "Deep Learning" | 5 |
| M-0002 | Tulis 3 hal yang ingin kamu buat dengan AI | 5 |
| M-0003 | Buat 1 catatan Markdown pertamamu | 5 |
| M-0004 | Cari 1 tokoh sejarah teknologi dan tulis 1 fakta | 7 |
| M-0005 | Tulis 1 pertanyaan yang kamu penasaran hari ini | 2 |

## 8. Panel Pertanyaan & Pernyataan

Dua panel:
- **Panel Pernyataan:** hal yang diyakini/dipelajari.
- **Panel Pertanyaan:** hal yang belum jelas atau perlu dicari.

Relasi:

| Relasi | Arti |
|---|---|
| Entri → Checkpoint | Pencapaian dicatat di checkpoint tertentu |
| Entri → Pertanyaan | Pencapaian memunculkan pertanyaan |
| Pertanyaan ↔ Pernyataan | Pertanyaan dijawab/dipicu pernyataan |
| Pernyataan → Pertanyaan | Pernyataan memunculkan pertanyaan baru |
| Misi → Skill Node | Misi bagian dari node |

Tampilan graph: node berbentuk berbeda untuk Entri, Pertanyaan, Pernyataan, Misi; klik node membuka file; seret garis untuk menghubungkan.

### Contoh: Map Roblox

`pernyataan/S-0100-sistem-luck.md`
```markdown
---
tipe: pernyataan
id: S-0100
memunculkan: ["[[Q-0100-tema-map]]", "[[Q-0101-luck-bisa-hilang-dengan-item]]"]
---
# Sistem map memiliki mekanik luck
```

`pertanyaan/Q-0100-tema-map.md`
```markdown
---
tipe: pertanyaan
id: Q-0100
status: terbuka
berasal_dari: "[[S-0100-sistem-luck]]"
---
# Map-nya mau seperti apa? Tema apa yang cocok?
```

`pertanyaan/Q-0101-luck-bisa-hilang-dengan-item.md`
```markdown
---
tipe: pertanyaan
id: Q-0101
status: terbuka
berasal_dari: "[[S-0100-sistem-luck]]"
---
# Apakah luck bisa dihilangkan menggunakan item?
```

## 9. Logika Sistem

Menentukan misi berikutnya dari tiga sinyal:
1. **Skill tree:** node terbuka yang belum selesai.
2. **Refleksi user:** jika menulis "bingung", ulang materi lebih mudah.
3. **Pertanyaan terbuka:** pertanyaan yang tersimpan dijadikan misi.

Aturan sederhana (MVP):
```text
JIKA user menjawab "Belum ada"   → beri misi 2 menit
JIKA entri berkategori belajar   → buat pertanyaan turunan opsional
JIKA ada Q terbuka > 3 hari      → jadikan misi mikro
JIKA 3 misi berturut-turut selesai → buka node berikutnya
```

## 10. Layar Aplikasi

1. **Beranda:** checkpoint saat ini, misi mikro, streak.
2. **Checkpoint:** daftar entri + tombol "+ Tambah pencapaian".
3. **Skill Tree:** peta node dan status.
4. **Ide:** dua panel Pertanyaan | Pernyataan + graph.
5. **Riwayat:** kalender harian dan review mingguan.
6. **Pengaturan:** jam konsisten, checkpoint aktif, folder vault, impor/ekspor `.md`.

## 11. Fitur per Tahap

### MVP
- [ ] Pengaturan jam konsisten dan 3 checkpoint
- [ ] Notifikasi dan pop-up akhir sesi
- [ ] Banyak entri per checkpoint (1 entri = 1 file)
- [ ] Impor/ekspor file `.md`, folder vault
- [ ] Template bawaan
- [ ] Panel Pertanyaan/Pernyataan dengan tautan `[[ ]]`
- [ ] Riwayat dan streak

### Tahap 2
- [ ] Skill tree interaktif dan unlock
- [ ] Misi mikro otomatis
- [ ] Graph view
- [ ] Review mingguan otomatis
- [ ] Pencarian dan tag

### Tahap 3
- [ ] Rekomendasi berbasis AI
- [ ] Flashcard dari pernyataan
- [ ] Sinkronisasi cloud
- [ ] Kompatibilitas penuh dengan Obsidian

## 12. Catatan Teknis

- Format: Markdown + YAML frontmatter.
- Parser tautan: regex `\[\[(.+?)\]\]`.
- Penyimpanan: folder lokal (Storage Access Framework Android).
- Index: database lokal (Room/SQLite) untuk graph; file tetap sumber utama.
- Notifikasi: WorkManager/AlarmManager.
- Fallback: jika file hilang, index dibangun ulang dari folder.

## 13. Ukuran Keberhasilan

- User bisa menjawab "hari ini aku dapat apa" dalam < 1 menit.
- Rata-rata ≥ 1 entri per hari.
- Streak checkpoint terisi ≥ 7 hari.
- Jumlah pertanyaan terjawab bertambah tiap minggu.

## 14. Pertanyaan Terbuka

- Apakah user menulis lewat teks saja, atau juga suara?
- Apakah skill tree dibuat user, template, atau AI?
- Apakah misi mikro disimpan di file `.md` user atau dibuat aplikasi?
- Bagaimana menangani checkpoint yang terlewat (isi ulang, abaikan)?
