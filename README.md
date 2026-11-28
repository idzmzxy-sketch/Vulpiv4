# Vulpi v4.2.0

Teman AI berwujud rubah mungil yang melayang di layar HP. Vulpi bisa melihat layar, menekan dan mengetik atas perintahmu,
dan main atau menganalisa catur dengan Stockfish. Dikembangkan dari Layar AI v3.2 (versi yang membaiki logika baca papan).

![Maskot Vulpi](docs/maskot-preview.png)

## Build lewat GitHub
1. Upload semua isi folder ini ke repo GitHub (termasuk folder `.github`).
2. (Opsional) Settings > Secrets and variables > Actions: `AI_API_KEY` (kunci OpenRouter bawaan).
   Tanpa secrets pun bisa, isi kunci di menu API dalam aplikasi.
3. Tab Actions > "Build APK" > Run workflow. Unduh APK dari Artifacts.
   Kalau build gagal, kirim log error-nya (kode ini belum pernah dikompilasi di lingkungan penulisnya).

## Baru di v4.2.0 (tahap 2: suara)
- **Suara Piper (neural, bahasa Indonesia)** lewat sherpa-onnx, jalan di HP tanpa Google. Model `vits-piper-id_ID-news_tts-medium` ikut dibundel saat build, dibuat per kalimat dan langsung diputar.
- **Lip-sync asli:** mulut dan batang suara Vulpi bergerak mengikuti level suara yang benar-benar keluar, bukan simulasi.
- **Perintah suara:** ikon mikrofon di panel, dan tombol "Bicara dengan Vulpi" di Home. Kalau kamu bicara, Vulpi menjawab dengan suara. Pengenal ucapan memakai layanan bawaan HP (id-ID).
- **Pengaman build:** workflow mengunduh pustaka dan model. Kalau gagal atau tidak cocok, build otomatis diulang tanpa Piper dan Vulpi memakai suara bawaan HP (Pengaturan menampilkan statusnya).
- Catatan ukuran: APK jadi lebih besar (puluhan MB) karena model suara dan pustaka native.

Belum ada: wake word "Hei Vulpi", pengenal ucapan offline, baca papan catur dari piksel, dan gerakan tangan lewat kamera.

## Baru di v4.1.0 (tahap 1: tampilan)
- **Home baru:** Vulpi besar di atas panggung hangat. Matanya mengikuti jarimu, dicolek ia melompat dan mengeluarkan hati, dan saat dibiarkan ia iseng sendiri (melirik, menguap, memutar ekor, menggeleng).
- **Penampilan:** 8 aksesoris (topi pesta, mahkota, pita, kacamata, kacamata hitam, syal, dasi kupu, lonceng) dan 4 warna bulu (jingga, salju, perak, cokelat). Tersimpan, dan ikut tampil di Vulpi yang melayang.
- **Tombol Aktifkan** di bawah Vulpi di Home. Ada opsi izin ADB sekali saja supaya tombolnya bisa menyalakan layanan langsung (lihat Pengaturan > Aktif otomatis).
- **Bar bawah mengambang** (bawaan) atau menu samping. Isi 4 slot bar bawah bebas diatur di Pengaturan, Pengaturan selalu di paling kanan. Menu Mode dihapus dari tampilan; Vulpi memilih sendiri.
- **Menu Vulpi menjadi Pengaturan**, berisi semua setelan: menu, kepribadian, kontrol dan suara, izin, catur, Stockfish.
- **Animasi bicara mengikuti suara asli:** saat Suara jawaban menyala, mulut dan batang suara baru bergerak ketika suara benar-benar mulai terdengar, dan berhenti saat suara selesai. Subtitle tetap muncul langsung.

Belum ada di tahap ini (tahap berikutnya): suara Piper dan perintah suara, baca papan catur dari piksel, dan gerakan tangan lewat kamera.

## Baru di v4.0
**Tampilan**
- Tema terang hangat (krem + apricot), ikon baru, maskot rubah beranimasi (diam, mendengarkan, berpikir, bicara, senang, bingung, mengantuk).
- Saat panel diminimalkan: Vulpi tetap tampil, teks jawaban muncul di atasnya, batang suara menari di sampingnya (animasi simulasi).
- Menu **Vulpi**: 3 kepribadian, 3 level izin, kekuatan Stockfish, cara saran langkah.
- Menu **Riwayat**: semua percakapan dan aksi tersimpan permanen (SQLite), bisa dicari, terbaca walau panel tertutup.

**AI**
- Rantai fallback otomatis: urutan di menu API = urutan cadangan. Kena limit, sibuk, atau jaringan bermasalah, Vulpi pindah ke AI berikutnya.
- DeepSeek V4 Flash (OpenRouter, gratis) jadi otak utama; DeepSeek lewat OpenCode ikut sebagai cadangan kalau kuncinya diisi.
- Kepribadian memengaruhi semua jawaban (santai, sopan, playful).

**Izin dan keamanan**
- Level izin Ketat / Seimbang / Longgar ditegakkan oleh kode (kartu Ya/Batal di panel), bukan hanya instruksi ke model.
- Pembayaran selalu ditanyakan. Kolom kata sandi, PIN, OTP, dan data kartu tidak pernah diketik Vulpi.

**Catur**
- Kekuatan Stockfish diatur: Skill Level 0-20 atau rating Elo (1320-3190). Level Maksimal = kekuatan lama. Analisa tetap kekuatan penuh.
- Mode analisa: petunjuk bertahap (hint), langsung, atau hanya penilaian. Perintah: "hint", "jalanin langkah itu", "gantiin aku", "aku yang lanjut".
- Deteksi remis: pengulangan 3x, aturan 50 langkah, materi tidak cukup.

## Perbaikan bug dari v3.2
1. Membaca papan tidak lagi jatuh ke mode "tanpa gambar" (AI menebak). Model yang tidak bisa melihat gambar ditolak, lanjut ke AI lain.
2. Setelah baca ulang posisi, giliran tidak lagi dipaksa jadi giliranmu (Vulpi tidak mengetuk di giliran lawan).
3. Pemicu "mulai" tidak lagi terpicu kalimat obrolan biasa ("mau main apa?").
4. Pengaturan kekuatan Stockfish (sebelumnya selalu penuh).
5. Panel dan teks di screenshot disebut "Vulpi" agar AI tidak bingung.

## Belum ada (rencana tahap berikutnya)
- Perintah suara (speech-to-text), suara Vulpi non-Google (Piper), dan wake word "Hei Vulpi". Ketiganya butuh pustaka native dan model
  yang harus diuji langsung di HP. Saat ini suara jawaban memakai mesin teks-ke-suara bawaan HP (bisa saja Google).
- Animasi Rive. Maskot digambar dengan kode (Canvas), jadi ringan dan tidak butuh berkas tambahan.
- Resign, waktu habis, dan remis kesepakatan di game catur belum terdeteksi.

Catatan etika: jangan pakai bantuan mesin catur melawan orang di game online tanpa sepengetahuan mereka. Itu curang dan bisa membuat akunmu diblokir.
